package com.gitlab.tirishin.temly.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Table(name = "time_entries")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TimeEntryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long email;

    @Column(name = "project_id")
    private Long projectId;

    @Column(name = "description")
    private String description;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time")
    private Instant endTime;

    @Column(name = "duration")
    private Long duration;

}
