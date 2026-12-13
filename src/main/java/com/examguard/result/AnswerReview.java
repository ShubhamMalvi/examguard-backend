
package com.examguard.result;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.examguard.attempt.StudentAnswer;
import com.examguard.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "answer_reviews",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_answer_review_student_answer",
            columnNames = {"student_answer_id"}
        )
    }
)
public class AnswerReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_answer_id", nullable = false)
    private StudentAnswer studentAnswer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reviewer_id", nullable = false)
    private User reviewer;

    @Column(
        name = "marks_awarded",
        nullable = false,
        precision = 8,
        scale = 2
    )
    private BigDecimal marksAwarded = BigDecimal.ZERO;

    @Column(name = "feedback", columnDefinition = "TEXT")
    private String feedback;

    @Column(
        name = "reviewed_at",
        nullable = false,
        insertable = false,
        updatable = false
    )
    private LocalDateTime reviewedAt;

    public Long getId() {
        return id;
    }

    public StudentAnswer getStudentAnswer() {
        return studentAnswer;
    }

    public void setStudentAnswer(StudentAnswer studentAnswer) {
        this.studentAnswer = studentAnswer;
    }

    public User getReviewer() {
        return reviewer;
    }

    public void setReviewer(User reviewer) {
        this.reviewer = reviewer;
    }

    public BigDecimal getMarksAwarded() {
        return marksAwarded;
    }

    public void setMarksAwarded(BigDecimal marksAwarded) {
        this.marksAwarded = marksAwarded;
    }

    public String getFeedback() {
        return feedback;
    }

    public void setFeedback(String feedback) {
        this.feedback = feedback;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }
}
