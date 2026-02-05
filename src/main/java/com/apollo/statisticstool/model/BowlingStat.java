package com.apollo.statisticstool.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.LocalDate;

@Entity
@Table(name = "bowling_stats")
@Data
public class BowlingStat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String matchId;
    private Integer teams;
    private Integer innings;
    private String player;
    private String bowler;
    private Double overs;
    private Integer maidens;
    private Integer runs;
    private Integer wickets;
    private Integer extraBalls;
    private Integer noBalls;
    private Integer wides;
    private Boolean hatTrick;
    
    // Enriched fields
    private Double economy;

    // Metadata fields
    private String gender;
    private String country;
    private String matchType;
    private LocalDate matchDate;
}
