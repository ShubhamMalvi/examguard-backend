
package com.examguard.proctoring;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.examguard.attempt.AttemptStatus;
import com.examguard.attempt.ExamAttempt;
import com.examguard.attempt.ExamAttemptRepository;
import com.examguard.assignment.ExamAssignment;
import com.examguard.exam.Exam;
import com.examguard.exam.ExamRepository;
import com.examguard.proctoring.dto.AssignProctorRequest;
import com.examguard.proctoring.dto.ProctorAssignmentResponse;
import com.examguard.proctoring.dto.ProctorSessionResponse;
import com.examguard.proctoring.dto.ProctoringEventRequest;
import com.examguard.proctoring.dto.ProctoringEventResponse;
import com.examguard.proctoring.dto.ReviewProctoringEventRequest;
import com.examguard.proctoring.dto.StartProctorSessionRequest;
import com.examguard.proctoring.repository.ProctorAssignmentRepository;
import com.examguard.proctoring.repository.ProctorSessionRepository;
import com.examguard.proctoring.repository.ProctoringEventRepository;
import com.examguard.user.Role;
import com.examguard.user.RoleName;
import com.examguard.user.User;
import com.examguard.user.UserRepository;

@Service
public class ProctoringService {

    private final ProctorAssignmentRepository proctorAssignmentRepository;
    private final ProctorSessionRepository proctorSessionRepository;
    private final ProctoringEventRepository proctoringEventRepository;
    private final UserRepository userRepository;
    private final ExamRepository examRepository;
    private final ExamAttemptRepository examAttemptRepository;

    private static final Set<String> ALLOWED_EVENTS = Set.of(
        "TAB_SWITCH",
        "FULLSCREEN_EXIT",
        "CAMERA_INTERRUPTED",
        "CAMERA_PERMISSION_DENIED",
        "CONNECTION_LOST",
        "CONNECTION_RESTORED"
    );

    public ProctoringService(
            ProctorAssignmentRepository proctorAssignmentRepository,
            ProctorSessionRepository proctorSessionRepository,
            ProctoringEventRepository proctoringEventRepository,
            UserRepository userRepository,
            ExamRepository examRepository,
            ExamAttemptRepository examAttemptRepository) {

        this.proctorAssignmentRepository = proctorAssignmentRepository;
        this.proctorSessionRepository = proctorSessionRepository;
        this.proctoringEventRepository = proctoringEventRepository;
        this.userRepository = userRepository;
        this.examRepository = examRepository;
        this.examAttemptRepository = examAttemptRepository;
    }

    // --------------------------------------------------
    // CURRENT AUTHENTICATED USER
    // --------------------------------------------------

    private User getCurrentUser() {

        Authentication authentication =
            SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Authentication required"
            );
        }

        String username;

        Object principal = authentication.getPrincipal();

        if (principal instanceof UserDetails userDetails) {
            username = userDetails.getUsername();
        } else {
            username = authentication.getName();
        }

        return userRepository.findByUsername(username)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Authenticated user not found"
            ));
    }

    private boolean hasRole(User user, RoleName roleName) {

        return user.getRoles().stream()
            .map(Role::getName)
            .anyMatch(roleName::equals);
    }

    private void requireAdmin(User user) {

        if (!hasRole(user, RoleName.ADMIN)) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Administrator access required"
            );
        }
    }

    private void requireProctor(User user) {

        if (!hasRole(user, RoleName.PROCTOR)) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Proctor access required"
            );
        }
    }

    private void requireStudent(User user) {

        if (!hasRole(user, RoleName.STUDENT)) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Student access required"
            );
        }
    }

    // --------------------------------------------------
    // ADMIN: ASSIGN PROCTORS TO AN EXAMINATION
    // --------------------------------------------------

    @Transactional
    public List<ProctorAssignmentResponse> assignProctors(
            Long examId,
            AssignProctorRequest request) {

        User admin = getCurrentUser();
        requireAdmin(admin);

        Exam exam = examRepository.findById(examId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Examination not found"
            ));

        if (request == null || request.proctorIds() == null
                || request.proctorIds().isEmpty()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Select at least one proctor"
            );
        }

        List<User> proctors = userRepository
            .findDistinctByIdInAndActiveTrueAndRoles_Name(
                request.proctorIds(),
                RoleName.PROCTOR
            );

        if (proctors.size() != request.proctorIds().stream()
                .distinct().count()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "One or more selected proctors are invalid or inactive"
            );
        }

        for (User proctor : proctors) {

            if (!proctorAssignmentRepository
                    .existsByExam_IdAndProctor_Id(
                        examId,
                        proctor.getId())) {

                ProctorAssignment assignment =
                    new ProctorAssignment();

                assignment.setExam(exam);
                assignment.setProctor(proctor);

                proctorAssignmentRepository.save(assignment);
            }
        }

        return proctorAssignmentRepository
            .findByExam_IdOrderByIdDesc(examId)
            .stream()
            .map(this::mapAssignment)
            .toList();
    }

    // --------------------------------------------------
    // PROCTOR: VIEW ASSIGNED EXAMINATIONS
    // --------------------------------------------------

    @Transactional(readOnly = true)
    public List<ProctorAssignmentResponse> getMyAssignedExams() {

        User proctor = getCurrentUser();
        requireProctor(proctor);

        return proctorAssignmentRepository
            .findByProctor_IdOrderByIdDesc(proctor.getId())
            .stream()
            .map(this::mapAssignment)
            .toList();
    }

    // --------------------------------------------------
    // STUDENT: START PROCTORING SESSION
    // --------------------------------------------------

    @Transactional
    public ProctorSessionResponse startSession(
            Long attemptId,
            StartProctorSessionRequest request) {

        User student = getCurrentUser();
        requireStudent(student);

        ExamAttempt attempt = examAttemptRepository.findById(attemptId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Examination attempt not found"
            ));

        ExamAssignment assignment = attempt.getAssignment();

        if (!assignment.getStudent().getId().equals(student.getId())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You cannot start a session for another student's attempt"
            );
        }

        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Only an in-progress examination can be monitored"
            );
        }

        if (request == null || request.webcamConsent() == null) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Webcam consent must be specified"
            );
        }

        if (!request.webcamConsent()) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Webcam consent is required for this monitored examination"
            );
        }

        var existing = proctorSessionRepository
            .findFirstByAttempt_IdAndStatusOrderByIdDesc(
                attemptId,
                "ACTIVE"
            );

        if (existing.isPresent()) {
            return mapSession(existing.get());
        }

        ProctorSession session = new ProctorSession();

        session.setAttempt(attempt);
        session.setStartedAt(LocalDateTime.now());
        session.setWebcamConsent(true);
        session.setStatus("ACTIVE");

        List<ProctorAssignment> assignments =
            proctorAssignmentRepository
                .findByExam_IdOrderByIdDesc(
                    assignment.getExam().getId()
                );

        if (!assignments.isEmpty()) {
            session.setProctor(assignments.get(0).getProctor());
        }

        return mapSession(proctorSessionRepository.save(session));
    }

    // --------------------------------------------------
    // STUDENT: REPORT MONITORING EVENT
    // --------------------------------------------------

    @Transactional
    public ProctoringEventResponse reportEvent(
            Long sessionId,
            ProctoringEventRequest request) {

        User student = getCurrentUser();
        requireStudent(student);

        ProctorSession session = proctorSessionRepository.findById(sessionId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Proctoring session not found"
            ));

        if (!session.getAttempt().getAssignment()
                .getStudent().getId().equals(student.getId())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You cannot report events for another student's session"
            );
        }

        if (!"ACTIVE".equals(session.getStatus())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Proctoring session is not active"
            );
        }

        if (request == null || request.eventType() == null
                || !ALLOWED_EVENTS.contains(request.eventType())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Unsupported monitoring event type"
            );
        }

        ProctoringEvent event = new ProctoringEvent();

        event.setProctorSession(session);
        event.setEventType(request.eventType());
        event.setEventDescription(request.eventDescription());
        event.setSeverity(getSeverity(request.eventType()));
        event.setOccurredAt(LocalDateTime.now());
        event.setReviewed(false);

        return mapEvent(proctoringEventRepository.save(event));
    }

    // --------------------------------------------------
    // ADMIN / TEACHER / PROCTOR: VIEW SESSION EVENTS
    // --------------------------------------------------

    @Transactional(readOnly = true)
    public List<ProctoringEventResponse> getSessionEvents(Long sessionId) {

        User currentUser = getCurrentUser();

        ProctorSession session = proctorSessionRepository.findById(sessionId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Proctoring session not found"
            ));

        requireSessionAccess(currentUser, session);

        return proctoringEventRepository
            .findByProctorSession_IdOrderByOccurredAtDesc(sessionId)
            .stream()
            .map(this::mapEvent)
            .toList();
    }

    // --------------------------------------------------
    // ADMIN / TEACHER / PROCTOR: REVIEW INCIDENT
    // --------------------------------------------------

    @Transactional
    public ProctoringEventResponse reviewEvent(
            Long eventId,
            ReviewProctoringEventRequest request) {

        User reviewer = getCurrentUser();

        ProctoringEvent event = proctoringEventRepository.findById(eventId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Proctoring event not found"
            ));

        requireSessionAccess(reviewer, event.getProctorSession());

        if (request == null || request.reviewNotes() == null
                || request.reviewNotes().isBlank()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Review notes are required"
            );
        }

        event.setReviewed(true);
        event.setReviewNotes(request.reviewNotes().trim());

        return mapEvent(proctoringEventRepository.save(event));
    }

    // --------------------------------------------------
    // ADMIN: ALL PENDING EVENTS
    // TEACHER: OWN EXAM PENDING EVENTS
    // PROCTOR: ASSIGNED PENDING EVENTS
    // --------------------------------------------------

    @Transactional(readOnly = true)
    public List<ProctoringEventResponse> getUnreviewedEvents() {

        User currentUser = getCurrentUser();

        if (hasRole(currentUser, RoleName.ADMIN)) {

            return proctoringEventRepository
                .findByReviewedFalseOrderByOccurredAtDesc()
                .stream()
                .map(this::mapEvent)
                .toList();
        }

        if (hasRole(currentUser, RoleName.TEACHER)) {

            return proctoringEventRepository
                .findByProctorSession_Attempt_Assignment_Exam_CreatedBy_IdAndReviewedFalseOrderByOccurredAtDesc(
                    currentUser.getId()
                )
                .stream()
                .map(this::mapEvent)
                .toList();
        }

        requireProctor(currentUser);

        return proctoringEventRepository
            .findByProctorSession_Proctor_IdAndReviewedFalseOrderByOccurredAtDesc(
                currentUser.getId()
            )
            .stream()
            .map(this::mapEvent)
            .toList();
    }

    // --------------------------------------------------
    // ACCESS CONTROL
    // ADMIN: ALL SESSIONS
    // TEACHER: OWN EXAMINATIONS
    // PROCTOR: ASSIGNED SESSIONS
    // --------------------------------------------------

    private void requireSessionAccess(
            User user,
            ProctorSession session) {

        if (hasRole(user, RoleName.ADMIN)) {
            return;
        }

        if (hasRole(user, RoleName.TEACHER)) {

            Long examOwnerId = session.getAttempt()
                .getAssignment()
                .getExam()
                .getCreatedBy()
                .getId();

            if (!examOwnerId.equals(user.getId())) {

                throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You can only access proctoring sessions for your own examinations"
                );
            }

            return;
        }

        requireProctor(user);

        if (session.getProctor() == null
                || !session.getProctor().getId().equals(user.getId())) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "This session is not assigned to you"
            );
        }
    }

    // --------------------------------------------------
    // EVENT SEVERITY
    // --------------------------------------------------

    private String getSeverity(String eventType) {

        return switch (eventType) {

            case "CAMERA_INTERRUPTED",
                 "CAMERA_PERMISSION_DENIED" -> "HIGH";

            case "TAB_SWITCH",
                 "FULLSCREEN_EXIT",
                 "CONNECTION_LOST" -> "MEDIUM";

            default -> "LOW";
        };
    }

    // --------------------------------------------------
    // DTO MAPPERS
    // --------------------------------------------------

    private ProctorAssignmentResponse mapAssignment(
            ProctorAssignment assignment) {

        User proctor = assignment.getProctor();

        return new ProctorAssignmentResponse(
            assignment.getId(),
            assignment.getExam().getId(),
            assignment.getExam().getTitle(),
            proctor.getId(),
            proctor.getFirstName() + " " + proctor.getLastName(),
            proctor.getUsername(),
            assignment.getAssignedAt()
        );
    }

    private ProctorSessionResponse mapSession(ProctorSession session) {

        return new ProctorSessionResponse(
            session.getId(),
            session.getAttempt().getId(),
            session.getProctor() != null
                ? session.getProctor().getId()
                : null,
            session.getStatus(),
            session.isWebcamConsent(),
            session.getStartedAt(),
            session.getEndedAt()
        );
    }

    private ProctoringEventResponse mapEvent(ProctoringEvent event) {

        return new ProctoringEventResponse(
            event.getId(),
            event.getProctorSession().getId(),
            event.getEventType(),
            event.getEventDescription(),
            event.getSeverity(),
            event.getOccurredAt(),
            event.isReviewed(),
            event.getReviewNotes()
        );
    }
}
