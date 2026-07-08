package com.notifyhub.notification.engine;

import com.notifyhub.common.exception.InvalidTemplateVarsException;
import com.notifyhub.common.exception.TemplateNotFoundException;
import com.notifyhub.notification.entity.Notification;
import com.notifyhub.notification.entity.NotificationExecution;
import com.notifyhub.notification.entity.NotificationPriority;
import com.notifyhub.notification.entity.NotificationStatus;
import com.notifyhub.notification.repository.NotificationExecutionRepository;
import com.notifyhub.notification.repository.NotificationRepository;
import com.notifyhub.provider.EmailMessage;
import com.notifyhub.provider.EmailProvider;
import com.notifyhub.provider.ProviderSelector;
import com.notifyhub.provider.exception.ProviderException;
import com.notifyhub.security.ApplicationContext;
import com.notifyhub.template.entity.Template;
import com.notifyhub.template.service.RenderResult;
import com.notifyhub.template.service.TemplateRenderer;
import com.notifyhub.template.service.TemplateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.FluentQuery;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationEngineTest {

    private StubTemplateService templateService;
    private StubTemplateRenderer templateRenderer;
    private StubProviderSelector providerSelector;
    private StubProviderHealthTracker providerHealthTracker;
    private StubNotificationRepository notificationRepository;
    private StubNotificationExecutionRepository executionRepository;
    private StubEmailProvider emailProvider;

    private NotificationEngine engine;
    private ApplicationContext context;
    private Notification notification;
    private Template template;

    @BeforeEach
    void setUp() {
        templateService = new StubTemplateService();
        templateRenderer = new StubTemplateRenderer();
        providerSelector = new StubProviderSelector();
        providerHealthTracker = new StubProviderHealthTracker();
        notificationRepository = new StubNotificationRepository();
        executionRepository = new StubNotificationExecutionRepository();
        emailProvider = new StubEmailProvider();

        providerSelector.provider = emailProvider;

        engine = new NotificationEngine(
                templateService, templateRenderer, providerSelector,
                providerHealthTracker, notificationRepository, executionRepository);

        context = new ApplicationContext(
                UUID.randomUUID(), "TestApp", "noreply@test.com",
                "smtp", 1000, 10, 3, 60, 2.0);

        notification = Notification.builder()
                .id(UUID.randomUUID())
                .applicationId(context.applicationId())
                .templateId(UUID.randomUUID())
                .templateVersion(1)
                .recipient("user@example.com")
                .variables(Map.of("name", "John"))
                .status(NotificationStatus.CREATED)
                .priority(NotificationPriority.NORMAL)
                .attemptCount(0)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        template = Template.builder()
                .id(notification.getTemplateId())
                .applicationId(context.applicationId())
                .name("test-template")
                .subject("Hello {{name}}")
                .body("Dear {{name}}, welcome!")
                .version(1)
                .active(true)
                .deleted(false)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        templateService.templateToReturn = template;
        templateRenderer.subjectResult = new RenderResult("Hello John");
        templateRenderer.bodyResult = new RenderResult("Dear John, welcome!");
    }

    @Test
    void process_successfulDelivery_updatesStatusToDelivered() {
        engine.process(notification, context);

        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.DELIVERED);
        assertThat(emailProvider.sentMessages).hasSize(1);
        assertThat(providerHealthTracker.successRecorded).containsExactly("test-provider");
    }

    @Test
    void process_successfulDelivery_sendsCorrectEmailMessage() {
        engine.process(notification, context);

        assertThat(emailProvider.sentMessages).hasSize(1);
        EmailMessage sent = emailProvider.sentMessages.get(0);
        assertThat(sent.from()).isEqualTo("noreply@test.com");
        assertThat(sent.to()).isEqualTo("user@example.com");
        assertThat(sent.subject()).isEqualTo("Hello John");
        assertThat(sent.body()).isEqualTo("Dear John, welcome!");
    }

    @Test
    void process_successfulDelivery_recordsExecutionWithSuccess() {
        engine.process(notification, context);

        assertThat(executionRepository.savedExecutions).hasSize(1);
        NotificationExecution execution = executionRepository.savedExecutions.get(0);
        assertThat(execution.getOutcome()).isEqualTo("SUCCESS");
        assertThat(execution.getStepReached()).isEqualTo("SEND");
        assertThat(execution.getProviderUsed()).isEqualTo("test-provider");
        assertThat(execution.getAttemptNumber()).isEqualTo(1);
    }

    @Test
    void process_templateNotFound_marksFailedWithoutRetry() {
        templateService.exceptionToThrow = new TemplateNotFoundException("Template not found");

        engine.process(notification, context);

        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(emailProvider.sentMessages).isEmpty();
        assertThat(providerHealthTracker.failureRecorded).isEmpty();

        assertThat(executionRepository.savedExecutions).hasSize(1);
        NotificationExecution execution = executionRepository.savedExecutions.get(0);
        assertThat(execution.getStepReached()).isEqualTo("RENDER");
        assertThat(execution.getOutcome()).isEqualTo("FAILURE");
    }

    @Test
    void process_invalidTemplateVars_marksFailedWithoutRetry() {
        templateRenderer.exceptionToThrow = new InvalidTemplateVarsException(
                "Missing variables", List.of("orderId"));

        engine.process(notification, context);

        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(emailProvider.sentMessages).isEmpty();

        assertThat(executionRepository.savedExecutions).hasSize(1);
        NotificationExecution execution = executionRepository.savedExecutions.get(0);
        assertThat(execution.getStepReached()).isEqualTo("VALIDATE");
        assertThat(execution.getOutcome()).isEqualTo("FAILURE");
    }

    @Test
    void process_retryableProviderException_withAttemptsRemaining_setsRetrying() {
        emailProvider.exceptionToThrow = new ProviderException("Timeout") {
            @Override
            public boolean isRetryable() {
                return true;
            }
        };

        engine.process(notification, context);

        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.RETRYING);
        assertThat(notification.getAttemptCount()).isEqualTo(1);
        assertThat(notification.getNextRetryAt()).isNotNull();
        assertThat(providerHealthTracker.failureRecorded).containsExactly("test-provider");
    }

    @Test
    void process_retryableProviderException_maxAttemptsExhausted_marksFailed() {
        notification.setAttemptCount(2); // Already at 2, maxRetryAttempts is 3
        emailProvider.exceptionToThrow = new ProviderException("Timeout") {
            @Override
            public boolean isRetryable() {
                return true;
            }
        };

        engine.process(notification, context);

        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(notification.getAttemptCount()).isEqualTo(3);
    }

    @Test
    void process_nonRetryableProviderException_marksFailedImmediately() {
        emailProvider.exceptionToThrow = new ProviderException("Invalid recipient");

        engine.process(notification, context);

        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(notification.getAttemptCount()).isEqualTo(0); // Not incremented for non-retryable
        assertThat(providerHealthTracker.failureRecorded).containsExactly("test-provider");
    }

    @Test
    void process_retryDelay_respectsPriorityFactor_HIGH() {
        notification.setPriority(NotificationPriority.HIGH);
        emailProvider.exceptionToThrow = new ProviderException("Timeout") {
            @Override
            public boolean isRetryable() {
                return true;
            }
        };

        Instant before = Instant.now();
        engine.process(notification, context);

        // HIGH priority: baseDelay(60) * multiplier(2)^0 * 0.5 = 30 seconds
        assertThat(notification.getNextRetryAt())
                .isAfter(before.plusSeconds(25))
                .isBefore(before.plusSeconds(35));
    }

    @Test
    void process_retryDelay_respectsPriorityFactor_LOW() {
        notification.setPriority(NotificationPriority.LOW);
        emailProvider.exceptionToThrow = new ProviderException("Timeout") {
            @Override
            public boolean isRetryable() {
                return true;
            }
        };

        Instant before = Instant.now();
        engine.process(notification, context);

        // LOW priority: baseDelay(60) * multiplier(2)^0 * 2.0 = 120 seconds
        assertThat(notification.getNextRetryAt())
                .isAfter(before.plusSeconds(115))
                .isBefore(before.plusSeconds(125));
    }

    @Test
    void process_statusTransitions_followCorrectOrder() {
        engine.process(notification, context);

        // Verify status transitions: VALIDATED -> PROCESSING -> DELIVERED
        assertThat(notificationRepository.savedStatuses)
                .containsExactly(
                        NotificationStatus.VALIDATED,
                        NotificationStatus.PROCESSING,
                        NotificationStatus.DELIVERED);
    }

    // --- Test Doubles ---

    static class StubTemplateService extends TemplateService {
        Template templateToReturn;
        RuntimeException exceptionToThrow;

        StubTemplateService() {
            super(null, null); // No real repository or audit publisher needed
        }

        @Override
        public Template resolveByVersion(UUID templateId, int version) {
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            return templateToReturn;
        }
    }

    static class StubTemplateRenderer implements TemplateRenderer {
        RenderResult subjectResult;
        RenderResult bodyResult;
        RuntimeException exceptionToThrow;
        private boolean firstCall = true;

        @Override
        public RenderResult render(String template, Map<String, Object> variables) {
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            if (firstCall) {
                firstCall = false;
                return subjectResult;
            }
            return bodyResult;
        }
    }

    static class StubProviderSelector implements ProviderSelector {
        EmailProvider provider;

        @Override
        public EmailProvider select(ApplicationContext context) {
            return provider;
        }
    }

    static class StubProviderHealthTracker extends com.notifyhub.provider.ProviderHealthTracker {
        List<String> successRecorded = new ArrayList<>();
        List<String> failureRecorded = new ArrayList<>();

        StubProviderHealthTracker() {
            super(createTestProperties());
        }

        private static com.notifyhub.config.NotifyHubProperties createTestProperties() {
            com.notifyhub.config.NotifyHubProperties props = new com.notifyhub.config.NotifyHubProperties();
            return props;
        }

        @Override
        public void recordSuccess(String providerName) {
            successRecorded.add(providerName);
        }

        @Override
        public void recordFailure(String providerName) {
            failureRecorded.add(providerName);
        }
    }

    static class StubEmailProvider implements EmailProvider {
        List<EmailMessage> sentMessages = new ArrayList<>();
        ProviderException exceptionToThrow;

        @Override
        public void send(EmailMessage message) throws ProviderException {
            if (exceptionToThrow != null) {
                throw exceptionToThrow;
            }
            sentMessages.add(message);
        }

        @Override
        public String name() {
            return "test-provider";
        }

        @Override
        public boolean isHealthy() {
            return true;
        }
    }

    static class StubNotificationRepository implements NotificationRepository {
        List<NotificationStatus> savedStatuses = new ArrayList<>();

        @Override
        public <S extends Notification> S save(S entity) {
            savedStatuses.add(entity.getStatus());
            return entity;
        }

        // --- Required interface methods (unused in tests) ---
        @Override public List<Notification> findScheduledDue(int limit) { return List.of(); }
        @Override public List<Notification> findCreatedDue(int limit) { return List.of(); }
        @Override public List<Notification> findRetryDue(int limit) { return List.of(); }
        @Override public Optional<Notification> findByIdAndApplicationId(UUID id, UUID applicationId) { return Optional.empty(); }
        @Override public List<Notification> findByApplicationId(UUID applicationId) { return List.of(); }
        @Override public void flush() {}
        @Override public <S extends Notification> S saveAndFlush(S entity) { return entity; }
        @Override public <S extends Notification> List<S> saveAllAndFlush(Iterable<S> entities) { return List.of(); }
        @Override public void deleteAllInBatch(Iterable<Notification> entities) {}
        @Override public void deleteAllByIdInBatch(Iterable<UUID> uuids) {}
        @Override public void deleteAllInBatch() {}
        @Override public Notification getOne(UUID uuid) { return null; }
        @Override public Notification getById(UUID uuid) { return null; }
        @Override public Notification getReferenceById(UUID uuid) { return null; }
        @Override public <S extends Notification> Optional<S> findOne(Example<S> example) { return Optional.empty(); }
        @Override public <S extends Notification> List<S> findAll(Example<S> example) { return List.of(); }
        @Override public <S extends Notification> List<S> findAll(Example<S> example, Sort sort) { return List.of(); }
        @Override public <S extends Notification> Page<S> findAll(Example<S> example, Pageable pageable) { return Page.empty(); }
        @Override public <S extends Notification> long count(Example<S> example) { return 0; }
        @Override public <S extends Notification> boolean exists(Example<S> example) { return false; }
        @Override public <S extends Notification, R> R findBy(Example<S> example, Function<FluentQuery.FetchableFluentQuery<S>, R> queryFunction) { return null; }
        @Override public <S extends Notification> List<S> saveAll(Iterable<S> entities) { return List.of(); }
        @Override public Optional<Notification> findById(UUID uuid) { return Optional.empty(); }
        @Override public boolean existsById(UUID uuid) { return false; }
        @Override public List<Notification> findAll() { return List.of(); }
        @Override public List<Notification> findAllById(Iterable<UUID> uuids) { return List.of(); }
        @Override public long count() { return 0; }
        @Override public void deleteById(UUID uuid) {}
        @Override public void delete(Notification entity) {}
        @Override public void deleteAllById(Iterable<? extends UUID> uuids) {}
        @Override public void deleteAll(Iterable<? extends Notification> entities) {}
        @Override public void deleteAll() {}
        @Override public List<Notification> findAll(Sort sort) { return List.of(); }
        @Override public Page<Notification> findAll(Pageable pageable) { return Page.empty(); }
        @Override public long countByApplicationId(UUID applicationId) { return 0; }
        @Override public long countByApplicationIdAndStatus(UUID applicationId, NotificationStatus status) { return 0; }
        @Override public long countByStatus(NotificationStatus status) { return 0; }
        @Override public long countByApplicationIdIn(List<UUID> appIds) { return 0; }
        @Override public long countByApplicationIdInAndStatus(List<UUID> appIds, NotificationStatus status) { return 0; }
        @Override public List<com.notifyhub.notification.repository.StatusCountProjection> countByBatchIdGroupByStatus(UUID batchId) { return List.of(); }
        @Override public boolean existsByBatchIdAndApplicationId(UUID batchId, UUID applicationId) { return false; }
    }

    static class StubNotificationExecutionRepository implements NotificationExecutionRepository {
        List<NotificationExecution> savedExecutions = new ArrayList<>();

        @Override
        public <S extends NotificationExecution> S save(S entity) {
            savedExecutions.add(entity);
            return entity;
        }

        @Override public List<NotificationExecution> findByNotificationIdOrderByAttemptNumberDesc(UUID notificationId) { return List.of(); }
        @Override public void flush() {}
        @Override public <S extends NotificationExecution> S saveAndFlush(S entity) { return entity; }
        @Override public <S extends NotificationExecution> List<S> saveAllAndFlush(Iterable<S> entities) { return List.of(); }
        @Override public void deleteAllInBatch(Iterable<NotificationExecution> entities) {}
        @Override public void deleteAllByIdInBatch(Iterable<UUID> uuids) {}
        @Override public void deleteAllInBatch() {}
        @Override public NotificationExecution getOne(UUID uuid) { return null; }
        @Override public NotificationExecution getById(UUID uuid) { return null; }
        @Override public NotificationExecution getReferenceById(UUID uuid) { return null; }
        @Override public <S extends NotificationExecution> Optional<S> findOne(Example<S> example) { return Optional.empty(); }
        @Override public <S extends NotificationExecution> List<S> findAll(Example<S> example) { return List.of(); }
        @Override public <S extends NotificationExecution> List<S> findAll(Example<S> example, Sort sort) { return List.of(); }
        @Override public <S extends NotificationExecution> Page<S> findAll(Example<S> example, Pageable pageable) { return Page.empty(); }
        @Override public <S extends NotificationExecution> long count(Example<S> example) { return 0; }
        @Override public <S extends NotificationExecution> boolean exists(Example<S> example) { return false; }
        @Override public <S extends NotificationExecution, R> R findBy(Example<S> example, Function<FluentQuery.FetchableFluentQuery<S>, R> queryFunction) { return null; }
        @Override public <S extends NotificationExecution> List<S> saveAll(Iterable<S> entities) { return List.of(); }
        @Override public Optional<NotificationExecution> findById(UUID uuid) { return Optional.empty(); }
        @Override public boolean existsById(UUID uuid) { return false; }
        @Override public List<NotificationExecution> findAll() { return List.of(); }
        @Override public List<NotificationExecution> findAllById(Iterable<UUID> uuids) { return List.of(); }
        @Override public long count() { return 0; }
        @Override public void deleteById(UUID uuid) {}
        @Override public void delete(NotificationExecution entity) {}
        @Override public void deleteAllById(Iterable<? extends UUID> uuids) {}
        @Override public void deleteAll(Iterable<? extends NotificationExecution> entities) {}
        @Override public void deleteAll() {}
        @Override public List<NotificationExecution> findAll(Sort sort) { return List.of(); }
        @Override public Page<NotificationExecution> findAll(Pageable pageable) { return Page.empty(); }
        @Override public List<NotificationExecution> findByExecutedAtAfter(Instant since) { return List.of(); }
        @Override public long countByProviderSince(String provider, Instant since) { return 0; }
        @Override public long countSuccessByProviderSince(String provider, Instant since) { return 0; }
    }
}

