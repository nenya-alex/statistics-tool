package com.apollo.statisticstool.service;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.diff.DiffEntry;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.ObjectReader;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.treewalk.AbstractTreeIterator;
import org.eclipse.jgit.treewalk.CanonicalTreeParser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class GitSyncService {

    @Value("${app.git.repo-url}")
    private String repoUrl;

    @Value("${app.git.local-path}")
    private String localPath;

    @Value("${app.sync.local-mode:false}")
    private boolean localMode;

    @PostConstruct
    public void init() {
        if (localMode && (localPath == null || localPath.equals("/app/data/repo"))) {
            // If in local mode and path is default, try to use /app/daft as a more sensible default for local mode
            File daftDir = new File("/app/daft");
            if (daftDir.exists() && daftDir.isDirectory()) {
                localPath = "/app/daft";
                log.info("Local mode detected, switching default path to /app/daft because it exists");
            } else {
                // Check if ../daft exists (outside container structure but maybe for local testing)
                File parentDaftDir = new File("../daft");
                if (parentDaftDir.exists() && parentDaftDir.isDirectory()) {
                    localPath = "../daft";
                    log.info("Local mode detected, switching default path to ../daft because it exists");
                }
            }
        }
        File localDir = new File(localPath);
        if (!localDir.exists()) {
            localDir.mkdirs();
        }
        log.info("GitSyncService initialized. Local mode: {}, Effective path: {}", localMode, localPath);
    }

    public void sync() throws IOException, GitAPIException {
        if (localMode) {
            log.info("Local mode enabled. Using directory: {}", localPath);
            File localDir = new File(localPath);
            if (!localDir.exists()) {
                log.error("Local directory {} does not exist!", localPath);
                throw new IOException("Local directory not found: " + localPath);
            }
            return;
        }

        File localDir = new File(localPath);
        if (!isGitRepo(localDir)) {
            cloneRepo(localDir);
        } else {
            pullRepo(localDir);
        }
    }

    private boolean isGitRepo(File localDir) {
        File gitDir = new File(localDir, ".git");
        return gitDir.exists() && gitDir.isDirectory();
    }

    private void cloneRepo(File localDir) throws GitAPIException {
        log.info("Cloning repository from {} to {}", repoUrl, localDir.getAbsolutePath());
        if (localDir.exists()) {
            deleteDirectory(localDir);
        }
//        File target = new File("src/main/resources/data/repo");
//        target.getAbsoluteFile().mkdir();

        Git.cloneRepository()
                .setURI(repoUrl)
                .setDirectory(localDir)
                .call()
                .close();
    }

    private void deleteDirectory(File directory) {
        File[] files = directory.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    deleteDirectory(file);
                } else {
                    file.delete();
                }
            }
        }
        directory.delete();
    }

    private void pullRepo(File localDir) throws IOException, GitAPIException {
        log.info("Pulling latest changes in {}", localDir.getAbsolutePath());
        try (Git git = Git.open(localDir)) {
            git.pull().call();
        }
    }

    public String getLocalPath() {
        return localPath;
    }

    public String getCurrentHead() throws IOException {
        if (localMode) return "LOCAL";
        File localDir = new File(localPath);
        if (!isGitRepo(localDir)) return null;

        try (Git git = Git.open(localDir)) {
            ObjectId head = git.getRepository().resolve("HEAD");
            return head != null ? head.getName() : null;
        }
    }

    public List<String> getDiffFiles(String oldHash, String newHash) throws IOException, GitAPIException {
        List<String> changedFiles = new ArrayList<>();
        if (localMode || oldHash == null || newHash == null || oldHash.equals(newHash)) {
            return changedFiles;
        }

        File localDir = new File(localPath);
        try (Git git = Git.open(localDir)) {
            Repository repository = git.getRepository();
            AbstractTreeIterator oldTreeParser = prepareTreeParser(repository, oldHash);
            AbstractTreeIterator newTreeParser = prepareTreeParser(repository, newHash);

            List<DiffEntry> diffs = git.diff()
                    .setOldTree(oldTreeParser)
                    .setNewTree(newTreeParser)
                    .call();

            for (DiffEntry entry : diffs) {
                if (entry.getChangeType() != DiffEntry.ChangeType.DELETE) {
                    changedFiles.add(entry.getNewPath());
                }
            }
        }
        return changedFiles;
    }

    private AbstractTreeIterator prepareTreeParser(Repository repository, String objectId) throws IOException {
        try (RevWalk walk = new RevWalk(repository)) {
            RevCommit commit = walk.parseCommit(repository.resolve(objectId));
            ObjectId treeId = commit.getTree().getId();
            try (ObjectReader reader = repository.newObjectReader()) {
                return new CanonicalTreeParser(null, reader, treeId);
            }
        }
    }
    public boolean isLocalMode() {
        return localMode;
    }
}
