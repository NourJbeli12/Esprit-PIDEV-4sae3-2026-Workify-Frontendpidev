package com.workify.userservice.web;

import com.workify.userservice.domain.User;
import com.workify.userservice.domain.Competence;
import com.workify.userservice.service.AiService;
import com.workify.userservice.service.UserProfileService;
import com.workify.userservice.service.KeycloakAdminService;
import com.workify.userservice.repository.UserRepository;
import com.workify.userservice.web.dto.RegistrationRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({ "/api/registration", "/registration" })
@RequiredArgsConstructor
@Slf4j
public class RegistrationController {

    private final AiService aiService;
    private final UserProfileService userProfileService;
    private final KeycloakAdminService keycloakAdminService;
    private final UserRepository userRepository;

    @PostMapping("/extract-competences")
    public ResponseEntity<List<String>> extract(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "role", required = false) String role) {
        try {
            List<String> competences = aiService.extractCompetences(file.getBytes(), role);
            return ResponseEntity.ok(competences);
        } catch (java.io.IOException e) {
            log.error("Failed to read file bytes", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping(value = "/submit", consumes = { "multipart/form-data" })
    public ResponseEntity<?> submit(
            @Valid @RequestPart("data") RegistrationRequest request,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        log.info("Registering user: {}", request.getEmail());

        try {
            // Check if local profile already exists
            if (userRepository.findByEmail(request.getEmail()).isPresent()) {
                return ResponseEntity.status(409).body(Map.of("error", "Un utilisateur avec cet email existe déjà."));
            }

            // 1. Create in Keycloak
            String keycloakId = keycloakAdminService.createUser(
                    request.getEmail(),
                    request.getPassword(),
                    request.getFirstName(),
                    request.getLastName(),
                    request.getRole().name());

            // 2. Create local profile
            User user = User.builder()
                    .keycloakId(keycloakId)
                    .email(request.getEmail())
                    .firstName(request.getFirstName())
                    .lastName(request.getLastName())
                    .phone(request.getPhone())
                    .role(request.getRole())
                    .build();

            if (request.getCompetences() != null) {
                request.getCompetences().forEach(name -> {
                    user.addCompetence(Competence.builder().name(name).build());
                });
            }

            userRepository.save(user);

            // 3. Save avatar if present
            if (file != null && !file.isEmpty()) {
                try {
                    userProfileService.saveAvatar(user, file);
                } catch (Exception e) {
                    log.error("Failed to save avatar for user {}", request.getEmail(), e);
                    // Don't fail registration if avatar fails? Or fail?
                    // Let's log but consider registration success.
                }
            }

            return ResponseEntity.ok(Map.of("message", "Compte créé avec succès", "userId", keycloakId));
        } catch (RuntimeException e) {
            String message = e.getMessage();
            if (message != null && message.contains("409")) {
                return ResponseEntity.status(409)
                        .body(Map.of("error", "Un utilisateur avec cet email existe déjà dans Keycloak."));
            }
            log.error("Registration failed for user: {}", request.getEmail(), e);
            return ResponseEntity.status(500).body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            log.error("Registration failed for user: {}", request.getEmail(), e);
            return ResponseEntity.status(500).body(Map.of("error", "Une erreur interne est survenue."));
        }
    }

    @GetMapping("/check-email")
    public ResponseEntity<Map<String, Boolean>> checkEmail(@RequestParam("email") String email) {
        boolean exists = userRepository.findByEmail(email).isPresent();
        return ResponseEntity.ok(Map.of("exists", exists));
    }
}
