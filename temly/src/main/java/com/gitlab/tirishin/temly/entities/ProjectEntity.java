package com.gitlab.tirishin.temly.entities;

import jakarta.persistence.*;
import lombok.*;

@Table(name = "projects")
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProjectEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long email;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

}
