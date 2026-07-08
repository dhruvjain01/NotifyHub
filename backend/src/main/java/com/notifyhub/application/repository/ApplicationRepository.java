package com.notifyhub.application.repository;

import com.notifyhub.application.entity.Application;
import com.notifyhub.application.entity.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, UUID> {

    Optional<Application> findByName(String name);

    List<Application> findByStatusNot(ApplicationStatus status);

    List<Application> findByOwnerIdAndStatusNot(UUID ownerId, ApplicationStatus status);

    Optional<Application> findByIdAndOwnerId(UUID id, UUID ownerId);

    Optional<Application> findByNameAndOwnerId(String name, UUID ownerId);
}
