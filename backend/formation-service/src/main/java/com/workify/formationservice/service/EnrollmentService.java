package com.workify.formationservice.service;

import com.workify.formationservice.domain.*;
import com.workify.formationservice.repository.*;
import com.workify.formationservice.web.dto.CertificateRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
@RequiredArgsConstructor
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final LessonProgressRepository lessonProgressRepository;
    private final FormationRepository formationRepository;
    private final LessonRepository lessonRepository;
    private final CertificateService certificateService;

    @Transactional
    public Enrollment enrollUser(String userId, Long formationId) {
        Formation formation = formationRepository.findById(formationId)
                .orElseThrow(() -> new RuntimeException("Formation not found"));

        Optional<Enrollment> existing = enrollmentRepository.findByUserIdAndFormationId(userId, formationId);
        if (existing.isPresent()) {
            return existing.get();
        }

        log.info("Creating new enrollment for user {} in formation {}", userId, formationId);
        Enrollment enrollment = Enrollment.builder()
                .userId(userId)
                .formation(formation)
                .status(EnrollmentStatus.ENROLLED)
                .enrolledAt(LocalDateTime.now())
                .build();

        Enrollment saved = enrollmentRepository.save(enrollment);
        log.info("User {} successfully enrolled in formation {}. Enrollment ID: {}", userId, formationId,
                saved.getId());
        return saved;
    }

    public List<Enrollment> getUserEnrollments(String userId) {
        log.info("Fetching enrollments for user {}", userId);
        return enrollmentRepository.findByUserId(userId);
    }

    public Optional<Enrollment> getEnrollment(String userId, Long formationId) {
        return enrollmentRepository.findByUserIdAndFormationId(userId, formationId);
    }

    @Transactional
    public void completeLesson(String userId, Long lessonId) {
        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new RuntimeException("Lesson not found"));

        LessonProgress progress = lessonProgressRepository.findByUserIdAndLessonId(userId, lessonId)
                .orElse(LessonProgress.builder()
                        .userId(userId)
                        .lesson(lesson)
                        .build());

        if (!progress.isCompleted()) {
            progress.setCompleted(true);
            progress.setCompletedAt(LocalDateTime.now());
            lessonProgressRepository.save(progress);
            log.info("User {} completed lesson {}", userId, lessonId);

            checkAndCompleteFormation(userId, lesson.getChapter().getFormation().getId());
        }
    }

    private void checkAndCompleteFormation(String userId, Long formationId) {
        Enrollment enrollment = enrollmentRepository.findByUserIdAndFormationId(userId, formationId)
                .orElseThrow(() -> new RuntimeException("Enrollment not found"));

        if (enrollment.getStatus() == EnrollmentStatus.COMPLETED) {
            return;
        }

        long totalLessons = lessonRepository.countByChapterFormationId(formationId);
        long completedLessons = lessonProgressRepository.findByUserIdAndLessonChapterFormationId(userId, formationId)
                .stream().filter(LessonProgress::isCompleted).count();

        if (totalLessons > 0 && completedLessons >= totalLessons) {
            enrollment.setStatus(EnrollmentStatus.COMPLETED);
            enrollment.setCompletedAt(LocalDateTime.now());
            enrollmentRepository.save(enrollment);
            log.info("User {} COMPLETED formation {}. Issuing certificate...", userId, formationId);

            certificateService.issueCertificate(CertificateRequest.builder()
                    .userId(userId)
                    .formationId(formationId)
                    .build());
        }
    }
}
