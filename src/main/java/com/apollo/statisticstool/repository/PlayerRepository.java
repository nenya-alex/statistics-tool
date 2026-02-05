package com.apollo.statisticstool.repository;

import com.apollo.statisticstool.model.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PlayerRepository extends JpaRepository<Player, Long> {
    boolean existsByMatchId(String matchId);
}
