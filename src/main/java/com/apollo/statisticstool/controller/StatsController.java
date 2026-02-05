package com.apollo.statisticstool.controller;

import com.apollo.statisticstool.model.TeamMatchStat;
import com.apollo.statisticstool.repository.BattingStatRepository;
import com.apollo.statisticstool.repository.TeamMatchStatRepository;
import com.apollo.statisticstool.service.SyncCoordinator;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class StatsController {

    private final BattingStatRepository battingStatRepository;
    private final TeamMatchStatRepository teamMatchStatRepository;
    private final SyncCoordinator syncCoordinator;

    @PostMapping("/sync")
    public String triggerSync() {
        new Thread(syncCoordinator::fullSync).start();
        return "Sync triggered";
    }

    @GetMapping("/top-scorers")
    public List<Map<String, Object>> getTopScorers() {
        return battingStatRepository.getTopScorers().stream()
                .limit(10)
                .map(row -> Map.of(
                        "batter", row[0],
                        "totalRuns", row[1],
                        "avgSR", row[2] != null ? row[2] : 0
                ))
                .collect(Collectors.toList());
    }

    @GetMapping("/team-stats")
    public List<TeamMatchStat> getTeamStats() {
        return teamMatchStatRepository.findAll();
    }
}
