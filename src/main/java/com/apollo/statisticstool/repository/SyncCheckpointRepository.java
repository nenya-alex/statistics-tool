package com.apollo.statisticstool.repository;

import com.apollo.statisticstool.model.SyncCheckpoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SyncCheckpointRepository extends JpaRepository<SyncCheckpoint, String> {
    Optional<SyncCheckpoint> findByRepositoryUrl(String s);
}
