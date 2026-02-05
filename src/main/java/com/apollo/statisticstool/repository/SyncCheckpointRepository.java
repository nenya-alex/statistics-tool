package com.apollo.statisticstool.repository;

import com.apollo.statisticstool.model.SyncCheckpoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SyncCheckpointRepository extends JpaRepository<SyncCheckpoint, String> {
}
