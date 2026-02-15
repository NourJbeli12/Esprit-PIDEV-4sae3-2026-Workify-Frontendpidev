package com.workify.userservice.service;

import com.workify.userservice.domain.AccountStatus;
import com.workify.userservice.domain.Competence;
import com.workify.userservice.domain.Role;
import com.workify.userservice.domain.User;
import com.workify.userservice.config.UploadConfig;
import com.workify.userservice.repository.UserRepository;
import com.workify.userservice.security.KeycloakPrincipal;
import com.workify.userservice.web.dto.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserProfileService {

    private final UserRepository userRepository;
    private final UploadConfig uploadConfig;

    @Transactional(readOnly = true)
    public UserProfileDto getOrCreateProfile(Authentication auth) {
        String keycloakId = KeycloakPrincipal.getKeycloakId(auth);
        String email = KeycloakPrincipal.getEmail(auth);
        String finalEmail = (email == null || email.isBlank())
                ? KeycloakPrincipal.getPreferredUsername(auth)
                : email;
        if (keycloakId == null || keycloakId.isBlank()) {
            throw new IllegalStateException("No Keycloak subject in token");
        }

        return userRepository.findByKeycloakId(keycloakId)
                .map(this::toDto)
                .orElseGet(() -> createUserFromKeycloak(keycloakId, finalEmail, auth));
    }

    @Transactional
    public UserProfileDto createUserFromKeycloak(String keycloakId, String email, Authentication auth) {
        Role role = mapRoleFromKeycloak(KeycloakPrincipal.getRealmRoles(auth));
        User user = User.builder()
                .keycloakId(keycloakId)
                .email(email != null ? email : keycloakId)
                .firstName(KeycloakPrincipal.getFirstName(auth))
                .lastName(KeycloakPrincipal.getLastName(auth))
                .role(role)
                .accountStatus(AccountStatus.ACTIVE)
                .build();
        user = userRepository.save(user);
        log.info("Created user profile for keycloakId={}", keycloakId);
        return toDto(user);
    }

    @Transactional
    public UserProfileDto updateProfile(Authentication auth, UpdateProfileRequest request) {
        User user = getCurrentUser(auth);
        if (request.getFirstName() != null)
            user.setFirstName(request.getFirstName());
        if (request.getLastName() != null)
            user.setLastName(request.getLastName());
        if (request.getPhone() != null)
            user.setPhone(request.getPhone());
        if (request.getRib() != null)
            user.setRib(request.getRib());
        if (request.getTitle() != null)
            user.setTitle(request.getTitle());
        if (request.getBio() != null)
            user.setBio(request.getBio());
        if (request.getHourlyRate() != null)
            user.setHourlyRate(request.getHourlyRate());
        if (request.getLocation() != null)
            user.setLocation(request.getLocation());
        user.setUpdatedAt(java.time.Instant.now());
        user = userRepository.save(user);
        return toDto(user);
    }

    @Transactional
    public UserProfileDto uploadProfilePicture(Authentication auth, MultipartFile file) {
        User user = getCurrentUser(auth);
        saveAvatar(user, file);
        return toDto(user);
    }

    @Transactional
    public void saveAvatar(User user, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return; // Or throw exception based on requirement
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("Only images are allowed");
        }

        String originalFilename = file.getOriginalFilename();
        String ext = originalFilename != null && originalFilename.contains(".")
                ? originalFilename.substring(originalFilename.lastIndexOf('.'))
                : ".jpg";
        String filename = user.getId() + "_" + UUID.randomUUID() + ext;
        Path dir = Path.of(uploadConfig.getProfileDir());
        try {
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }
            Path target = dir.resolve(filename);
            Files.copy(file.getInputStream(), target);
        } catch (IOException e) {
            throw new RuntimeException("Failed to save profile picture", e);
        }

        String previous = user.getProfilePicture();
        if (previous != null) {
            Path oldPath = dir.resolve(Path.of(previous).getFileName().toString());
            try {
                Files.deleteIfExists(oldPath);
            } catch (IOException ignored) {
            }
        }
        user.setProfilePicture("/api/users/me/avatar/" + filename);
        user.setUpdatedAt(java.time.Instant.now());
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public byte[] getProfilePictureContent(String filename) throws IOException {
        Path path = Path.of(uploadConfig.getProfileDir()).resolve(filename);
        if (!Files.exists(path)) {
            return null;
        }
        return Files.readAllBytes(path);
    }

    @Transactional
    public CompetenceDto addCompetence(Authentication auth, AddCompetenceRequest request) {
        User user = getCurrentUser(auth);
        Competence c = Competence.builder().name(request.getName().trim()).build();
        user.addCompetence(c);
        user.setUpdatedAt(java.time.Instant.now());
        userRepository.save(user);
        return new CompetenceDto(c.getId(), c.getName());
    }

    @Transactional
    public void removeCompetence(Authentication auth, Long competenceId) {
        User user = getCurrentUser(auth);
        Competence toRemove = user.getCompetences().stream()
                .filter(c -> c.getId().equals(competenceId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Competence not found"));
        user.removeCompetence(toRemove);
        user.setUpdatedAt(java.time.Instant.now());
        userRepository.save(user);
    }

    private User getCurrentUser(Authentication auth) {
        String keycloakId = KeycloakPrincipal.getKeycloakId(auth);
        return userRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new IllegalStateException("User profile not found"));
    }

    @Transactional(readOnly = true)
    public List<UserProfileDto> getAllFreelancers() {
        return userRepository.findAllByRole(Role.FREELANCER).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserProfileDto getFreelancerById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Freelancer not found"));
        if (user.getRole() != Role.FREELANCER) {
            throw new RuntimeException("User is not a freelancer");
        }
        return toDto(user);
    }

    public UserProfileDto toDto(User u) {
        List<CompetenceDto> comps = u.getCompetences().stream()
                .map(c -> new CompetenceDto(c.getId(), c.getName()))
                .toList();
        return UserProfileDto.builder()
                .id(u.getId())
                .keycloakId(u.getKeycloakId())
                .firstName(u.getFirstName())
                .lastName(u.getLastName())
                .email(u.getEmail())
                .phone(u.getPhone())
                .profilePicture(u.getProfilePicture())
                .role(u.getRole())
                .accountStatus(u.getAccountStatus())
                .inscriptionDate(u.getInscriptionDate())
                .updatedAt(u.getUpdatedAt())
                .rib(u.getRib())
                .title(u.getTitle())
                .bio(u.getBio())
                .hourlyRate(u.getHourlyRate())
                .location(u.getLocation())
                .competences(comps)
                .build();
    }

    private Role mapRoleFromKeycloak(List<String> realmRoles) {
        if (realmRoles == null)
            return Role.FREELANCER;
        if (realmRoles.contains("admin"))
            return Role.ADMIN;
        if (realmRoles.contains("client"))
            return Role.CLIENT;
        if (realmRoles.contains("service_desk"))
            return Role.SERVICE_DESK;
        if (realmRoles.contains("partner"))
            return Role.PARTNER;
        return Role.FREELANCER;
    }
}
