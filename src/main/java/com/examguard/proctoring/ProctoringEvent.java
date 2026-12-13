
package com.examguard.proctoring;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "proctoring_events")
@Getter
@Setter
@NoArgsConstructor
public class ProctoringEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proctor_session_id", nullable = false)
    private ProctorSession proctorSession;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Column(name = "event_description", columnDefinition = "TEXT")
    private String eventDescription;

    @Column(nullable = false, length = 20)
    private String severity = "LOW";

    @Column(name = "evidence_url", length = 500)
    private String evidenceUrl;

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;

    @Column(nullable = false)
    private boolean reviewed = false;

    @Column(name = "review_notes", columnDefinition = "TEXT")
    private String reviewNotes;
}
