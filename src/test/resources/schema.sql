CREATE TABLE IF NOT EXISTS rss_resource (
    rss_resource_id BIGINT       NOT NULL AUTO_INCREMENT,
    url             VARCHAR(200) NOT NULL,
    topic_id        BIGINT       NOT NULL,
    active          SMALLINT     NOT NULL,
    deleted         SMALLINT     NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_rss_resource PRIMARY KEY (rss_resource_id),
    CONSTRAINT chk_rss_resource_active CHECK (active IN (0, 1)),
    CONSTRAINT chk_rss_resource_deleted CHECK (deleted IN (0, 1))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

