
package com.examguard.proctoring;

import java.time.Instant;

import com.examguard.exam.Exam;
import com.examguard.user.User;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "proctor_assignments",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_exam_proctor",
        columnNames = {"exam_id", "proctor_id"}
    )
)
@Getter
@Setter
@NoArgsConstructor
public class ProctorAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proctor_id", nullable = false)
    private User proctor;

    @Column(name = "assigned_at", insertable = false, updatable = false)
    private Instant assignedAt;
}
