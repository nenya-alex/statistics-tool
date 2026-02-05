package com.apollo.statisticstool.service;

import com.apollo.statisticstool.model.BattingStat;
import com.apollo.statisticstool.model.BowlingStat;
import com.apollo.statisticstool.model.Match;
import com.apollo.statisticstool.model.Player;
import com.apollo.statisticstool.model.TeamMatchStat;
import com.apollo.statisticstool.repository.BattingStatRepository;
import com.apollo.statisticstool.repository.BowlingStatRepository;
import com.apollo.statisticstool.repository.MatchRepository;
import com.apollo.statisticstool.repository.PlayerRepository;
import com.apollo.statisticstool.repository.TeamMatchStatRepository;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvValidationException;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class IngestionService {

    private final MatchRepository matchRepository;
    private final BattingStatRepository battingStatRepository;
    private final BowlingStatRepository bowlingStatRepository;
    private final PlayerRepository playerRepository;
    private final TeamMatchStatRepository teamMatchStatRepository;

    @Value("${app.sync.filter.gender:}")
    private List<String> filterGender;

    @Value("${app.sync.filter.country:}")
    private List<String> filterCountry;

    @Value("${app.sync.filter.match-type:}")
    private List<String> filterMatchType;

    @Data
    private static class FileMetadata {
        private String gender;
        private String country;
        private String matchType;
    }

    public void ingestDirectory(String path) throws IOException {
        log.info("Walking path: {}. Filters - Gender: {}, Country: {}, MatchType: {}", 
                path, filterGender, filterCountry, filterMatchType);
        Files.walk(Paths.get(path))
                .filter(Files::isRegularFile)
                .filter(p -> p.toString().endsWith(".csv"))
                .filter(this::matchesFilters)
                .forEach(this::ingestFile);
        
        finalizeTeamUpdatedStats();
    }

    public void ingestFiles(String basePath, List<String> relativePaths) {
        log.info("Ingesting {} specific files from {}. Applying filters...", relativePaths.size(), basePath);
        for (String relPath : relativePaths) {
            Path p = Paths.get(basePath, relPath);
            if (Files.exists(p) && Files.isRegularFile(p) && relPath.endsWith(".csv")) {
                if (matchesFilters(p)) {
                    ingestFile(p);
                } else {
                    log.debug("File skipped by filters: {}", relPath);
                }
            }
        }
        finalizeTeamUpdatedStats();
    }

    private boolean matchesFilters(Path p) {
        FileMetadata meta = extractMetadata(p);
        
        if (filterGender != null && !filterGender.isEmpty() && !filterGender.contains("")) {
            if (meta.getGender() == null || !filterGender.contains(meta.getGender())) {
                return false;
            }
        }
        
        if (filterCountry != null && !filterCountry.isEmpty() && !filterCountry.contains("")) {
            if (meta.getCountry() == null || !filterCountry.contains(meta.getCountry())) {
                return false;
            }
        }
        
        if (filterMatchType != null && !filterMatchType.isEmpty() && !filterMatchType.contains("")) {
            if (meta.getMatchType() == null || !filterMatchType.contains(meta.getMatchType())) {
                return false;
            }
        }
        
        return true;
    }

    private void ingestFile(Path p) {
        try {
            FileMetadata meta = extractMetadata(p);
            String fileName = p.getFileName().toString();
            if (fileName.endsWith("_teams.csv")) {
                log.debug("Ingesting teams: {}", p);
                ingestTeams(p, meta);
            } else if (fileName.endsWith("_batting.csv")) {
                log.debug("Ingesting batting: {}", p);
                ingestBatting(p, meta);
            } else if (fileName.endsWith("_bowling.csv")) {
                log.debug("Ingesting bowling: {}", p);
                ingestBowling(p, meta);
            } else if (fileName.endsWith("_players.csv")) {
                log.debug("Ingesting players: {}", p);
                ingestPlayers(p);
            }
        } catch (Exception e) {
            log.error("Failed to ingest file: " + p, e);
        }
    }

    private FileMetadata extractMetadata(Path p) {
        FileMetadata meta = new FileMetadata();
        String pathStr = p.toString().replace("\\", "/");
        
        if (pathStr.contains("/men/")) {
            meta.setGender("men");
        } else if (pathStr.contains("/women/")) {
            meta.setGender("women");
        }

        String[] parts = pathStr.split("/");
        int genderIdx = -1;
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].equals("men") || parts[i].equals("women")) {
                genderIdx = i;
                break;
            }
        }

        if (genderIdx != -1 && genderIdx + 2 < parts.length) {
            meta.setCountry(parts[genderIdx + 1]);
            meta.setMatchType(parts[genderIdx + 2]);
        }
        
        return meta;
    }

    private LocalDate extractDateFromMatchId(String matchId) {
        if (matchId != null && matchId.length() >= 8) {
            try {
                String datePart = matchId.substring(0, 8);
                return LocalDate.parse(datePart, DateTimeFormatter.ofPattern("yyyyMMdd"));
            } catch (Exception e) {
                log.warn("Failed to extract date from matchId: {}", matchId);
            }
        }
        return null;
    }

    @Transactional
    public void ingestTeams(Path path, FileMetadata meta) throws IOException, CsvValidationException {
        try (CSVReader reader = new CSVReader(new FileReader(path.toFile()))) {
            String[] header = reader.readNext();
            Map<String, Integer> colMap = getColumnMap(header);
            
            String[] line;
            Map<String, Match> matchCache = new HashMap<>();

            while ((line = reader.readNext()) != null) {
                try {
                    String matchId = line[colMap.get("match_id")];
                    if (matchRepository.existsById(matchId)) continue;

                    Match match = matchCache.computeIfAbsent(matchId, id -> {
                        Match m = new Match();
                        m.setMatchId(id);
                        m.setGender(meta.getGender());
                        m.setCountry(meta.getCountry());
                        m.setMatchType(meta.getMatchType());
                        return m;
                    });

                    String team = line[colMap.get("team")];
                    int teamNum = parseSafeInt(line[colMap.get("teams")]);
                    if (teamNum == 1) match.setTeam1(team);
                    else match.setTeam2(team);

                    match.setVenue(line[colMap.get("venue")]);
                    match.setCompetition(line[colMap.get("competition")]);
                    match.setStartDate(parseSafeDate(line[colMap.get("start_date")]));
                    match.setWinner(line[colMap.get("winner")]);
                    match.setResultType(line[colMap.get("result_type")]);
                    match.setWinningMargin(line[colMap.get("winning_margin")]);
                } catch (Exception e) {
                    log.warn("Failed to parse teams line in {}: {}", path, e.getMessage());
                }
            }
            if (!matchCache.isEmpty()) {
                matchRepository.saveAll(matchCache.values());
            }
        }
    }

    @Transactional
    public void ingestBatting(Path path, FileMetadata meta) throws IOException, CsvValidationException {
        try (CSVReader reader = new CSVReader(new FileReader(path.toFile()))) {
            String[] header = reader.readNext();
            Map<String, Integer> colMap = getColumnMap(header);

            String[] line;
            while ((line = reader.readNext()) != null) {
                String matchId = line[colMap.get("match_id")];
                try {
                    BattingStat stat = new BattingStat();
                    stat.setMatchId(matchId);
                    stat.setTeams(parseSafeInt(line[colMap.get("teams")]));
                    stat.setInnings(parseSafeInt(line[colMap.get("innings")]));
                    stat.setBatter(line[colMap.get("batter")]);
                    stat.setHowOut(line[colMap.get("howout")]);
                    stat.setBowler(line[colMap.get("bowler")]);
                    stat.setScore(parseSafeInt(line[colMap.get("score")]));
                    stat.setFours(parseSafeInt(line[colMap.get("fours")]));
                    stat.setSixes(parseSafeInt(line[colMap.get("sixes")]));
                    stat.setBallsFaced(parseSafeInt(line[colMap.get("ballsfaced")]));
                    stat.setIsOut(line[colMap.get("out")].equals("1"));

                    if (stat.getBallsFaced() != null && stat.getBallsFaced() > 0) {
                        stat.setStrikeRate((double) stat.getScore() / stat.getBallsFaced() * 100);
                    }
                    
                    stat.setGender(meta.getGender());
                    stat.setCountry(meta.getCountry());
                    stat.setMatchType(meta.getMatchType());
                    stat.setMatchDate(extractDateFromMatchId(matchId));

                    battingStatRepository.save(stat);
                } catch (Exception e) {
                    log.warn("Failed to parse batting line in {}: {}", path, e.getMessage());
                }
            }
        }
    }

    @Transactional
    public void ingestBowling(Path path, FileMetadata meta) throws IOException, CsvValidationException {
        try (CSVReader reader = new CSVReader(new FileReader(path.toFile()))) {
            String[] header = reader.readNext();
            Map<String, Integer> colMap = getColumnMap(header);

            String[] line;
            while ((line = reader.readNext()) != null) {
                String matchId = line[colMap.get("match_id")];
                try {
                    BowlingStat stat = new BowlingStat();
                    stat.setMatchId(matchId);
                    stat.setTeams(parseSafeInt(line[colMap.get("teams")]));
                    stat.setInnings(parseSafeInt(line[colMap.get("innings")]));
                    stat.setPlayer(line[colMap.get("player")]);
                    stat.setBowler(line[colMap.get("bowler")]);
                    stat.setOvers(parseSafeDouble(line[colMap.get("overs")]));
                    stat.setMaidens(parseSafeInt(line[colMap.get("maidens")]));
                    stat.setRuns(parseSafeInt(line[colMap.get("runs")]));
                    stat.setWickets(parseSafeInt(line[colMap.get("wickets")]));
                    stat.setExtraBalls(parseSafeInt(line[colMap.get("extraballs")]));
                    stat.setNoBalls(parseSafeInt(line[colMap.get("noballs")]));
                    stat.setWides(parseSafeInt(line[colMap.get("wides")]));
                    stat.setHatTrick(line[colMap.get("hat_trick")].equals("1"));

                    if (stat.getOvers() != null && stat.getOvers() > 0) {
                        stat.setEconomy(stat.getRuns() / stat.getOvers());
                    }

                    stat.setGender(meta.getGender());
                    stat.setCountry(meta.getCountry());
                    stat.setMatchType(meta.getMatchType());
                    stat.setMatchDate(extractDateFromMatchId(matchId));

                    bowlingStatRepository.save(stat);
                } catch (Exception e) {
                    log.warn("Failed to parse bowling line in {}: {}", path, e.getMessage());
                }
            }
        }
    }

    @Transactional
    public void ingestPlayers(Path path) throws IOException, CsvValidationException {
        try (CSVReader reader = new CSVReader(new FileReader(path.toFile()))) {
            String[] header = reader.readNext();
            Map<String, Integer> colMap = getColumnMap(header);

            String[] line;
            while ((line = reader.readNext()) != null) {
                String matchId = line[colMap.get("match_id")];
                if (playerRepository.existsByMatchId(matchId)) continue;

                try {
                    Player player = new Player();
                    player.setMatchId(matchId);
                    player.setTeams(parseSafeInt(line[colMap.get("teams")]));
                    player.setPosition(parseSafeInt(line[colMap.get("position")]));
                    player.setPlayer(line[colMap.get("player")]);
                    player.setBirthDate(parseSafeDate(line[colMap.get("birth_date")]));
                    player.setDeathDate(parseSafeDate(line[colMap.get("death_date")]));
                    
                    player.setRhBat(parseSafeBool(line[colMap.get("rh_bat")]));
                    player.setLhBat(parseSafeBool(line[colMap.get("lh_bat")]));
                    player.setRhBowl(parseSafeBool(line[colMap.get("rh_bowl")]));
                    player.setLhBowl(parseSafeBool(line[colMap.get("lh_bowl")]));
                    player.setFast(parseSafeBool(line[colMap.get("fast")]));
                    player.setFastMedium(parseSafeBool(line[colMap.get("fast_medium")]));
                    player.setMediumFast(parseSafeBool(line[colMap.get("medium_fast")]));
                    player.setMedium(parseSafeBool(line[colMap.get("medium")]));
                    player.setSlowMedium(parseSafeBool(line[colMap.get("slow_medium")]));
                    player.setLob(parseSafeBool(line[colMap.get("lob")]));
                    player.setSeam(parseSafeBool(line[colMap.get("seam")]));
                    player.setOffBreak(parseSafeBool(line[colMap.get("off_break")]));
                    player.setLegBreak(parseSafeBool(line[colMap.get("leg_break")]));
                    player.setGoogly(parseSafeBool(line[colMap.get("googly")]));

                    playerRepository.save(player);
                } catch (Exception e) {
                    log.warn("Failed to parse player line in {}: {}", path, e.getMessage());
                }
            }
        }
    }

    @Transactional
    public void finalizeTeamUpdatedStats() {
        log.info("Finalizing team updated stats...");
        List<Match> matches = matchRepository.findAll();
        for (Match match : matches) {
            updateTeamStatsForMatch(match, 1, match.getTeam1());
            updateTeamStatsForMatch(match, 2, match.getTeam2());
        }
    }

    private void updateTeamStatsForMatch(Match match, int teamNum, String teamName) {
        if (teamName == null) return;

        TeamMatchStat stat = teamMatchStatRepository.findByMatchIdAndTeams(match.getMatchId(), teamNum)
                .orElse(new TeamMatchStat());

        stat.setMatchId(match.getMatchId());
        stat.setTeams(teamNum);
        stat.setTeamName(teamName);
        stat.setGender(match.getGender());
        stat.setCountry(match.getCountry());
        stat.setMatchType(match.getMatchType());
        stat.setMatchDate(extractDateFromMatchId(match.getMatchId()));

        Integer fours = battingStatRepository.sumFoursByMatchIdAndTeams(match.getMatchId(), teamNum);
        Integer sixes = battingStatRepository.sumSixesByMatchIdAndTeams(match.getMatchId(), teamNum);
        stat.setTotalFours(fours != null ? fours : 0);
        stat.setTotalSixes(sixes != null ? sixes : 0);

        int oppTeam = (teamNum == 1) ? 2 : 1;
        Integer ballsFaced = bowlingStatRepository.sumBallsByMatchIdAndTeams(match.getMatchId(), oppTeam);
        stat.setBallsFaced(ballsFaced != null ? ballsFaced : 0);

        Integer ballsBowled = bowlingStatRepository.sumBallsByMatchIdAndTeams(match.getMatchId(), teamNum);
        Integer maidens = bowlingStatRepository.sumMaidensByMatchIdAndTeams(match.getMatchId(), teamNum);
        stat.setBallsBowled(ballsBowled != null ? ballsBowled : 0);
        stat.setMaidens(maidens != null ? maidens : 0);

        List<BowlingStat> bowlers = bowlingStatRepository.findByMatchIdAndTeams(match.getMatchId(), teamNum);
        bowlers.stream()
                .max(Comparator.comparingInt(b -> b.getWickets() != null ? b.getWickets() : 0))
                .ifPresent(b -> stat.setMaxWicketBowler(b.getBowler()));

        teamMatchStatRepository.save(stat);
    }

    private Map<String, Integer> getColumnMap(String[] header) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < header.length; i++) {
            map.put(header[i], i);
        }
        return map;
    }

    private Integer parseSafeInt(String val) {
        if (val == null || val.isEmpty() || val.equals("NA")) return 0;
        try {
            return Integer.parseInt(val);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private Double parseSafeDouble(String val) {
        if (val == null || val.isEmpty() || val.equals("NA")) return 0.0;
        try {
            return Double.parseDouble(val);
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private LocalDate parseSafeDate(String val) {
        if (val == null || val.isEmpty() || val.equals("NA") || val.startsWith("9999")) return null;
        try {
            return LocalDate.parse(val);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private Boolean parseSafeBool(String val) {
        if (val == null || val.isEmpty() || val.equals("NA")) return false;
        return val.equals("1") || val.equalsIgnoreCase("true");
    }
}
