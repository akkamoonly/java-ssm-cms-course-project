-- 旧库升级脚本：为已存在的 cms_article 表补齐指向当前库 cms_category(id) 的固定分类外键 fk_article_category
-- 适用场景：已使用早期版本 db/init/003-content.sql（未含外键）初始化过的 MySQL 8.0 数据库。
-- 约束与契约：
--   1. 应用层 ArticleCommandService 按固定约束名 fk_article_category（大小写无关完整标识匹配）识别分类外键失败并返回 400 CATEGORY_NOT_FOUND；
--      新库建表及本迁移新增外键均使用标准小写名 fk_article_category。
--   2. 在任何跳过或 ALTER TABLE 之前，先全面检查 cms_article 上所有涉及 category_id 的外键及同名约束 fk_article_category：
--      - 若存在任何异名分类外键（LOWER(CONSTRAINT_NAME) <> 'fk_article_category'，无论 CASCADE/SET NULL/跨库/目标错误，或结构等价的异名外键），
--        一律明确中止并输出约束元数据，避免 CASCADE 绕过 RESTRICT、避免并存重复外键、避免异名外键导致应用无法识别。
--      - 若存在同名约束（LOWER(CONSTRAINT_NAME) = 'fk_article_category'），必须严格核对：FOREIGN KEY、单列 category_id、
--        REFERENCED_TABLE_SCHEMA = DATABASE()、REFERENCED_TABLE_NAME = 'cms_category'、REFERENCED_COLUMN_NAME = 'id'、
--        DELETE_RULE/UPDATE_RULE 均为 RESTRICT 或 NO ACTION；不符时明确报错中止。
--      - 与 category_id 无关的外键（例如 author_id / target_lab_type_id）保持原状。
--   3. 无论目标库是待加外键还是已存在正确外键，均在“安全跳过”或 ALTER TABLE 之前执行全量孤立引用检查（包含 deleted = 0 与 deleted = 1）；
--      若发现孤立 category_id，输出数量与定位 SQL 并以 SQLSTATE 45000 中止，不修改历史数据也不改动已有外键。
--   4. 绝不自动删除未知约束或修改历史文章。

DROP PROCEDURE IF EXISTS sp_migrate_article_category_fk;

DELIMITER $$

CREATE PROCEDURE sp_migrate_article_category_fk()
proc: BEGIN
    DECLARE v_article_table INT DEFAULT 0;
    DECLARE v_category_table INT DEFAULT 0;
    DECLARE v_other_cat_fk_count INT DEFAULT 0;
    DECLARE v_other_cat_fk_names VARCHAR(80) DEFAULT '';
    DECLARE v_same_name_exists INT DEFAULT 0;
    DECLARE v_same_name_cols INT DEFAULT 0;
    DECLARE v_same_name_valid INT DEFAULT 0;
    DECLARE v_has_valid_fk INT DEFAULT 0;
    DECLARE v_orphan_count BIGINT DEFAULT 0;
    DECLARE v_err VARCHAR(128);

    SELECT COUNT(*) INTO v_article_table
    FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cms_article';

    SELECT COUNT(*) INTO v_category_table
    FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cms_category';

    IF v_article_table = 0 OR v_category_table = 0 THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Migration aborted: both cms_article and cms_category tables must exist.';
    END IF;

    -- 1. 优先检查所有涉及 category_id 的异名外键（即使 fk_article_category 已存在也必须检查）
    SELECT COUNT(DISTINCT kcu.CONSTRAINT_NAME),
           LEFT(IFNULL(GROUP_CONCAT(DISTINCT kcu.CONSTRAINT_NAME ORDER BY kcu.CONSTRAINT_NAME SEPARATOR ','), ''), 60)
      INTO v_other_cat_fk_count, v_other_cat_fk_names
    FROM information_schema.KEY_COLUMN_USAGE kcu
    WHERE kcu.TABLE_SCHEMA = DATABASE()
      AND kcu.TABLE_NAME = 'cms_article'
      AND kcu.COLUMN_NAME = 'category_id'
      AND kcu.REFERENCED_TABLE_NAME IS NOT NULL
      AND LOWER(kcu.CONSTRAINT_NAME) <> 'fk_article_category';

    IF v_other_cat_fk_count > 0 THEN
        SELECT kcu.CONSTRAINT_NAME,
               kcu.COLUMN_NAME,
               kcu.REFERENCED_TABLE_SCHEMA,
               kcu.REFERENCED_TABLE_NAME,
               kcu.REFERENCED_COLUMN_NAME,
               rc.DELETE_RULE,
               rc.UPDATE_RULE
        FROM information_schema.KEY_COLUMN_USAGE kcu
        JOIN information_schema.REFERENTIAL_CONSTRAINTS rc
          ON rc.CONSTRAINT_SCHEMA = kcu.TABLE_SCHEMA
         AND rc.TABLE_NAME = kcu.TABLE_NAME
         AND rc.CONSTRAINT_NAME = kcu.CONSTRAINT_NAME
        WHERE kcu.TABLE_SCHEMA = DATABASE()
          AND kcu.TABLE_NAME = 'cms_article'
          AND kcu.COLUMN_NAME = 'category_id'
          AND kcu.REFERENCED_TABLE_NAME IS NOT NULL
          AND LOWER(kcu.CONSTRAINT_NAME) <> 'fk_article_category'
        ORDER BY kcu.CONSTRAINT_NAME;

        SELECT 'Inspect SHOW CREATE TABLE cms_article; standardize to fixed name fk_article_category (add fk_article_category first, then drop the alternate FK to avoid any integrity gap).' AS remediation_hint;
        SET v_err = CONCAT('Conflict: alternate category_id FK(s) found: ', v_other_cat_fk_names, '.');
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = v_err;
    END IF;

    -- 2. 检查同名约束 fk_article_category（大小写无关匹配，核对约束类型、单列、当前库 REFERENCED_TABLE_SCHEMA = DATABASE()、目标表列及非级联规则）
    SELECT COUNT(*) INTO v_same_name_exists
    FROM information_schema.TABLE_CONSTRAINTS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'cms_article'
      AND LOWER(CONSTRAINT_NAME) = 'fk_article_category';

    IF v_same_name_exists > 0 THEN
        SELECT COUNT(*) INTO v_same_name_cols
        FROM information_schema.KEY_COLUMN_USAGE
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'cms_article'
          AND LOWER(CONSTRAINT_NAME) = 'fk_article_category';

        SELECT COUNT(*) INTO v_same_name_valid
        FROM information_schema.TABLE_CONSTRAINTS tc
        JOIN information_schema.KEY_COLUMN_USAGE kcu
          ON kcu.TABLE_SCHEMA = tc.TABLE_SCHEMA
         AND kcu.TABLE_NAME = tc.TABLE_NAME
         AND kcu.CONSTRAINT_NAME = tc.CONSTRAINT_NAME
        JOIN information_schema.REFERENTIAL_CONSTRAINTS rc
          ON rc.CONSTRAINT_SCHEMA = tc.TABLE_SCHEMA
         AND rc.TABLE_NAME = tc.TABLE_NAME
         AND rc.CONSTRAINT_NAME = tc.CONSTRAINT_NAME
        WHERE tc.TABLE_SCHEMA = DATABASE()
          AND tc.TABLE_NAME = 'cms_article'
          AND LOWER(tc.CONSTRAINT_NAME) = 'fk_article_category'
          AND tc.CONSTRAINT_TYPE = 'FOREIGN KEY'
          AND kcu.COLUMN_NAME = 'category_id'
          AND kcu.REFERENCED_TABLE_SCHEMA = DATABASE()
          AND kcu.REFERENCED_TABLE_NAME = 'cms_category'
          AND kcu.REFERENCED_COLUMN_NAME = 'id'
          AND rc.DELETE_RULE IN ('RESTRICT', 'NO ACTION')
          AND rc.UPDATE_RULE IN ('RESTRICT', 'NO ACTION');

        IF v_same_name_cols = 1 AND v_same_name_valid = 1 THEN
            SET v_has_valid_fk = 1;
        ELSE
            SELECT tc.CONSTRAINT_NAME,
                   tc.CONSTRAINT_TYPE,
                   kcu.COLUMN_NAME,
                   kcu.REFERENCED_TABLE_SCHEMA,
                   kcu.REFERENCED_TABLE_NAME,
                   kcu.REFERENCED_COLUMN_NAME,
                   rc.DELETE_RULE,
                   rc.UPDATE_RULE
            FROM information_schema.TABLE_CONSTRAINTS tc
            LEFT JOIN information_schema.KEY_COLUMN_USAGE kcu
              ON kcu.TABLE_SCHEMA = tc.TABLE_SCHEMA
             AND kcu.TABLE_NAME = tc.TABLE_NAME
             AND kcu.CONSTRAINT_NAME = tc.CONSTRAINT_NAME
            LEFT JOIN information_schema.REFERENTIAL_CONSTRAINTS rc
              ON rc.CONSTRAINT_SCHEMA = tc.TABLE_SCHEMA
             AND rc.TABLE_NAME = tc.TABLE_NAME
             AND rc.CONSTRAINT_NAME = tc.CONSTRAINT_NAME
            WHERE tc.TABLE_SCHEMA = DATABASE()
              AND tc.TABLE_NAME = 'cms_article'
              AND LOWER(tc.CONSTRAINT_NAME) = 'fk_article_category';

            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'Conflict: fk_article_category definition invalid (check schema/column/target/rules); run SHOW CREATE TABLE cms_article.';
        END IF;
    END IF;

    -- 3. 在任何“安全跳过”或 ALTER TABLE 之前，统一检查全量孤立 category_id（包含 deleted = 0 与 deleted = 1）
    SELECT COUNT(*) INTO v_orphan_count
    FROM cms_article a
    LEFT JOIN cms_category c ON c.id = a.category_id
    WHERE c.id IS NULL;

    IF v_orphan_count > 0 THEN
        SELECT v_orphan_count AS orphan_article_count,
               'SELECT a.id, a.title, a.category_id, a.status, a.deleted FROM cms_article a LEFT JOIN cms_category c ON c.id = a.category_id WHERE c.id IS NULL;' AS diagnostic_query;
        SET v_err = CONCAT('Migration aborted: ', v_orphan_count, ' orphan cms_article.category_id row(s) incl. deleted=1.');
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = v_err;
    END IF;

    -- 4. 若已存在合法的 fk_article_category 且历史数据完整，则安全跳过
    IF v_has_valid_fk = 1 THEN
        SELECT 'fk_article_category already exists with expected definition and no orphan rows; skipped.' AS migration_status;
        LEAVE proc;
    END IF;

    -- 5. 追加标准小写名称的外键约束（与新库 003-content.sql 保持一致，禁止级联删除）
    ALTER TABLE cms_article
        ADD CONSTRAINT fk_article_category
            FOREIGN KEY (category_id) REFERENCES cms_category (id)
            ON DELETE RESTRICT
            ON UPDATE RESTRICT;

    SELECT 'Added fk_article_category on cms_article(category_id) -> cms_category(id).' AS migration_status;
END$$

DELIMITER ;

CALL sp_migrate_article_category_fk();
DROP PROCEDURE IF EXISTS sp_migrate_article_category_fk;
