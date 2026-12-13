
package com.examguard.result;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.examguard.attempt.AttemptQuestion;
import com.examguard.attempt.AttemptQuestionRepository;
import com.examguard.attempt.AttemptStatus;
import com.examguard.attempt.ExamAttempt;
import com.examguard.attempt.ExamAttemptRepository;
import com.examguard.attempt.StudentAnswer;
import com.examguard.attempt.StudentAnswerRepository;
import com.examguard.question.QuestionType;
import com.examguard.result.dto.ExamResultResponse;
import com.examguard.result.dto.ManualAnswerResponse;
import com.examguard.result.dto.ManualEvaluationRequest;
import com.examguard.user.User;
import com.examguard.user.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class ResultService {

    private final ExamResultRepository resultRepository;
    private final ExamAttemptRepository attemptRepository;
    private final AttemptQuestionRepository attemptQuestionRepository;
    private final StudentAnswerRepository studentAnswerRepository;
    private final AnswerReviewRepository answerReviewRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public ResultService(
            ExamResultRepository resultRepository,
            ExamAttemptRepository attemptRepository,
            AttemptQuestionRepository attemptQuestionRepository,
            StudentAnswerRepository studentAnswerRepository,
            AnswerReviewRepository answerReviewRepository,
            UserRepository userRepository,
            ObjectMapper objectMapper
    ) {
        this.resultRepository = resultRepository;
        this.attemptRepository = attemptRepository;
        this.attemptQuestionRepository = attemptQuestionRepository;
        this.studentAnswerRepository = studentAnswerRepository;
        this.answerReviewRepository = answerReviewRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    // =========================================================
    // EVALUATE EXAMINATION - TEACHER / ADMIN
    // =========================================================

    @Transactional
    public ExamResultResponse evaluateAttempt(Long attemptId) {

        User currentUser = getCurrentUser();

        ExamAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Exam attempt not found"
                ));

        checkTeacherOrAdminAccess(currentUser, attempt);

        return evaluateAttemptInternal(attemptId);
    }

    // =========================================================
    // INTERNAL EVALUATION - TRUSTED BACKEND SERVICE
    // =========================================================

    @Transactional
    public ExamResultResponse evaluateSubmittedAttempt(Long attemptId) {

        return evaluateAttemptInternal(attemptId);
    }

    // =========================================================
    // GET MANUAL ANSWERS - TEACHER / ADMIN
    // =========================================================

    @Transactional(readOnly = true)
    public List<ManualAnswerResponse> getManualAnswers(Long attemptId) {

        User currentUser = getCurrentUser();

        ExamAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Exam attempt not found"
                ));

        checkTeacherOrAdminAccess(currentUser, attempt);

        if (attempt.getStatus() != AttemptStatus.SUBMITTED
                && attempt.getStatus() != AttemptStatus.AUTO_SUBMITTED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Manual answers are available only after submission"
            );
        }

        List<AttemptQuestion> questions =
                attemptQuestionRepository
                        .findByAttempt_IdOrderByQuestionOrderAsc(attemptId);

        List<ManualAnswerResponse> responses = new ArrayList<>();

        for (AttemptQuestion question : questions) {

            QuestionType type = question.getQuestionType();

            if (type != QuestionType.SHORT_ANSWER
                    && type != QuestionType.DESCRIPTIVE) {
                continue;
            }

            Optional<StudentAnswer> answerOptional =
                    studentAnswerRepository.findByAttemptQuestion_Id(
                            question.getId()
                    );

            if (answerOptional.isEmpty()) {
                continue;
            }

            StudentAnswer answer = answerOptional.get();

            Optional<AnswerReview> reviewOptional =
                    answerReviewRepository.findByStudentAnswer_Id(
                            answer.getId()
                    );

            AnswerReview review = reviewOptional.orElse(null);

            String reviewerName = null;

            if (review != null && review.getReviewer() != null) {

                User reviewer = review.getReviewer();

                reviewerName = (
                        (reviewer.getFirstName() == null ? "" : reviewer.getFirstName())
                        + " "
                        + (reviewer.getLastName() == null ? "" : reviewer.getLastName())
                ).trim();
            }

            responses.add(
                    new ManualAnswerResponse(
                            answer.getId(),
                            question.getId(),
                            question.getQuestionOrder(),
                            question.getQuestionTextSnapshot(),
                            type.name(),
                            question.getMarks(),
                            answer.getAnswerData(),
                            answer.isMarkedForReview(),
                            review == null ? null : review.getMarksAwarded(),
                            review == null ? null : review.getFeedback(),
                            reviewerName,
                            review != null
                    )
            );
        }

        return responses;
    }

    // =========================================================
    // MANUAL EVALUATION - TEACHER / ADMIN
    // =========================================================

    @Transactional
    public ExamResultResponse reviewManualAnswer(
            Long attemptId,
            ManualEvaluationRequest request
    ) {

        User reviewer = getCurrentUser();

        ExamAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Exam attempt not found"
                ));

        checkTeacherOrAdminAccess(reviewer, attempt);

        if (attempt.getStatus() != AttemptStatus.SUBMITTED
                && attempt.getStatus() != AttemptStatus.AUTO_SUBMITTED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only submitted examinations can be manually evaluated"
            );
        }

        StudentAnswer studentAnswer =
                studentAnswerRepository.findById(request.getStudentAnswerId())
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Student answer not found"
                        ));

        AttemptQuestion question = studentAnswer.getAttemptQuestion();

        if (!question.getAttempt().getId().equals(attemptId)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The answer does not belong to this examination attempt"
            );
        }

        QuestionType type = question.getQuestionType();

        if (type != QuestionType.SHORT_ANSWER
                && type != QuestionType.DESCRIPTIVE) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only short-answer and descriptive questions require manual evaluation"
            );
        }

        if (studentAnswer.getAnswerData() == null
                || studentAnswer.getAnswerData().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "An unanswered question cannot be manually evaluated"
            );
        }

        BigDecimal marksAwarded = request.getMarksAwarded();

        if (marksAwarded == null
                || marksAwarded.compareTo(BigDecimal.ZERO) < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Marks awarded cannot be negative"
            );
        }

        if (marksAwarded.compareTo(question.getMarks()) > 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Marks awarded cannot exceed the question's maximum marks: "
                            + question.getMarks()
            );
        }

        Optional<ExamResult> existingResult =
                resultRepository.findByAttempt_Id(attemptId);

        if (existingResult.isPresent()
                && existingResult.get().getResultStatus()
                        == ResultStatus.PUBLISHED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Published results cannot be changed"
            );
        }

        AnswerReview review = answerReviewRepository
                .findByStudentAnswer_Id(studentAnswer.getId())
                .orElseGet(AnswerReview::new);

        review.setStudentAnswer(studentAnswer);
        review.setReviewer(reviewer);
        review.setMarksAwarded(marksAwarded);
        review.setFeedback(request.getFeedback());

        answerReviewRepository.saveAndFlush(review);

        return evaluateAttemptInternal(attemptId);
    }

    // =========================================================
    // SHARED RESULT EVALUATION LOGIC
    // =========================================================

    private ExamResultResponse evaluateAttemptInternal(Long attemptId) {

        ExamAttempt attempt = attemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Exam attempt not found"
                ));

        if (attempt.getStatus() != AttemptStatus.SUBMITTED
                && attempt.getStatus() != AttemptStatus.AUTO_SUBMITTED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only submitted examinations can be evaluated"
            );
        }

        List<AttemptQuestion> questions =
                attemptQuestionRepository
                        .findByAttempt_IdOrderByQuestionOrderAsc(attemptId);

        List<StudentAnswer> answers =
                studentAnswerRepository
                        .findByAttemptQuestion_Attempt_Id(attemptId);

        var answerMap = answers.stream().collect(
                Collectors.toMap(
                        answer -> answer.getAttemptQuestion().getId(),
                        answer -> answer
                )
        );

        BigDecimal marksObtained = BigDecimal.ZERO;
        boolean manualReviewRequired = false;

        for (AttemptQuestion question : questions) {

            StudentAnswer answer = answerMap.get(question.getId());

            if (answer == null
                    || answer.getAnswerData() == null
                    || answer.getAnswerData().isBlank()) {
                continue;
            }

            QuestionType type = question.getQuestionType();

            if (type == QuestionType.MCQ) {

                boolean correct = evaluateMcq(question, answer);

                marksObtained = marksObtained.add(
                        calculateQuestionMarks(question, correct)
                );

            } else if (type == QuestionType.MULTI_SELECT) {

                boolean correct = evaluateMultiSelect(question, answer);

                marksObtained = marksObtained.add(
                        calculateQuestionMarks(question, correct)
                );

            } else if (type == QuestionType.TRUE_FALSE) {

                boolean correct = evaluateTrueFalse(question, answer);

                marksObtained = marksObtained.add(
                        calculateQuestionMarks(question, correct)
                );

            } else if (type == QuestionType.SHORT_ANSWER
                    || type == QuestionType.DESCRIPTIVE) {

                Optional<AnswerReview> review =
                        answerReviewRepository.findByStudentAnswer_Id(
                                answer.getId()
                        );

                if (review.isPresent()) {

                    BigDecimal awarded = review.get().getMarksAwarded();

                    if (awarded == null
                            || awarded.compareTo(BigDecimal.ZERO) < 0
                            || awarded.compareTo(question.getMarks()) > 0) {

                        throw new IllegalStateException(
                                "Invalid manual marks for student answer "
                                        + answer.getId()
                        );
                    }

                    marksObtained = marksObtained.add(awarded);

                } else {

                    manualReviewRequired = true;
                }
            }
        }

        marksObtained = marksObtained.max(BigDecimal.ZERO);

        BigDecimal totalMarks =
                attempt.getAssignment().getExam().getTotalMarks();

        if (totalMarks == null
                || totalMarks.compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The examination has an invalid total marks value"
            );
        }

        BigDecimal percentage = marksObtained
                .multiply(BigDecimal.valueOf(100))
                .divide(totalMarks, 2, RoundingMode.HALF_UP);

        Optional<ExamResult> existing =
                resultRepository.findByAttempt_Id(attemptId);

        ExamResult result = existing.orElseGet(ExamResult::new);

        if (result.getResultStatus() == ResultStatus.PUBLISHED) {
            return toResponse(result);
        }

        result.setAttempt(attempt);
        result.setTotalMarks(totalMarks);
        result.setMarksObtained(marksObtained);
        result.setPercentage(percentage);
        result.setGrade(null);

        if (manualReviewRequired) {

            result.setResultStatus(ResultStatus.PENDING);
            result.setEvaluatedAt(null);

        } else {

            result.setResultStatus(ResultStatus.EVALUATED);
            result.setEvaluatedAt(LocalDateTime.now());
        }

        return toResponse(resultRepository.save(result));
    }

    // =========================================================
    // EVALUATE MCQ
    // =========================================================

    private boolean evaluateMcq(
            AttemptQuestion question,
            StudentAnswer answer
    ) {

        try {

            JsonNode selected = objectMapper.readTree(
                    answer.getAnswerData()
            );

            JsonNode correct = objectMapper.readTree(
                    question.getCorrectAnswerSnapshot()
            );

            if (selected == null
                    || !selected.isIntegralNumber()
                    || correct == null) {
                return false;
            }

            Long selectedId = selected.longValue();

            if (correct.isArray()) {

                return correct.size() == 1
                        && correct.get(0).isIntegralNumber()
                        && correct.get(0).longValue() == selectedId;
            }

            return correct.isIntegralNumber()
                    && correct.longValue() == selectedId;

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Could not evaluate MCQ answer for attempt question "
                            + question.getId(),
                    exception
            );
        }
    }

    // =========================================================
    // EVALUATE MULTI-SELECT
    // =========================================================

    private boolean evaluateMultiSelect(
            AttemptQuestion question,
            StudentAnswer answer
    ) {

        try {

            JsonNode selected = objectMapper.readTree(
                    answer.getAnswerData()
            );

            JsonNode correct = objectMapper.readTree(
                    question.getCorrectAnswerSnapshot()
            );

            if (selected == null
                    || !selected.isArray()
                    || correct == null
                    || !correct.isArray()) {
                return false;
            }

            Set<Long> selectedIds = new HashSet<>();
            Set<Long> correctIds = new HashSet<>();

            for (JsonNode node : selected) {

                if (!node.isIntegralNumber()) {
                    return false;
                }

                selectedIds.add(node.longValue());
            }

            for (JsonNode node : correct) {

                if (!node.isIntegralNumber()) {
                    return false;
                }

                correctIds.add(node.longValue());
            }

            if (selectedIds.size() != selected.size()) {
                return false;
            }

            return !correctIds.isEmpty()
                    && selectedIds.equals(correctIds);

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Could not evaluate multi-select answer for attempt question "
                            + question.getId(),
                    exception
            );
        }
    }

    // =========================================================
    // EVALUATE TRUE / FALSE
    // =========================================================

    private boolean evaluateTrueFalse(
            AttemptQuestion question,
            StudentAnswer answer
    ) {

        try {

            JsonNode selected = objectMapper.readTree(
                    answer.getAnswerData()
            );

            JsonNode correct = objectMapper.readTree(
                    question.getCorrectAnswerSnapshot()
            );

            return selected != null
                    && correct != null
                    && selected.isBoolean()
                    && correct.isBoolean()
                    && selected.equals(correct);

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Could not evaluate true/false answer for attempt question "
                            + question.getId(),
                    exception
            );
        }
    }

    // =========================================================
    // CALCULATE QUESTION MARKS
    // =========================================================

    private BigDecimal calculateQuestionMarks(
            AttemptQuestion question,
            boolean correct
    ) {

        if (correct) {
            return question.getMarks();
        }

        BigDecimal negativeMarks = question.getNegativeMarks();

        return negativeMarks == null
                ? BigDecimal.ZERO
                : negativeMarks.negate();
    }

    // =========================================================
    // GET RESULTS FOR TEACHER / ADMIN
    // =========================================================

    @Transactional(readOnly = true)
    public List<ExamResultResponse> getManageableResults() {

        User currentUser = getCurrentUser();

        List<ExamResult> results;

        if (hasRole(currentUser, "ADMIN")) {

            results = resultRepository.findAllByOrderByIdDesc();

        } else if (hasRole(currentUser, "TEACHER")) {

            results = resultRepository
                    .findByAttempt_Assignment_Exam_CreatedBy_IdOrderByIdDesc(
                            currentUser.getId()
                    );

        } else {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to manage examination results"
            );
        }

        return results.stream()
                .map(this::toResponse)
                .toList();
    }

    // =========================================================
    // GET MY RESULTS
    // =========================================================

    @Transactional(readOnly = true)
    public List<ExamResultResponse> getMyResults() {

        User student = getCurrentUser();

        return resultRepository
                .findByAttempt_Assignment_Student_IdOrderByIdDesc(
                        student.getId()
                )
                .stream()
                .filter(result ->
                        result.getResultStatus() == ResultStatus.PUBLISHED
                )
                .map(this::toResponse)
                .toList();
    }

    // =========================================================
    // GET RESULT BY ID
    // =========================================================

    @Transactional(readOnly = true)
    public ExamResultResponse getResult(Long resultId) {

        User currentUser = getCurrentUser();

        ExamResult result = resultRepository.findById(resultId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Examination result not found"
                ));

        User student = result.getAttempt()
                .getAssignment()
                .getStudent();

        if (isStudent(currentUser)) {

            if (!student.getId().equals(currentUser.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You cannot access another student's result"
                );
            }

            if (result.getResultStatus() != ResultStatus.PUBLISHED) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "This result has not been published"
                );
            }

        } else {

            checkTeacherOrAdminAccess(currentUser, result.getAttempt());
        }

        return toResponse(result);
    }

    // =========================================================
    // PUBLISH RESULT
    // =========================================================

    @Transactional
    public ExamResultResponse publishResult(Long resultId) {

        User currentUser = getCurrentUser();

        ExamResult result = resultRepository.findById(resultId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Examination result not found"
                ));

        checkTeacherOrAdminAccess(currentUser, result.getAttempt());

        if (result.getResultStatus() == ResultStatus.PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This result still requires manual evaluation"
            );
        }

        if (result.getResultStatus() == ResultStatus.PUBLISHED) {
            return toResponse(result);
        }

        result.setResultStatus(ResultStatus.PUBLISHED);
        result.setPublishedAt(LocalDateTime.now());

        return toResponse(resultRepository.save(result));
    }

	
    // =========================================================
    // DELETE RESULT - ADMIN ONLY
    // =========================================================

    @Transactional
    public void deleteResult(Long resultId) {

        User currentUser = getCurrentUser();

        if (!hasRole(currentUser, "ADMIN")) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only administrators can delete examination results"
            );
        }

        ExamResult result = resultRepository.findById(resultId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Examination result not found"
                ));

        resultRepository.delete(result);
    }




    // =========================================================
    // ACCESS CONTROL
    // =========================================================

    private void checkTeacherOrAdminAccess(
            User currentUser,
            ExamAttempt attempt
    ) {

        if (hasRole(currentUser, "ADMIN")) {
            return;
        }

        if (hasRole(currentUser, "TEACHER")
                && attempt.getAssignment().getExam()
                        .getCreatedBy().getId()
                        .equals(currentUser.getId())) {
            return;
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You are not allowed to manage this examination result"
        );
    }

    private boolean isStudent(User user) {
        return hasRole(user, "STUDENT");
    }

    private boolean hasRole(User user, String roleName) {

        return user.getRoles().stream()
                .anyMatch(role ->
                        role.getName().name().equals(roleName)
                );
    }

    // =========================================================
    // AUTHENTICATED USER
    // =========================================================

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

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

    // =========================================================
    // MAP ENTITY TO RESPONSE
    // =========================================================

    private ExamResultResponse toResponse(ExamResult result) {

        var attempt = result.getAttempt();
        var assignment = attempt.getAssignment();
        var exam = assignment.getExam();
        var student = assignment.getStudent();

        String studentName = (
                (student.getFirstName() == null ? "" : student.getFirstName())
                + " "
                + (student.getLastName() == null ? "" : student.getLastName())
        ).trim();

        return new ExamResultResponse(
                result.getId(),
                attempt.getId(),
                assignment.getId(),
                exam.getTitle(),
                studentName,
                student.getUsername(),
                result.getTotalMarks(),
                result.getMarksObtained(),
                result.getPercentage(),
                result.getGrade(),
                result.getResultStatus(),
                result.getEvaluatedAt(),
                result.getPublishedAt()
        );
    }
}
