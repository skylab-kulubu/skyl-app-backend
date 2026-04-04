package com.skylab.skyl_app.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "urls")
public class Url {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(name = "alias", unique = true, nullable = false)
    private String alias;

    @Column(name = "original_url", nullable = false)
    private String url;

    @Column(name = "click_count")
    private int clickCount = 0;

    @Column(name = "created_by_user_id")
    private UUID createdByUserId;
}