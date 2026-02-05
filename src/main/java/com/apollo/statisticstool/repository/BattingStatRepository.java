package com.apollo.statisticstool.repository;

import com.apollo.statisticstool.model.BattingStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BattingStatRepository extends JpaRepository<BattingStat, Long> {
    List<BattingStat> findByMatchId(String matchId);
    boolean existsByMatchId(String matchId);

    @Query("SELECT b.batter, SUM(b.score) as totalRuns, AVG(b.strikeRate) as avgSR " +
           "FROM BattingStat b GROUP BY b.batter ORDER BY totalRuns DESC")
    List<Object[]> getTopScorers();

    @Query("SELECT SUM(b.fours) FROM BattingStat b WHERE b.matchId = ?1 AND b.teams = ?2")
    Integer sumFoursByMatchIdAndTeams(String matchId, Integer teams);

    @Query("SELECT SUM(b.sixes) FROM BattingStat b WHERE b.matchId = ?1 AND b.teams = ?2")
    Integer sumSixesByMatchIdAndTeams(String matchId, Integer teams);
}
