-- 旧库升级脚本：为已存在的 cms_article 表补齐指向 cms_category(id) 的分类外键 fk_article_category
-- 适用场景：已使用早期版本 db/init/003-content.sql（未含外键）初始化过的 MySQL 8.0 数据库。
-- 特性：
--   1. 可重复执行（幂等）：正确外键已存在时安全跳过，不新增重复约束。
--   2. 冲突保护：若存在同名但定义不符的约束（如列/目标表不符、含级联删除或非外键约束），明确报错中止。
--   3. 孤立引用检查（包含 deleted = 1 的软删除文章）：存在孤立 category_id 时明确报错并输出定位查询，不自动修改历史数据。
--   4. 语义与新库一致：ON DELETE RESTRICT / ON UPDATE RESTRICT，软删除文章仍保留分类引用，分类不得级联删除文章。

DROP PROCEDURE IF EXISTS sp_migrate_article_category_fk;

DELIMITER $$

CREATE PROCEDURE sp_migrate_article_category_fk()
proc: BEGIN
    DECLARE v_article_table INT DEFAULT 0;
    DECLARE v_category_table INT DEFAULT 0;
    DECLARE v_same_name_exists INT DEFAULT 0;
    DECLARE v_same_name_valid INT DEFAULT 0;
    DECLARE v_same_name_cols INT DEFAULT 0;
    DECLARE v_equiv_fk_exists INT DEFAULT 0;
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

    -- 1. 检查是否已存在同名约束 fk_article_category
    SELECT COUNT(*) INTO v_same_name_exists
    FROM information_schema.TABLE_CONSTRAINTS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'cms_article'
      AND CONSTRAINT_NAME = 'fk_article_category';

    IF v_same_name_exists > 0 THEN
        SELECT COUNT(*) INTO v_same_name_cols
        FROM information_schema.KEY_COLUMN_USAGE
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'cms_article'
          AND CONSTRAINT_NAME = 'fk_article_category';

        SELECT COUNT(*) INTO v_same_name_valid
        FROM information_schema.KEY_COLUMN_USAGE kcu
        JOIN information_schema.REFERENTIAL_CONSTRAINTS rc
          ON rc.CONSTRAINT_SCHEMA = kcu.TABLE_SCHEMA
         AND rc.TABLE_NAME = kcu.TABLE_NAME
         AND rc.CONSTRAINT_NAME = kcu.CONSTRAINT_NAME
        WHERE kcu.TABLE_SCHEMA = DATABASE()
          AND kcu.TABLE_NAME = 'cms_article'
          AND kcu.CONSTRAINT_NAME = 'fk_article_category'
          AND kcu.COLUMN_NAME = 'category_id'
          AND kcu.REFERENCED_TABLE_NAME = 'cms_category'
          AND kcu.REFERENCED_COLUMN_NAME = 'id'
          AND rc.DELETE_RULE IN ('RESTRICT', 'NO ACTION')
          AND rc.UPDATE_RULE IN ('RESTRICT', 'NO ACTION');

        IF v_same_name_cols = 1 AND v_same_name_valid = 1 THEN
            SELECT 'fk_article_category already exists with expected definition; skipped.' AS migration_status;
            LEAVE proc;
        END IF;

        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'Conflict: fk_article_category exists with unexpected definition; check SHOW CREATE TABLE cms_article.';
    END IF;

    -- 2. 检查是否已有其他名称的等价外键覆盖 cms_article(category_id) -> cms_category(id)
    SELECT COUNT(*) INTO v_equiv_fk_exists
    FROM (
        SELECT kcu.CONSTRAINT_NAME
        FROM information_schema.KEY_COLUMN_USAGE kcu
        JOIN information_schema.REFERENTIAL_CONSTRAINTS rc
          ON rc.CONSTRAINT_SCHEMA = kcu.TABLE_SCHEMA
         AND rc.TABLE_NAME = kcu.TABLE_NAME
         AND rc.CONSTRAINT_NAME = kcu.CONSTRAINT_NAME
        WHERE kcu.TABLE_SCHEMA = DATABASE()
          AND kcu.TABLE_NAME = 'cms_article'
          AND kcu.REFERENCED_TABLE_NAME IS NOT NULL
        GROUP BY kcu.CONSTRAINT_NAME, rc.DELETE_RULE, rc.UPDATE_RULE
        HAVING COUNT(*) = 1
           AND MAX(kcu.COLUMN_NAME) = 'category_id'
           AND MAX(kcu.REFERENCED_TABLE_NAME) = 'cms_category'
           AND MAX(kcu.REFERENCED_COLUMN_NAME) = 'id'
           AND rc.DELETE_RULE IN ('RESTRICT', 'NO ACTION')
           AND rc.UPDATE_RULE IN ('RESTRICT', 'NO ACTION')
    ) matched_fk;

    IF v_equiv_fk_exists > 0 THEN
        SELECT 'Equivalent cms_article(category_id) -> cms_category(id) FK already exists; skipped.' AS migration_status;
        LEAVE proc;
    END IF;

    -- 3. 加外键前检查孤立 category_id（必须包含 deleted = 1 的软删除文章）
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

    -- 4. 追加外键约束（与新库 003-content.sql 保持一致，禁止级联删除）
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
