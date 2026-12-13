
package com.examguard.attempt;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.examguard.assignment.AssignmentStatus;
import com.examguard.assignment.ExamAssignment;
import com.examguard.assignment.ExamAssignmentRepository;
import com.examguard.attempt.dto.AttemptOptionResponse;
import com.examguard.attempt.dto.AttemptQuestionResponse;
import com.examguard.attempt.dto.SaveAnswerRequest;
import com.examguard.attempt.dto.StartAttemptResponse;
import com.examguard.attempt.dto.SubmitAttemptResponse;
import com.examguard.exam.Exam;
import com.examguard.exam.ExamQuestion;
import com.examguard.exam.ExamQuestionRepository;
import com.examguard.question.Question;
import com.examguard.question.QuestionOption;
import com.examguard.question.QuestionOptionRepository;
import com.examguard.question.QuestionRepository;
import com.examguard.question.QuestionType;
import com.examguard.result.ResultService;
import com.examguard.user.User;
import com.examguard.user.UserRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.validation.Valid;

@Service
public class ExamAttemptService {

    private final ExamAssignmentRepository assignmentRepository;
    private final ExamAttemptRepository attemptRepository;
    private final AttemptQuestionRepository attemptQuestionRepository;
    private final StudentAnswerRepository studentAnswerRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final QuestionRepository questionRepository;
    private final QuestionOptionRepository questionOptionRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;
    private final ResultService resultService;

    public ExamAttemptService(
            ExamAssignmentRepository assignmentRepository,
            ExamAttemptRepository attemptRepository,
            AttemptQuestionRepository attemptQuestionRepository,
            StudentAnswerRepository studentAnswerRepository,
            ExamQuestionRepository examQuestionRepository,
            QuestionRepository questionRepository,
            QuestionOptionRepository questionOptionRepository,
            UserRepository userRepository,
            ObjectMapper objectMapper,
            ResultService resultService
    ) {
        this.assignmentRepository = assignmentRepository;
        this.attemptRepository = attemptRepository;
        this.attemptQuestionRepository = attemptQuestionRepository;
        this.studentAnswerRepository = studentAnswerRepository;
        this.examQuestionRepository = examQuestionRepository;
        this.questionRepository = questionRepository;
        this.questionOptionRepository = questionOptionRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
        this.resultService = resultService;
    }

    // =========================================================
    // START EXAMINATION
    // =========================================================

    @Transactional
    public StartAttemptResponse startAttempt(Long assignmentId) {

        User student = getCurrentUser();

        ExamAssignment assignment = assignmentRepository
                .findByIdForUpdate(assignmentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Exam assignment not found"
                ));

        if (!assignment.getStudent().getId().equals(student.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to start this exam"
            );
        }

        Exam exam = assignment.getExam();

        if (exam.getStatus() != com.examguard.exam.ExamStatus.PUBLISHED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This exam is not published"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        if (now.isBefore(exam.getStartTime())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The exam has not started yet"
            );
        }

        if (!now.isBefore(exam.getEndTime())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The exam schedule has ended"
            );
        }

        Optional<ExamAttempt> existingAttempt =
                attemptRepository.findFirstByAssignment_IdOrderByAttemptNumberDesc(
                        assignmentId
                );

        if (existingAttempt.isPresent()) {

            ExamAttempt attempt = existingAttempt.get();

            if (attempt.getStatus() == AttemptStatus.IN_PROGRESS) {

                if (!now.isBefore(attempt.getExpiresAt())) {
                    autoSubmit(attempt);
                }

                return buildAttemptResponse(attempt, now);
            }

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An attempt has already been submitted for this assignment"
            );
        }

        if (assignment.getStatus() == AssignmentStatus.COMPLETED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This assignment has already been completed"
            );
        }

        List<ExamQuestion> examQuestions =
                examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(
                        exam.getId()
                );

        if (examQuestions.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This exam does not contain any questions"
            );
        }

        LocalDateTime expiresAt =
                now.plusMinutes(exam.getDurationMinutes());

        if (exam.getEndTime().isBefore(expiresAt)) {
            expiresAt = exam.getEndTime();
        }

        ExamAttempt attempt = new ExamAttempt();

        attempt.setAssignment(assignment);
        attempt.setAttemptNumber(1);
        attempt.setStatus(AttemptStatus.IN_PROGRESS);
        attempt.setStartedAt(now);
        attempt.setExpiresAt(expiresAt);

        attempt = attemptRepository.saveAndFlush(attempt);

        if (exam.isRandomizeQuestions()) {
            Collections.shuffle(examQuestions);
        }

        List<AttemptQuestion> snapshots = new ArrayList<>();

        int questionOrder = 1;

        for (ExamQuestion examQuestion : examQuestions) {

            Long questionId = examQuestion.getQuestion().getId();

            Question question = questionRepository
                    .findByIdWithDetails(questionId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "An exam question could not be loaded"
                    ));

            if (!question.isActive()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "An exam contains an inactive question"
                );
            }

            List<QuestionOption> options =
                    questionOptionRepository
                            .findByQuestion_IdOrderByOptionOrderAsc(
                                    question.getId()
                            );

            if (exam.isRandomizeOptions()) {
                Collections.shuffle(options);
            }

            List<Map<String, Object>> optionSnapshots =
                    new ArrayList<>();

            List<Long> correctOptionIds =
                    new ArrayList<>();

            int optionOrder = 1;

            for (QuestionOption option : options) {

                Map<String, Object> optionData = new HashMap<>();

                optionData.put("id", option.getId());
                optionData.put("optionText", option.getOptionText());
                optionData.put("optionOrder", optionOrder++);

                optionSnapshots.add(optionData);

                if (option.isCorrect()) {
                    correctOptionIds.add(option.getId());
                }
            }

            String optionsJson = writeJson(optionSnapshots);

            String correctAnswerJson;

            if (!correctOptionIds.isEmpty()) {
                correctAnswerJson = writeJson(correctOptionIds);
            } else {
                correctAnswerJson = question.getCorrectAnswer();
            }

            AttemptQuestion snapshot = new AttemptQuestion();

            snapshot.setAttempt(attempt);
            snapshot.setOriginalQuestionId(question.getId());
            snapshot.setQuestionOrder(questionOrder++);
            snapshot.setQuestionTextSnapshot(question.getQuestionText());
            snapshot.setQuestionType(question.getQuestionType());
            snapshot.setOptionsSnapshot(optionsJson);
            snapshot.setCorrectAnswerSnapshot(correctAnswerJson);
            snapshot.setMarks(examQuestion.getMarks());

            snapshot.setNegativeMarks(
                    exam.isNegativeMarking()
                            ? question.getNegativeMarks()
                            : BigDecimal.ZERO
            );

            snapshots.add(snapshot);
        }

        attemptQuestionRepository.saveAll(snapshots);

        assignment.setStatus(AssignmentStatus.STARTED);
        assignmentRepository.save(assignment);

        return buildAttemptResponse(attempt, now);
    }

    // =========================================================
    // GET EXAMINATION ATTEMPT
    // =========================================================

    @Transactional(readOnly = true)
    public StartAttemptResponse getAttempt(Long attemptId) {

        User student = getCurrentUser();

        ExamAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Exam attempt not found"
                ));

        if (!attempt.getAssignment().getStudent().getId()
                .equals(student.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to access this attempt"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        return buildAttemptResponse(attempt, now);
    }

    // =========================================================
    // SAVE / AUTOSAVE STUDENT ANSWER
    // =========================================================

    @Transactional
    public void saveAnswer(
            Long attemptId,
            @Valid SaveAnswerRequest request
    ) {

        User student = getCurrentUser();

        ExamAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Exam attempt not found"
                ));

        if (!attempt.getAssignment().getStudent().getId()
                .equals(student.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot modify another student's attempt"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This attempt is no longer active"
            );
        }

        if (!now.isBefore(attempt.getExpiresAt())) {
            autoSubmit(attempt);
            return;
        }

        AttemptQuestion attemptQuestion =
                attemptQuestionRepository.findById(
                        request.getAttemptQuestionId()
                ).orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Attempt question not found"
                ));

        if (!attemptQuestion.getAttempt().getId().equals(attemptId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This question does not belong to your attempt"
            );
        }

        validateAnswer(attemptQuestion, request.getAnswerData());

        StudentAnswer answer = studentAnswerRepository
                .findByAttemptQuestion_Id(attemptQuestion.getId())
                .orElseGet(StudentAnswer::new);

        answer.setAttemptQuestion(attemptQuestion);
        answer.setAnswerData(request.getAnswerData());
        answer.setMarkedForReview(request.isMarkedForReview());

        if (request.getAnswerData() != null
                && !request.getAnswerData().isBlank()) {
            answer.setAnsweredAt(now);
        } else {
            answer.setAnsweredAt(null);
        }

        studentAnswerRepository.save(answer);
    }

    // =========================================================
    // SUBMIT EXAMINATION
    // =========================================================

    @Transactional
    public SubmitAttemptResponse submitAttempt(Long attemptId) {

        User student = getCurrentUser();

        ExamAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Exam attempt not found"
                ));

        if (!attempt.getAssignment().getStudent().getId()
                .equals(student.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot submit another student's attempt"
            );
        }

        if (attempt.getStatus() == AttemptStatus.SUBMITTED
                || attempt.getStatus() == AttemptStatus.AUTO_SUBMITTED) {

            return new SubmitAttemptResponse(
                    attempt.getId(),
                    attempt.getStatus(),
                    attempt.getSubmittedAt(),
                    "This examination has already been submitted"
            );
        }

        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This attempt cannot be submitted"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        boolean automatic = !now.isBefore(attempt.getExpiresAt());

        if (automatic) {
            autoSubmit(attempt);
        } else {

            attempt.setStatus(AttemptStatus.SUBMITTED);
            attempt.setSubmittedAt(now);

            ExamAssignment assignment = attempt.getAssignment();
            assignment.setStatus(AssignmentStatus.COMPLETED);

            attemptRepository.save(attempt);
            assignmentRepository.save(assignment);

            resultService.evaluateSubmittedAttempt(attempt.getId());
        }

        return new SubmitAttemptResponse(
                attempt.getId(),
                attempt.getStatus(),
                attempt.getSubmittedAt(),
                automatic
                        ? "Your examination was automatically submitted because time expired"
                        : "Your examination was submitted successfully"
        );
    }

    // =========================================================
    // AUTOMATIC SUBMISSION HELPER
    // =========================================================

    private void autoSubmit(ExamAttempt attempt) {

        attempt.setStatus(AttemptStatus.AUTO_SUBMITTED);
        attempt.setSubmittedAt(attempt.getExpiresAt());

        ExamAssignment assignment = attempt.getAssignment();
        assignment.setStatus(AssignmentStatus.COMPLETED);

        attemptRepository.save(attempt);
        assignmentRepository.save(assignment);

        resultService.evaluateSubmittedAttempt(attempt.getId());
    }

    // =========================================================
    // ANSWER VALIDATION
    // =========================================================

    private void validateAnswer(
            AttemptQuestion attemptQuestion,
            String answerData
    ) {

        if (answerData == null || answerData.isBlank()) {
            return;
        }

        try {

            QuestionType type = attemptQuestion.getQuestionType();

            if (type == QuestionType.MCQ) {

                Long selectedId = objectMapper.readValue(
                        answerData,
                        Long.class
                );

                if (selectedId == null) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "A valid option ID is required"
                    );
                }

                validateOptionIds(
                        attemptQuestion,
                        List.of(selectedId),
                        false
                );

            } else if (type == QuestionType.MULTI_SELECT) {

                List<Long> selectedIds = objectMapper.readValue(
                        answerData,
                        new TypeReference<List<Long>>() {}
                );

                if (selectedIds.stream().anyMatch(id -> id == null)) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Invalid option ID"
                    );
                }

                if (!selectedIds.isEmpty()) {
                    validateOptionIds(
                            attemptQuestion,
                            selectedIds,
                            true
                    );
                }

            } else if (type == QuestionType.TRUE_FALSE) {

                Boolean selectedValue = objectMapper.readValue(
                        answerData,
                        Boolean.class
                );

                if (selectedValue == null) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "A true or false answer is required"
                    );
                }

            } else if (type == QuestionType.SHORT_ANSWER
                    || type == QuestionType.DESCRIPTIVE) {

                String text = objectMapper.readValue(
                        answerData,
                        String.class
                );

                if (text == null) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Answer cannot be null"
                    );
                }

                if (text.length() > 20000) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Answer cannot exceed 20000 characters"
                    );
                }
            }

        } catch (JsonProcessingException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid answer format"
            );
        }
    }

    // =========================================================
    // VALIDATE SELECTED OPTIONS
    // =========================================================

    private void validateOptionIds(
            AttemptQuestion attemptQuestion,
            List<Long> selectedIds,
            boolean multiple
    ) {

        if (selectedIds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid option ID"
            );
        }

        Set<Long> uniqueIds = new HashSet<>(selectedIds);

        if (multiple && uniqueIds.size() != selectedIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Duplicate option IDs are not allowed"
            );
        }

        try {

            List<Map<String, Object>> options = objectMapper.readValue(
                    attemptQuestion.getOptionsSnapshot(),
                    new TypeReference<List<Map<String, Object>>>() {}
            );

            Set<Long> availableIds = options.stream()
                    .map(option -> ((Number) option.get("id")).longValue())
                    .collect(Collectors.toSet());

            if (!availableIds.containsAll(uniqueIds)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "One or more selected options are invalid"
                );
            }

        } catch (JsonProcessingException exception) {

            throw new IllegalStateException(
                    "Could not validate examination options",
                    exception
            );
        }
    }

    // =========================================================
    // BUILD STUDENT-SAFE ATTEMPT RESPONSE
    // =========================================================

    private StartAttemptResponse buildAttemptResponse(
            ExamAttempt attempt,
            LocalDateTime now
    ) {

        List<AttemptQuestion> snapshots =
                attemptQuestionRepository
                        .findByAttempt_IdOrderByQuestionOrderAsc(
                                attempt.getId()
                        );

        List<StudentAnswer> answers =
                studentAnswerRepository
                        .findByAttemptQuestion_Attempt_Id(
                                attempt.getId()
                        );

        Map<Long, StudentAnswer> answerMap = answers.stream()
                .collect(Collectors.toMap(
                        answer -> answer.getAttemptQuestion().getId(),
                        answer -> answer
                ));

        List<AttemptQuestionResponse> questionResponses =
                new ArrayList<>();

        for (AttemptQuestion snapshot : snapshots) {

            List<AttemptOptionResponse> options =
                    readOptions(snapshot.getOptionsSnapshot());

            StudentAnswer answer = answerMap.get(snapshot.getId());

            String answerData =
                    answer == null ? null : answer.getAnswerData();

            boolean markedForReview =
                    answer != null && answer.isMarkedForReview();

            questionResponses.add(
                    new AttemptQuestionResponse(
                            snapshot.getId(),
                            snapshot.getQuestionOrder(),
                            snapshot.getQuestionTextSnapshot(),
                            snapshot.getQuestionType(),
                            options,
                            snapshot.getMarks(),
                            snapshot.getNegativeMarks(),
                            answerData,
                            markedForReview
                    )
            );
        }

        long remainingSeconds = 0;

        if (attempt.getStatus() == AttemptStatus.IN_PROGRESS) {

            remainingSeconds = Math.max(
                    0,
                    Duration.between(now, attempt.getExpiresAt()).getSeconds()
            );
        }

        boolean webcamRequired = attempt.getAssignment()
                .getExam()
                .isWebcamRequired();

        return new StartAttemptResponse(
                attempt.getId(),
                attempt.getAssignment().getId(),
                attempt.getAssignment().getExam().getTitle(),
                attempt.getAttemptNumber(),
                attempt.getStatus(),
                attempt.getStartedAt(),
                attempt.getExpiresAt(),
                remainingSeconds,
                webcamRequired,
                questionResponses
        );
    }

    // =========================================================
    // READ OPTION SNAPSHOTS
    // =========================================================

    private List<AttemptOptionResponse> readOptions(String optionsJson) {

        if (optionsJson == null || optionsJson.isBlank()) {
            return List.of();
        }

        try {

            return objectMapper.readValue(
                    optionsJson,
                    new TypeReference<List<AttemptOptionResponse>>() {}
            );

        } catch (JsonProcessingException exception) {

            throw new IllegalStateException(
                    "Could not read examination option snapshots",
                    exception
            );
        }
    }

    // =========================================================
    // WRITE JSON
    // =========================================================

    private String writeJson(Object value) {

        try {

            return objectMapper.writeValueAsString(value);

        } catch (JsonProcessingException exception) {

            throw new IllegalStateException(
                    "Could not create examination snapshots",
                    exception
            );
        }
    }

    // =========================================================
    // GET AUTHENTICATED USER
    // =========================================================

    private User getCurrentUser() {

        org.springframework.security.core.Authentication authentication =
                org.springframework.security.core.context.SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication is required"
            );
        }

        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user was not found"
                ));
    }
}
