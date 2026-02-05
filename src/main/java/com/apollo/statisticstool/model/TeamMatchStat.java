package com.apollo.statisticstool.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.LocalDate;

@Entity
@Table(name = "team_match_stats")
@Data
public class TeamMatchStat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String matchId;
    private Integer teams; // 1 or 2
    private String teamName;
    
    // Metadata
    private String gender;
    private String country;
    private String matchType;
    private LocalDate matchDate;

    // Aggregated stats
    private Integer totalFours;
    private Integer totalSixes;
    private Integer ballsFaced;
    private Integer ballsBowled;
    private Integer maidens;
    private String maxWicketBowler;
}
