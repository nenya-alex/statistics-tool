# CREATE TABLE IF NOT EXISTS `matches`
# (
#     `id`          BIGINT       NOT NULL AUTO_INCREMENT,
#     `match_id`    VARCHAR(255) NOT NULL,
#     `competition` VARCHAR(255) NOT NULL,
#     `country`     VARCHAR(255) NOT NULL,
#     `gender`      VARCHAR(255) NOT NULL,
#     `match_type`  VARCHAR(255) NOT NULL,
#     `result_type` VARCHAR(255) NOT NULL,
#     `start_date`  DATE         NOT NULL,
#     `team1`       VARCHAR(255) NOT NULL,
#     `team2`       VARCHAR(255) NOT NULL,
#     `winner`      VARCHAR(255) NOT NULL,
#     `venue`       VARCHAR(255) NOT NULL,
#     PRIMARY KEY (`id`),
#     UNIQUE KEY (`match_id`)
# );
#
# CREATE TABLE IF NOT EXISTS `team_match_stats`
# (
#     `id`          BIGINT NOT NULL AUTO_INCREMENT,
#     `match_id`    VARCHAR(255),
#     `team_name`   VARCHAR(255),
#     `teams`       INTEGER,
#     `runs`        INTEGER,
#     `wickets`     INTEGER,
#     `balls_faced` INTEGER,
#     PRIMARY KEY (`id`),
#     UNIQUE KEY (`match_id`)
# );

create table batting_stats
(
    id          BIGINT primary key AUTO_INCREMENT,
    balls_faced integer,
    batter      varchar(255),
    bowler      varchar(255),
    country     varchar(255),
    fours       integer,
    gender      varchar(255),
    how_out     varchar(255),
    innings     integer,
    match_date  date,
    match_id    varchar(255),
    match_type  varchar(255),
    is_out      tinyint(1),
    score       integer,
    sixes       integer,
    strike_rate double precision,
    teams       integer
);

create table bowling_stats
(
    id   BIGINT primary key AUTO_INCREMENT,
    bowler      varchar(255),
    country     varchar(255),
    economy     double precision,
    extra_balls integer,
    gender      varchar(255),
    hat_trick   boolean,
    innings     integer,
    maidens     integer,
    match_date  date,
    match_id    varchar(255),
    match_type  varchar(255),
    no_balls    integer,
    overs       double precision,
    player      varchar(255),
    runs        integer,
    teams       integer,
    wickets     integer,
    wides       integer
);

create table matches
(
    match_id       varchar(255) not null primary key,
    competition    varchar(255),
    country        varchar(255),
    gender         varchar(255),
    match_type     varchar(255),
    result_type    varchar(255),
    start_date     date,
    team1          varchar(255),
    team2          varchar(255),
    venue          varchar(255),
    winner         varchar(255),
    winning_margin varchar(255)
);

create table players
(
    id          BIGINT primary key AUTO_INCREMENT,
    birth_date  date,
    death_date  date,
    fast        boolean,
    fast_medium boolean,
    googly      boolean,
    leg_break   boolean,
    lh_bat      boolean,
    lh_bowl     boolean,
    lob         boolean,
    match_id    varchar(255),
    medium      boolean,
    medium_fast boolean,
    off_break   boolean,
    player      varchar(255),
    position    integer,
    rh_bat      boolean,
    rh_bowl     boolean,
    seam        boolean,
    slow_medium boolean,
    teams       integer
);

create table sync_checkpoints
(
    repository_url   varchar(255) not null primary key,
    last_commit_hash varchar(255)
);

create table team_match_stats
(
    id                BIGINT primary key AUTO_INCREMENT,
    balls_bowled      integer,
    balls_faced       integer,
    country           varchar(255),
    gender            varchar(255),
    maidens           integer,
    match_date        date,
    match_id          varchar(255),
    match_type        varchar(255),
    max_wicket_bowler varchar(255),
    team_name         varchar(255),
    teams             integer,
    total_fours       integer,
    total_sixes       integer
);