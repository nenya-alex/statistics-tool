package com.apollo.statisticstool.repository;

import com.apollo.statisticstool.model.TeamMatchStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TeamMatchStatRepository extends JpaRepository<TeamMatchStat, Long> {
    Optional<TeamMatchStat> findByMatchIdAndTeams(String matchId, Integer teams);
}
