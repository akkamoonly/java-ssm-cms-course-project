-- 模块 C：文章与审核
-- 在 001-platform.sql 之后执行。合入 A/B 后的推荐顺序：
--   SOURCE db/init/001-platform.sql
--   SOURCE db/init/002-identity.sql
--   SOURCE db/init/002-taxonomy.sql
--   SOURCE db/init/003-content.sql
--   SOURCE db/init/003-content-demo.sql
--
-- 表中 category_id 已启用指向 cms_category(id) 的外键，确保文章写入与分类删除并发时不会留下孤立引用。
-- 软删除文章（deleted = 1）仍保留历史分类引用，与 ArticleCategoryUsage 的全量引用检查口径一致。
-- author_id / target_lab_type_id / reviewer_id 等外键可按需参考文末注释追加。

CREATE TABLE IF NOT EXISTS cms_article (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(200) NOT NULL,
    body MEDIUMTEXT NOT NULL,
    author_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    visibility VARCHAR(16) NOT NULL,
    target_lab_type_id BIGINT NULL,
    status VARCHAR(16) NOT NULL,
    published_at TIMESTAMP(6) NULL DEFAULT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_article_author (author_id, deleted, status),
    KEY idx_article_category (category_id, deleted, status),
    KEY idx_article_visible (deleted, status, visibility, target_lab_type_id, published_at, id),
    CONSTRAINT fk_article_category FOREIGN KEY (category_id) REFERENCES cms_category (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS cms_review_record (
    id BIGINT NOT NULL AUTO_INCREMENT,
    article_id BIGINT NOT NULL,
    reviewer_id BIGINT NOT NULL,
    result VARCHAR(16) NOT NULL,
    reason VARCHAR(500) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_review_article (article_id, created_at),
    KEY idx_review_reviewer (reviewer_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 新库建表已包含 fk_article_category；按旧版 003 建出的库请执行 db/migration/001-add-article-category-fk.sql，
-- 不要通过重跑本建表脚本或手工重复添加 fk_article_category 升级。
-- 如需追加其余可选外键（须先导入 002-identity.sql）：
-- ALTER TABLE cms_article
--     ADD CONSTRAINT fk_article_author
--         FOREIGN KEY (author_id) REFERENCES sys_user (id),
--     ADD CONSTRAINT fk_article_target_lab_type
--         FOREIGN KEY (target_lab_type_id) REFERENCES lab_type (id);
-- ALTER TABLE cms_review_record
--     ADD CONSTRAINT fk_review_article
--         FOREIGN KEY (article_id) REFERENCES cms_article (id),
--     ADD CONSTRAINT fk_review_reviewer
--         FOREIGN KEY (reviewer_id) REFERENCES sys_user (id);
