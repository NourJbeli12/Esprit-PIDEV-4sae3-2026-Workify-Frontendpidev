package com.workify.userservice.service;

import com.workify.userservice.domain.AccountStatus;
import com.workify.userservice.domain.Role;
import com.workify.userservice.domain.User;
import com.workify.userservice.repository.UserRepository;
import com.workify.userservice.web.dto.UserProfileDto;
import com.workify.userservice.web.dto.AdminStatisticsDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminService {

    private final UserRepository userRepository;
    private final KeycloakAdminService keycloakAdminService;
    private final UserProfileService userProfileService;

    @Transactional(readOnly = true)
    public Page<UserProfileDto> getAllUsers(Pageable pageable, String search) {
        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(search)) {
                String searchLike = "%" + search.toLowerCase() + "%";
                Predicate namePredicate = cb.like(cb.lower(root.get("firstName")), searchLike);
                Predicate lastNamePredicate = cb.like(cb.lower(root.get("lastName")), searchLike);
                Predicate emailPredicate = cb.like(cb.lower(root.get("email")), searchLike);
                predicates.add(cb.or(namePredicate, lastNamePredicate, emailPredicate));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return userRepository.findAll(spec, pageable)
                .map(userProfileService::toDto);
    }

    @Transactional
    public UserProfileDto toggleUserStatus(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));

        boolean newStatus = user.getAccountStatus() != AccountStatus.ACTIVE;

        // Update Keycloak
        keycloakAdminService.updateUserStatus(user.getKeycloakId(), newStatus);

        // Update Local DB
        user.setAccountStatus(newStatus ? AccountStatus.ACTIVE : AccountStatus.INACTIVE);
        userRepository.save(user);

        log.info("Admin toggled user status: {} -> {}", user.getEmail(), user.getAccountStatus());
        return userProfileService.toDto(user);
    }

    @Transactional(readOnly = true)
    public AdminStatisticsDto getStatistics() {
        long totalUsers = userRepository.count();
        long activeFreelancers = userRepository.countByRoleAndAccountStatus(Role.FREELANCER, AccountStatus.ACTIVE);

        return AdminStatisticsDto.builder()
                .totalUsers(totalUsers)
                .activeFreelancers(activeFreelancers)
                .projectsInProgress(0) // Mocked as requested
                .monthlyRevenue(0.0) // Mocked as requested
                .build();
    }
}
