package com.workify.userservice.repository;

import com.workify.userservice.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
    Optional<User> findByKeycloakId(String keycloakId);

    Optional<User> findByEmail(String email);

    boolean existsByKeycloakId(String keycloakId);

    java.util.List<User> findAllByRole(com.workify.userservice.domain.Role role);

    long countByRole(com.workify.userservice.domain.Role role);

    long countByRoleAndAccountStatus(com.workify.userservice.domain.Role role,
            com.workify.userservice.domain.AccountStatus accountStatus);
}
