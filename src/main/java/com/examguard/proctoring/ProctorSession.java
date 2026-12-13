
package com.examguard.proctoring;

import java.time.LocalDateTime;

import com.examguard.attempt.ExamAttempt;
import com.examguard.user.User;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "proctor_sessions")
@Getter
@Setter
@NoArgsConstructor
public class ProctorSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attempt_id", nullable = false)
    private ExamAttempt attempt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proctor_id")
    private User proctor;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    @Column(name = "webcam_consent", nullable = false)
    private boolean webcamConsent = false;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";
}
