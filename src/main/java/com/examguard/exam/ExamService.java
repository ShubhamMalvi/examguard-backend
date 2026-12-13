
package com.examguard.exam;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.examguard.assignment.ExamAssignmentRepository;
import com.examguard.attempt.ExamAttemptRepository;
import com.examguard.exam.dto.ExamQuestionRequest;
import com.examguard.exam.dto.ExamQuestionResponse;
import com.examguard.exam.dto.ExamRequest;
import com.examguard.exam.dto.ExamResponse;
import com.examguard.institution.Institution;
import com.examguard.institution.InstitutionRepository;
import com.examguard.question.Question;
import com.examguard.question.QuestionRepository;
import com.examguard.result.ExamResultRepository;
import com.examguard.subject.Subject;
import com.examguard.subject.SubjectRepository;
import com.examguard.user.User;
import com.examguard.user.UserRepository;

@Service
@Transactional
public class ExamService {

    private final ExamRepository examRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final InstitutionRepository institutionRepository;
    private final SubjectRepository subjectRepository;
    private final QuestionRepository questionRepository;
    private final UserRepository userRepository;

    private final ExamAssignmentRepository examAssignmentRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final ExamResultRepository examResultRepository;
    private final JdbcTemplate jdbcTemplate;

    public ExamService(
            ExamRepository examRepository,
            ExamQuestionRepository examQuestionRepository,
            InstitutionRepository institutionRepository,
            SubjectRepository subjectRepository,
            QuestionRepository questionRepository,
            UserRepository userRepository,
            ExamAssignmentRepository examAssignmentRepository,
            ExamAttemptRepository examAttemptRepository,
            ExamResultRepository examResultRepository,
            JdbcTemplate jdbcTemplate) {

        this.examRepository = examRepository;
        this.examQuestionRepository = examQuestionRepository;
        this.institutionRepository = institutionRepository;
        this.subjectRepository = subjectRepository;
        this.questionRepository = questionRepository;
        this.userRepository = userRepository;

        this.examAssignmentRepository = examAssignmentRepository;
        this.examAttemptRepository = examAttemptRepository;
        this.examResultRepository = examResultRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    // CREATE EXAM

    public ExamResponse createExam(ExamRequest request) {

        validateExamRequest(request);

        Institution institution = institutionRepository
                .findById(request.getInstitutionId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Institution not found"));

        if (!institution.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Institution is inactive");
        }

        Subject subject = subjectRepository
                .findById(request.getSubjectId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Subject not found"));

        if (!subject.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Subject is inactive");
        }

        if (!subject.getInstitution().getId()
                .equals(institution.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Subject does not belong to the selected institution");
        }

        User creator = getCurrentUser();

        Exam exam = new Exam();

        exam.setInstitution(institution);
        exam.setSubject(subject);
        exam.setCreatedBy(creator);
        exam.setTitle(request.getTitle().trim());
        exam.setDescription(normalizeDescription(request.getDescription()));
        exam.setDurationMinutes(request.getDurationMinutes());
        exam.setTotalMarks(request.getTotalMarks());
        exam.setStartTime(request.getStartTime());
        exam.setEndTime(request.getEndTime());
        exam.setPassMarks(request.getPassMarks());
        exam.setRandomizeQuestions(request.isRandomizeQuestions());
        exam.setRandomizeOptions(request.isRandomizeOptions());
        exam.setNegativeMarking(request.isNegativeMarking());
        exam.setWebcamRequired(request.isWebcamRequired());
        exam.setStatus(ExamStatus.DRAFT);

        Exam savedExam = examRepository.saveAndFlush(exam);

        saveExamQuestions(savedExam, request.getQuestions(), subject);

        return getExamResponse(savedExam);
    }

    // GET ALL EXAMS

    @Transactional(readOnly = true)
    public List<ExamResponse> getAllExams() {

        User currentUser = getCurrentUser();

        List<Exam> exams;

        if (isAdmin()) {
            exams = examRepository.findAllWithDetails();
        } else {
            exams = examRepository
                    .findByCreatedBy_IdOrderByIdDesc(currentUser.getId());
        }

        return exams.stream()
                .map(this::getExamResponse)
                .toList();
    }

    // GET EXAM BY ID

    @Transactional(readOnly = true)
    public ExamResponse getExamById(Long id) {

        Exam exam = findExam(id);

        checkExamAccess(exam);

        return getExamResponse(exam);
    }

    // UPDATE EXAM

    public ExamResponse updateExam(Long id, ExamRequest request) {

        Exam exam = findExam(id);

        checkExamAccess(exam);
        checkEditable(exam);

        validateExamRequest(request);

        Institution institution = institutionRepository
                .findById(request.getInstitutionId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Institution not found"));

        if (!institution.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Institution is inactive");
        }

        Subject subject = subjectRepository
                .findById(request.getSubjectId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Subject not found"));

        if (!subject.isActive()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Subject is inactive");
        }

        if (!subject.getInstitution().getId()
                .equals(institution.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Subject does not belong to the selected institution");
        }

        exam.setInstitution(institution);
        exam.setSubject(subject);
        exam.setTitle(request.getTitle().trim());
        exam.setDescription(normalizeDescription(request.getDescription()));
        exam.setDurationMinutes(request.getDurationMinutes());
        exam.setTotalMarks(request.getTotalMarks());
        exam.setStartTime(request.getStartTime());
        exam.setEndTime(request.getEndTime());
        exam.setPassMarks(request.getPassMarks());
        exam.setRandomizeQuestions(request.isRandomizeQuestions());
        exam.setRandomizeOptions(request.isRandomizeOptions());
        exam.setNegativeMarking(request.isNegativeMarking());
        exam.setWebcamRequired(request.isWebcamRequired());

        examRepository.saveAndFlush(exam);

        examQuestionRepository.deleteByExam_Id(exam.getId());
        examQuestionRepository.flush();

        saveExamQuestions(exam, request.getQuestions(), subject);

        return getExamResponse(exam);
    }

    // PUBLISH EXAM

    public ExamResponse publishExam(Long id) {

        Exam exam = findExam(id);

        checkExamAccess(exam);

        if (exam.getStatus() != ExamStatus.DRAFT
                && exam.getStatus() != ExamStatus.SCHEDULED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only draft or scheduled exams can be published");
        }

        long questionCount = examQuestionRepository.countByExam_Id(id);

        if (questionCount == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "An exam must contain at least one question");
        }

        exam.setStatus(ExamStatus.PUBLISHED);

        examRepository.save(exam);

        return getExamResponse(exam);
    }

    // CANCEL EXAM

    public ExamResponse cancelExam(Long id) {

        Exam exam = findExam(id);

        checkExamAccess(exam);

        if (exam.getStatus() == ExamStatus.CANCELLED
                || exam.getStatus() == ExamStatus.COMPLETED
                || exam.getStatus() == ExamStatus.IN_PROGRESS) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This exam cannot be cancelled in its current status");
        }

        exam.setStatus(ExamStatus.CANCELLED);

        examRepository.save(exam);

        return getExamResponse(exam);
    }

    // DELETE EXAM - ADMIN ONLY

    public void deleteExam(Long id) {

        if (!isAdmin()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only administrators can delete examinations");
        }

        Exam exam = findExam(id);

        // Prevent deletion when students have been assigned.
        if (examAssignmentRepository.existsByExam_Id(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This examination cannot be deleted because students have been assigned");
        }

        // Prevent deletion when attempts exist.
        if (examAttemptRepository.existsByAssignment_Exam_Id(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This examination cannot be deleted because examination attempts exist");
        }

        // Prevent deletion when results exist.
        if (examResultRepository.existsByAttempt_Assignment_Exam_Id(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This examination cannot be deleted because examination results exist");
        }

        // Prevent deletion when proctors have been assigned.
        Long proctorAssignmentCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM proctor_assignments WHERE exam_id = ?",
                Long.class,
                id
        );

        if (proctorAssignmentCount != null
                && proctorAssignmentCount > 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This examination cannot be deleted because proctors have been assigned");
        }

        // Delete exam-question links only.
        // Original questions are not deleted.
        examQuestionRepository.deleteByExam_Id(id);
        examQuestionRepository.flush();

        // Delete the examination.
        examRepository.delete(exam);
        examRepository.flush();
    }

    // VALIDATE EXAM DETAILS

    private void validateExamRequest(ExamRequest request) {

        if (request.getStartTime() == null
                || request.getEndTime() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Exam start time and end time are required");
        }

        if (!request.getEndTime().isAfter(request.getStartTime())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Exam end time must be after start time");
        }

        long availableMinutes = Duration.between(
                request.getStartTime(),
                request.getEndTime()
        ).toMinutes();

        if (request.getDurationMinutes() > availableMinutes) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Exam duration cannot exceed the available schedule window");
        }

        if (request.getTotalMarks() == null
                || request.getTotalMarks().signum() <= 0
                || request.getTotalMarks().precision() > 10
                || request.getTotalMarks().scale() > 2) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Total marks must be positive and support at most 2 decimal places");
        }

        if (request.getPassMarks() != null) {

            if (request.getPassMarks().signum() < 0
                    || request.getPassMarks().scale() > 2
                    || request.getPassMarks().precision() > 10) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Pass marks must be non-negative and support at most 2 decimal places");
            }

            if (request.getPassMarks()
                    .compareTo(request.getTotalMarks()) > 0) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Pass marks cannot exceed total marks");
            }
        }

        if (request.getQuestions() == null
                || request.getQuestions().isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "At least one question is required");
        }
    }

    // SAVE SELECTED QUESTIONS

    private void saveExamQuestions(
            Exam exam,
            List<ExamQuestionRequest> requestedQuestions,
            Subject subject) {

        Set<Long> selectedQuestionIds = new HashSet<>();

        List<ExamQuestion> examQuestions = new ArrayList<>();

        BigDecimal calculatedTotal = BigDecimal.ZERO;

        int order = 1;

        for (ExamQuestionRequest requested : requestedQuestions) {

            if (!selectedQuestionIds.add(requested.getQuestionId())) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Duplicate question ID: " + requested.getQuestionId());
            }

            BigDecimal marks = requested.getMarks();

            if (marks == null
                    || marks.signum() <= 0
                    || marks.precision() > 8
                    || marks.scale() > 2) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Question marks must be positive and support at most 2 decimal places");
            }

            Question question = questionRepository
                    .findById(requested.getQuestionId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Question not found: " + requested.getQuestionId()));

            if (!question.isActive()) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Inactive questions cannot be added to an exam");
            }

            if (!question.getSubject().getId().equals(subject.getId())) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "All exam questions must belong to the selected subject");
            }

            ExamQuestion examQuestion = new ExamQuestion();

            examQuestion.setExam(exam);
            examQuestion.setQuestion(question);
            examQuestion.setQuestionOrder(order++);
            examQuestion.setMarks(marks);

            examQuestions.add(examQuestion);

            calculatedTotal = calculatedTotal.add(marks);
        }

        if (calculatedTotal.compareTo(exam.getTotalMarks()) != 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The sum of question marks (" + calculatedTotal
                            + ") must equal exam total marks ("
                            + exam.getTotalMarks() + ")");
        }

        examQuestionRepository.saveAll(examQuestions);
        examQuestionRepository.flush();
    }

    // MAP EXAM RESPONSE

    private ExamResponse getExamResponse(Exam exam) {

        List<ExamQuestionResponse> questions =
                examQuestionRepository
                        .findByExam_IdOrderByQuestionOrderAsc(exam.getId())
                        .stream()
                        .map(item -> new ExamQuestionResponse(
                                item.getId(),
                                item.getQuestion().getId(),
                                item.getQuestion().getQuestionText(),
                                item.getQuestion().getQuestionType().name(),
                                item.getQuestion().getDifficulty().name(),
                                item.getQuestionOrder(),
                                item.getMarks()
                        ))
                        .toList();

        User creator = exam.getCreatedBy();

        String creatorName = creator.getFirstName();

        if (creator.getLastName() != null
                && !creator.getLastName().isBlank()) {

            creatorName += " " + creator.getLastName();
        }

        return new ExamResponse(
                exam.getId(),
                exam.getInstitution().getId(),
                exam.getInstitution().getName(),
                exam.getSubject().getId(),
                exam.getSubject().getName(),
                creator.getId(),
                creatorName,
                exam.getTitle(),
                exam.getDescription(),
                exam.getDurationMinutes(),
                exam.getTotalMarks(),
                exam.getStartTime(),
                exam.getEndTime(),
                exam.getPassMarks(),
                exam.isRandomizeQuestions(),
                exam.isRandomizeOptions(),
                exam.isNegativeMarking(),
                exam.isWebcamRequired(),
                exam.getStatus(),
                questions,
                exam.getCreatedAt(),
                exam.getUpdatedAt()
        );
    }

    // FIND EXAM

    private Exam findExam(Long id) {

        return examRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Exam not found"));
    }

    // CURRENT USER

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required");
        }

        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user not found"));
    }

    // ADMIN CHECK

    private boolean isAdmin() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        return authentication != null
                && authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));
    }

    // EXAM OWNERSHIP

    private void checkExamAccess(Exam exam) {

        if (isAdmin()) {
            return;
        }

        User currentUser = getCurrentUser();

        if (!exam.getCreatedBy().getId().equals(currentUser.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not have permission to access this exam");
        }
    }

    // EDITABLE STATUS

    private void checkEditable(Exam exam) {

        if (exam.getStatus() != ExamStatus.DRAFT) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only draft examinations can be edited");
        }
    }

    // NORMALIZE DESCRIPTION

    private String normalizeDescription(String description) {

        if (description == null || description.isBlank()) {
            return null;
        }

        return description.trim();
    }
}
