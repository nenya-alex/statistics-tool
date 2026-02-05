package com.apollo.statisticstool.service;

import com.apollo.statisticstool.model.SyncCheckpoint;
import com.apollo.statisticstool.repository.SyncCheckpointRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class SyncCoordinator {

    private final GitSyncService gitSyncService;
    private final IngestionService ingestionService;
    private final SyncCheckpointRepository checkpointRepository;

    @Value("${app.git.repo-url}")
    private String repoUrl;

    @Scheduled(cron = "${app.sync.cron}")
    public void fullSync() {
        log.info("Starting sync process...");
        try {
            gitSyncService.sync();
            String currentPath = gitSyncService.getLocalPath();
            String currentHead = gitSyncService.getCurrentHead();

            Optional<SyncCheckpoint> checkpointOpt = checkpointRepository.findById(repoUrl);

            if (gitSyncService.isLocalMode()) {
                log.info("Local mode: performing full ingestion.");
                ingestionService.ingestDirectory(currentPath);
            } else if (checkpointOpt.isEmpty()) {
                log.info("No previous checkpoint found for {}. Performing initial full ingestion.", repoUrl);
                ingestionService.ingestDirectory(currentPath);
            } else {
                String lastProcessedHash = checkpointOpt.get().getLastCommitHash();
                if (currentHead != null && currentHead.equals(lastProcessedHash)) {
                    log.info("Repository is already at the latest processed commit: {}", currentHead);
                    // Even if no git changes, we might want to re-run aggregation if previous one failed or to be sure
                    ingestionService.finalizeTeamUpdatedStats();
                } else {
                    log.info("Incremental sync: diffing {} -> {}", lastProcessedHash, currentHead);
                    List<String> changedFiles = gitSyncService.getDiffFiles(lastProcessedHash, currentHead);
                    if (changedFiles.isEmpty()) {
                        log.info("No relevant CSV file changes detected in the diff.");
                        ingestionService.finalizeTeamUpdatedStats();
                    } else {
                        ingestionService.ingestFiles(currentPath, changedFiles);
                    }
                }
            }

            if (currentHead != null && !gitSyncService.isLocalMode()) {
                SyncCheckpoint checkpoint = new SyncCheckpoint(repoUrl, currentHead);
                checkpointRepository.save(checkpoint);
                log.info("Checkpoint updated to {}", currentHead);
            }

            log.info("Sync completed successfully.");
        } catch (IOException | GitAPIException e) {
            log.error("Sync failed", e);
        }
    }
}
