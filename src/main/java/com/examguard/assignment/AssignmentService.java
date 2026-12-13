
package com.examguard.assignment;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.examguard.exam.Exam;
import com.examguard.exam.ExamRepository;
import com.examguard.exam.ExamStatus;
import com.examguard.user.RoleName;
import com.examguard.user.User;
import com.examguard.user.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AssignmentService {

    private final ExamAssignmentRepository assignmentRepository;
    private final UserRepository userRepository;
    private final ExamRepository examRepository;

    // GET MY ASSIGNMENTS - STUDENT

    @Transactional(readOnly = true)
    public List<StudentAssignmentResponse> getMyAssignments() {

        User currentUser = getCurrentUser();

        return assignmentRepository
                .findByStudent_IdOrderByIdDesc(currentUser.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // GET ACTIVE STUDENTS

    @Transactional(readOnly = true)
    public List<StudentOptionResponse> getStudents() {

        return userRepository
                .findDistinctByActiveTrueAndRoles_NameOrderByFirstNameAsc(
                        RoleName.STUDENT
                )
                .stream()
                .map(student -> new StudentOptionResponse(
                        student.getId(),
                        student.getFirstName(),
                        student.getLastName(),
                        student.getUsername(),
                        student.getEmail()
                ))
                .toList();
    }

    // ASSIGN EXAM TO MULTIPLE STUDENTS

    @Transactional
    public AssignmentBatchResponse assignStudents(
            Long examId,
            AssignStudentsRequest request) {

        User currentUser = getCurrentUser();

        Exam exam = examRepository.findByIdWithDetails(examId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Examination not found"
                ));

        checkExamAccess(exam, currentUser);

        if (exam.getStatus() != ExamStatus.PUBLISHED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only published examinations can be assigned"
            );
        }

        List<Long> requestedIds = request.studentIds();

        Set<Long> uniqueIds = new HashSet<>(requestedIds);

        if (uniqueIds.size() != requestedIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Duplicate student IDs were provided"
            );
        }

        List<User> students =
                userRepository.findDistinctByIdInAndActiveTrueAndRoles_Name(
                        uniqueIds,
                        RoleName.STUDENT
                );

        if (students.size() != uniqueIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "One or more students do not exist, are inactive, or do not have the STUDENT role"
            );
        }

        List<Long> assignedIds = new ArrayList<>();
        List<Long> alreadyAssignedIds = new ArrayList<>();

        List<ExamAssignment> newAssignments = new ArrayList<>();

        for (User student : students) {

            boolean alreadyAssigned =
                    assignmentRepository.existsByExam_IdAndStudent_Id(
                            examId,
                            student.getId()
                    );

            if (alreadyAssigned) {
                alreadyAssignedIds.add(student.getId());
                continue;
            }

            ExamAssignment assignment = new ExamAssignment();

            assignment.setExam(exam);
            assignment.setStudent(student);

            newAssignments.add(assignment);
            assignedIds.add(student.getId());
        }

        if (!newAssignments.isEmpty()) {
            assignmentRepository.saveAllAndFlush(newAssignments);
        }

        return new AssignmentBatchResponse(
                "Examination assignment process completed",
                assignedIds.size(),
                alreadyAssignedIds.size(),
                assignedIds,
                alreadyAssignedIds
        );
    }

    // GET STUDENTS ASSIGNED TO AN EXAM

    @Transactional(readOnly = true)
    public List<ExamAssignedStudentResponse> getAssignedStudents(
            Long examId) {

        User currentUser = getCurrentUser();

        Exam exam = examRepository.findByIdWithDetails(examId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Examination not found"
                ));

        checkExamAccess(exam, currentUser);

        return assignmentRepository
                .findByExam_IdOrderByIdDesc(examId)
                .stream()
                .map(assignment -> {

                    User student = assignment.getStudent();

                    return new ExamAssignedStudentResponse(
                            assignment.getId(),
                            student.getId(),
                            student.getFirstName(),
                            student.getLastName(),
                            student.getUsername(),
                            student.getEmail(),
                            assignment.getAssignedAt(),
                            assignment.getStatus()
                    );
                })
                .toList();
    }

    // MAP STUDENT ASSIGNMENT

	  
    private StudentAssignmentResponse mapToResponse(
           ExamAssignment assignment) {

    Exam exam = assignment.getExam();

    return new StudentAssignmentResponse(
            assignment.getId(),
            assignment.getAssignedAt(),
            assignment.getStatus(),
            exam.getId(),
            exam.getTitle(),
            exam.getDescription(),
            exam.getDurationMinutes(),
            exam.getTotalMarks(),
            exam.getPassMarks(),
            exam.getStartTime(),
            exam.getEndTime(),
            exam.getStatus().name(),
            exam.isWebcamRequired()
    );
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
                    "Authentication is required"
            );
        }

        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Authenticated user was not found"
                ));
    }

    // EXAM OWNERSHIP

    private void checkExamAccess(Exam exam, User currentUser) {

        boolean isAdmin = SecurityContextHolder.getContext()
                .getAuthentication()
                .getAuthorities()
                .stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN")
                );

        if (isAdmin) {
            return;
        }

        if (!exam.getCreatedBy().getId().equals(currentUser.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not have permission to manage this examination"
            );
        }
    }
}
