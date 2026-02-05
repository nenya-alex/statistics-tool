package com.apollo.statisticstool.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.LocalDate;

@Entity
@Table(name = "matches")
@Data
public class Match {
    @Id
    private String matchId;
    private String team1;
    private String team2;
    private String venue;
    private String competition;
    private LocalDate startDate;
    private String winner;
    private String resultType;
    private String winningMargin;

    // New metadata fields
    private String gender;
    private String country;
    private String matchType;
}
