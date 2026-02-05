package com.apollo.statisticstool.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.LocalDate;

@Entity
@Table(name = "batting_stats")
@Data
public class BattingStat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String matchId;
    private Integer teams;
    private Integer innings;
    private String batter;
    private String howOut;
    private String bowler;
    private Integer score;
    private Integer fours;
    private Integer sixes;
    private Integer ballsFaced;
    private Boolean isOut;
    
    // Enriched fields
    private Double strikeRate;

    // Metadata fields
    private String gender;
    private String country;
    private String matchType;
    private LocalDate matchDate;
}
