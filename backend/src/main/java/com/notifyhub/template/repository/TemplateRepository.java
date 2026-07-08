package com.notifyhub.template.repository;

import com.notifyhub.template.entity.Template;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TemplateRepository extends JpaRepository<Template, UUID> {

    Optional<Template> findByApplicationIdAndNameAndActiveTrue(UUID applicationId, String name);

    List<Template> findByApplicationIdAndDeletedFalse(UUID applicationId);

    List<Template> findByApplicationIdAndNameAndDeletedFalse(UUID applicationId, String name);

    Optional<Template> findByIdAndApplicationId(UUID id, UUID applicationId);

    Optional<Template> findByApplicationIdAndNameAndVersion(UUID applicationId, String name, int version);

    List<Template> findByApplicationIdAndNameAndDeletedFalseOrderByVersionDesc(UUID applicationId, String name);
}
