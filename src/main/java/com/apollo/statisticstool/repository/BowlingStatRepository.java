package com.apollo.statisticstool.repository;

import com.apollo.statisticstool.model.BowlingStat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BowlingStatRepository extends JpaRepository<BowlingStat, Long> {
    boolean existsByMatchId(String matchId);

    List<BowlingStat> findByMatchIdAndTeams(String matchId, Integer teams);

    @Query("SELECT SUM(CAST(b.overs AS integer) * 6 + b.extraBalls) FROM BowlingStat b WHERE b.matchId = ?1 AND b.teams = ?2")
    Integer sumBallsByMatchIdAndTeams(String matchId, Integer teams);

    @Query("SELECT SUM(b.maidens) FROM BowlingStat b WHERE b.matchId = ?1 AND b.teams = ?2")
    Integer sumMaidensByMatchIdAndTeams(String matchId, Integer teams);
}
