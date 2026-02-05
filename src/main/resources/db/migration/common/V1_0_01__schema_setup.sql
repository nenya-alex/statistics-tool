CREATE TABLE IF NOT EXISTS `matches`
(
    `id`          BIGINT       NOT NULL AUTO_INCREMENT,
    `match_id`    VARCHAR(255) NOT NULL,
    `competition` VARCHAR(255) NOT NULL,
    `country`     VARCHAR(255) NOT NULL,
    `gender`      VARCHAR(255) NOT NULL,
    `match_type`  VARCHAR(255) NOT NULL,
    `result_type` VARCHAR(255) NOT NULL,
    `start_date`  DATE         NOT NULL,
    `team1`       VARCHAR(255) NOT NULL,
    `team2`       VARCHAR(255) NOT NULL,
    `winner`      VARCHAR(255) NOT NULL,
    `venue`       VARCHAR(255) NOT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY (`match_id`)
);

CREATE TABLE IF NOT EXISTS `team_match_stats`
(
    `id`          BIGINT NOT NULL AUTO_INCREMENT,
    `match_id`    VARCHAR(255),
    `team_name`   VARCHAR(255),
    `teams`       INTEGER,
    `runs`        INTEGER,
    `wickets`     INTEGER,
    `balls_faced` INTEGER,
    PRIMARY KEY (`id`),
    UNIQUE KEY (`match_id`)
);
