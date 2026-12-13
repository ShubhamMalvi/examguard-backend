
package com.examguard.proctoring;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.examguard.proctoring.dto.AssignProctorRequest;
import com.examguard.proctoring.dto.ProctorAssignmentResponse;
import com.examguard.proctoring.dto.ProctorSessionResponse;
import com.examguard.proctoring.dto.ProctoringEventRequest;
import com.examguard.proctoring.dto.ProctoringEventResponse;
import com.examguard.proctoring.dto.ReviewProctoringEventRequest;
import com.examguard.proctoring.dto.StartProctorSessionRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/proctoring")
public class ProctoringController {

    private final ProctoringService proctoringService;

    public ProctoringController(ProctoringService proctoringService) {
        this.proctoringService = proctoringService;
    }

    // ADMIN: Assign proctors to an examination
    @PostMapping("/exams/{examId}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ProctorAssignmentResponse> assignProctors(
            @PathVariable Long examId,
            @Valid @RequestBody AssignProctorRequest request) {

        return proctoringService.assignProctors(examId, request);
    }

    // PROCTOR: View assigned examinations
    @GetMapping("/assignments/my")
    @PreAuthorize("hasRole('PROCTOR')")
    public List<ProctorAssignmentResponse> getMyAssignedExams() {

        return proctoringService.getMyAssignedExams();
    }

    // STUDENT: Start proctoring session
    @PostMapping("/attempts/{attemptId}/sessions/start")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('STUDENT')")
    public ProctorSessionResponse startSession(
            @PathVariable Long attemptId,
            @Valid @RequestBody StartProctorSessionRequest request) {

        return proctoringService.startSession(attemptId, request);
    }

    // STUDENT: Report monitoring event
    @PostMapping("/sessions/{sessionId}/events")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('STUDENT')")
    public ProctoringEventResponse reportEvent(
            @PathVariable Long sessionId,
            @Valid @RequestBody ProctoringEventRequest request) {

        return proctoringService.reportEvent(sessionId, request);
    }

    // ADMIN / TEACHER / PROCTOR: View session events
    @GetMapping("/sessions/{sessionId}/events")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'PROCTOR')")
    public List<ProctoringEventResponse> getSessionEvents(
            @PathVariable Long sessionId) {

        return proctoringService.getSessionEvents(sessionId);
    }

    // ADMIN / TEACHER / PROCTOR: Review suspicious events
    @PatchMapping("/events/{eventId}/review")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'PROCTOR')")
    public ProctoringEventResponse reviewEvent(
            @PathVariable Long eventId,
            @Valid @RequestBody ReviewProctoringEventRequest request) {

        return proctoringService.reviewEvent(eventId, request);
    }

    // ADMIN / TEACHER / PROCTOR: View pending suspicious events
    @GetMapping("/events/unreviewed")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'PROCTOR')")
    public List<ProctoringEventResponse> getUnreviewedEvents() {

        return proctoringService.getUnreviewedEvents();
    }
}
