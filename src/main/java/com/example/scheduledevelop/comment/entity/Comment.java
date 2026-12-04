package com.example.scheduledevelop.comment.entity;

import com.example.scheduledevelop.common.entity.BaseEntity;
import com.example.scheduledevelop.schedule.entity.Schedule;
import com.example.scheduledevelop.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * JPA entity representing a comment mapped to the 'comments' table.
 * Maintains unidirectional many-to-one associations with the authoring User and the target Schedule.
 */
@Getter
@Entity
@Table(name = "comments")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Comment extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schedule_id", nullable = false)
    private Schedule schedule;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String contents;

    public Comment(User user, Schedule schedule, String contents) {
        this.user = user;
        this.schedule = schedule;
        this.contents = contents;
    }

    /**
     * Applies a partial update; a null value leaves the existing contents untouched.
     */
    public void update(String contents) {
        if (contents != null) {
            this.contents = contents;
        }
    }
}
