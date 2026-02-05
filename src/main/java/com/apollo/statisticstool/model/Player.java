package com.apollo.statisticstool.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.LocalDate;

@Entity
@Table(name = "players")
@Data
public class Player {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String matchId;
    private Integer teams;
    private Integer position;
    private String player;
    private LocalDate birthDate;
    private LocalDate deathDate;
    
    // Skill flags (based on CSV headers)
    private Boolean rhBat;
    private Boolean lhBat;
    private Boolean rhBowl;
    private Boolean lhBowl;
    private Boolean fast;
    private Boolean fastMedium;
    private Boolean mediumFast;
    private Boolean medium;
    private Boolean slowMedium;
    private Boolean lob;
    private Boolean seam;
    private Boolean offBreak;
    private Boolean legBreak;
    private Boolean googly;
}
