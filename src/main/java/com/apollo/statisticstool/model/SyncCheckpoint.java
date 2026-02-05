package com.apollo.statisticstool.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "sync_checkpoints")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SyncCheckpoint {
    @Id
    private String repositoryUrl;
    private String lastCommitHash;
}
