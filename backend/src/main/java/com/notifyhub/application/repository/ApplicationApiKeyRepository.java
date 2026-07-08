package com.notifyhub.application.repository;

import com.notifyhub.application.entity.ApplicationApiKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ApplicationApiKeyRepository extends JpaRepository<ApplicationApiKey, UUID> {

    Optional<ApplicationApiKey> findByKeyHashAndActiveTrue(String keyHash);

    List<ApplicationApiKey> findByApplicationIdAndActiveTrue(UUID applicationId);

    List<ApplicationApiKey> findAllByActiveTrue();
}
