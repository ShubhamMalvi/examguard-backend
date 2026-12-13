
package com.examguard.question;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.examguard.question.dto.QuestionOptionRequest;
import com.examguard.question.dto.QuestionOptionResponse;
import com.examguard.question.dto.QuestionRequest;
import com.examguard.question.dto.QuestionResponse;
import com.examguard.subject.Subject;
import com.examguard.subject.SubjectRepository;
import com.examguard.user.User;
import com.examguard.user.UserRepository;

@Service
@Transactional
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;

    public QuestionService(
        QuestionRepository questionRepository,
        SubjectRepository subjectRepository,
        UserRepository userRepository
    ) {
        this.questionRepository = questionRepository;
        this.subjectRepository = subjectRepository;
        this.userRepository = userRepository;
    }

    public QuestionResponse createQuestion(QuestionRequest request) {

        validateQuestion(request);

        Subject subject = getSubject(request.getSubjectId());

        User creator = getAuthenticatedUser();

        Question question = new Question();

        question.setSubject(subject);
        question.setCreatedBy(creator);
        question.setQuestionText(request.getQuestionText().trim());
        question.setQuestionType(request.getQuestionType());
        question.setDifficulty(request.getDifficulty());
        question.setPositiveMarks(request.getPositiveMarks());
        question.setNegativeMarks(request.getNegativeMarks());
        question.setExplanation(normalizeText(request.getExplanation()));
        question.setCorrectAnswer(normalizeCorrectAnswer(request));

        addOptions(question, request);

        Question savedQuestion = questionRepository.saveAndFlush(question);

        return mapToResponse(savedQuestion);
    }

    @Transactional(readOnly = true)
    public List<QuestionResponse> getAllQuestions() {

        return questionRepository.findAllWithDetails()
            .stream()
            .map(this::mapToResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<QuestionResponse> getQuestionsBySubject(Long subjectId) {

        getSubject(subjectId);

        return questionRepository
            .findBySubject_IdOrderByIdDesc(subjectId)
            .stream()
            .map(this::mapToResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public QuestionResponse getQuestionById(Long id) {

        return mapToResponse(findQuestion(id));
    }

    public QuestionResponse updateQuestion(
        Long id,
        QuestionRequest request
    ) {

        validateQuestion(request);

        Question question = findQuestion(id);

        Subject subject = getSubject(request.getSubjectId());

        question.setSubject(subject);
        question.setQuestionText(request.getQuestionText().trim());
        question.setQuestionType(request.getQuestionType());
        question.setDifficulty(request.getDifficulty());
        question.setPositiveMarks(request.getPositiveMarks());
        question.setNegativeMarks(request.getNegativeMarks());
        question.setExplanation(normalizeText(request.getExplanation()));
        question.setCorrectAnswer(normalizeCorrectAnswer(request));

        // Remove existing options before inserting replacements.
        question.clearOptions();
        questionRepository.saveAndFlush(question);

        addOptions(question, request);

        Question updatedQuestion = questionRepository.saveAndFlush(question);

        return mapToResponse(updatedQuestion);
    }

    public QuestionResponse updateQuestionStatus(Long id, boolean active) {

        Question question = findQuestion(id);

        question.setActive(active);

        Question updatedQuestion = questionRepository.saveAndFlush(question);

        return mapToResponse(updatedQuestion);
    }

    private void validateQuestion(QuestionRequest request) {

        if (request.getQuestionType() == null) {
            throw badRequest("Question type is required.");
        }

        if (request.getDifficulty() == null) {
            throw badRequest("Question difficulty is required.");
        }

        if (request.getQuestionText() == null
                || request.getQuestionText().isBlank()) {
            throw badRequest("Question text is required.");
        }

        BigDecimal positiveMarks = request.getPositiveMarks();
        BigDecimal negativeMarks = request.getNegativeMarks();

        if (positiveMarks == null || positiveMarks.compareTo(BigDecimal.ZERO) <= 0) {
            throw badRequest("Positive marks must be greater than zero.");
        }

        if (negativeMarks == null || negativeMarks.compareTo(BigDecimal.ZERO) < 0) {
            throw badRequest("Negative marks cannot be negative.");
        }

        if (positiveMarks.scale() > 2 || positiveMarks.precision() > 8) {
            throw badRequest("Positive marks must fit the maximum of 8 digits and 2 decimal places.");
        }

        if (negativeMarks.scale() > 2 || negativeMarks.precision() > 8) {
            throw badRequest("Negative marks must fit the maximum of 8 digits and 2 decimal places.");
        }

        if (request.getQuestionText().trim().length() > 10000) {
            throw badRequest("Question text cannot exceed 10000 characters.");
        }

        if (request.getExplanation() != null
                && request.getExplanation().length() > 10000) {
            throw badRequest("Explanation cannot exceed 10000 characters.");
        }

        List<QuestionOptionRequest> options = getOptions(request);

        if (options.size() > 10) {
            throw badRequest("A question cannot have more than 10 options.");
        }

        for (QuestionOptionRequest option : options) {

            if (option == null
                    || option.getOptionText() == null
                    || option.getOptionText().isBlank()) {
                throw badRequest("Every option must have valid text.");
            }

            if (option.getOptionText().trim().length() > 2000) {
                throw badRequest("Option text cannot exceed 2000 characters.");
            }
        }

        long correctCount = options.stream()
            .filter(QuestionOptionRequest::isCorrect)
            .count();

        switch (request.getQuestionType()) {

            case MCQ -> {

                if (options.size() < 2) {
                    throw badRequest("MCQ questions require at least two options.");
                }

                if (correctCount != 1) {
                    throw badRequest("MCQ questions must have exactly one correct option.");
                }
            }

            case MULTI_SELECT -> {

                if (options.size() < 2) {
                    throw badRequest("Multiple-select questions require at least two options.");
                }

                if (correctCount < 2) {
                    throw badRequest("Multiple-select questions require at least two correct options.");
                }
            }

            case TRUE_FALSE -> {

                if (!options.isEmpty()) {
                    throw badRequest("True/False questions must not contain options.");
                }

                validateTrueFalseAnswer(request.getCorrectAnswer());
            }

            case SHORT_ANSWER -> {

                if (!options.isEmpty()) {
                    throw badRequest("Short-answer questions must not contain options.");
                }

                if (request.getCorrectAnswer() == null
                        || request.getCorrectAnswer().isBlank()) {
                    throw badRequest("A correct answer is required for short-answer questions.");
                }

                if (request.getCorrectAnswer().trim().length() > 10000) {
                    throw badRequest("Correct answer cannot exceed 10000 characters.");
                }
            }

            case DESCRIPTIVE -> {

                if (!options.isEmpty()) {
                    throw badRequest("Descriptive questions must not contain options.");
                }

                if (request.getCorrectAnswer() != null
                        && request.getCorrectAnswer().length() > 10000) {
                    throw badRequest("Model answer cannot exceed 10000 characters.");
                }
            }
        }
    }

    private void validateTrueFalseAnswer(String answer) {

        if (answer == null
                || !(answer.trim().equalsIgnoreCase("true")
                || answer.trim().equalsIgnoreCase("false"))) {

            throw badRequest(
                "True/False answer must be either true or false."
            );
        }
    }

    private String normalizeCorrectAnswer(QuestionRequest request) {

        if (request.getQuestionType() == QuestionType.MCQ
                || request.getQuestionType() == QuestionType.MULTI_SELECT) {
            return null;
        }

        return normalizeText(request.getCorrectAnswer());
    }

    private void addOptions(
        Question question,
        QuestionRequest request
    ) {

        List<QuestionOptionRequest> options = getOptions(request);

        for (int i = 0; i < options.size(); i++) {

            QuestionOptionRequest optionRequest = options.get(i);

            QuestionOption option = new QuestionOption();

            option.setOptionText(optionRequest.getOptionText().trim());
            option.setOptionOrder(i + 1);
            option.setCorrect(optionRequest.isCorrect());

            question.addOption(option);
        }
    }

    private List<QuestionOptionRequest> getOptions(QuestionRequest request) {

        if (request.getOptions() == null) {
            return List.of();
        }

        return request.getOptions();
    }

    private Question findQuestion(Long id) {

        return questionRepository.findByIdWithDetails(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Question not found."
            ));
    }

    private Subject getSubject(Long subjectId) {

        Subject subject = subjectRepository.findById(subjectId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Subject not found."
            ));

        if (!subject.isActive()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Cannot create or update questions for an inactive subject."
            );
        }

        return subject;
    }

    private User getAuthenticatedUser() {

        Authentication authentication =
            SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().equals("anonymousUser")) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Authentication is required to create a question."
            );
        }

        return userRepository.findByUsername(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Authenticated user was not found."
            ));
    }

    private String normalizeText(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private QuestionResponse mapToResponse(Question question) {

        List<QuestionOptionResponse> options = question.getOptions()
            .stream()
            .map(option -> new QuestionOptionResponse(
                option.getId(),
                option.getOptionText(),
                option.getOptionOrder(),
                option.isCorrect()
            ))
            .toList();

        return new QuestionResponse(
            question.getId(),
            question.getSubject().getId(),
            question.getSubject().getName(),
            question.getCreatedBy().getId(),
            question.getQuestionText(),
            question.getQuestionType(),
            question.getDifficulty(),
            question.getPositiveMarks(),
            question.getNegativeMarks(),
            question.getExplanation(),
            question.getCorrectAnswer(),
            question.isActive(),
            options,
            question.getCreatedAt(),
            question.getUpdatedAt()
        );
    }

    private ResponseStatusException badRequest(String message) {

        return new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            message
        );
    }
}
