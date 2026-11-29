# 本地构建与部署

公共工程使用 JDK 17 或更高版本、Maven 3.9、Tomcat 10.1 和 MySQL 8.0。当前构建目标为 Java 17。应用通过 Spring MVC 初始化 Servlet，通过 MyBatis-Plus 配置 Mapper 和分页。

实验二 EMP 参考工程使用 JDK 11、Spring 5.3、Tomcat 9 和 `javax.servlet`。课程设计延续其全注解 SSM 和 WAR 部署结构，公共基线采用 Spring 6.2 及本机可用的 Tomcat 10.1，Servlet 包名使用 `jakarta.servlet`。

## 初始化数据库

使用 MySQL 客户端登录具有建库权限的账号（Windows 下建议附加 `--default-character-set=utf8mb4` 避免中文乱码），在仓库根目录按以下说明执行 SQL。为应用配置指向该库的账号，运行时账号至少需要读取和写入应用所用表。

### 新库初始化

全新数据库依次执行以下脚本，`003-content.sql` 建表时已包含 `cms_article.category_id -> cms_category.id` 外键（`fk_article_category`）。演示需要时再导入 `003-content-demo.sql`。

```sql
CREATE DATABASE IF NOT EXISTS lab_safety_cms CHARACTER SET utf8mb4;
USE lab_safety_cms;
SOURCE db/init/001-platform.sql;
SOURCE db/init/002-identity.sql;
SOURCE db/init/002-taxonomy.sql;
SOURCE db/init/003-content.sql;
-- 演示需要时再导入示例文章：
-- SOURCE db/init/003-content-demo.sql;
```

### 旧库升级（已按早期版本 `003-content.sql` 建库）

由于 `CREATE TABLE IF NOT EXISTS` 不会修改已有表，旧库**不能**通过重跑 `003-content.sql` 来补齐外键。请在目标库执行独立且可重复执行的迁移脚本：

```sql
USE lab_safety_cms;
SOURCE db/migration/001-add-article-category-fk.sql;
```

该迁移脚本遵循固定约束名契约（应用层 `ArticleCommandService` 按固定约束名 `fk_article_category` 识别分类外键失败并返回 `400 CATEGORY_NOT_FOUND`）：
1. **全面检查 `category_id` 相关约束**：
   - **安全跳过条件**：当且仅当 `cms_article` 上存在唯一且定义完全匹配的 `fk_article_category`（单列 `category_id` 指向**当前库** `cms_category(id)`，`DELETE_RULE` 与 `UPDATE_RULE` 均为 `RESTRICT` 或 `NO ACTION`），且不存在任何其他涉及 `category_id` 的异名外键时，脚本安全跳过。
   - **冲突与异名中止**：若存在任何同名但定义不符的约束（如 `ON DELETE CASCADE`、跨库外键、`UNIQUE` 约束、列/目标不符），或存在任何涉及 `category_id` 的异名外键（包括异名 `CASCADE`、异名跨库外键或结构等价但名称不同的外键），脚本均会输出约束元数据并明确中止，绝不自动删除未知约束或并存重复外键。若旧库存在结构正确但名称不同的外键，请按安全零窗口顺序人工标准化：先添加 `fk_article_category`，再删除旧的异名外键，随后复跑迁移脚本确认通过。与 `category_id` 无关的外键（如 `author_id`）不受影响。
2. **孤立引用检查（包含 `deleted = 1` 的软删除文章）**：在添加外键前检查全量文章是否存在孤立 `category_id`。若发现不一致数据，脚本会中止并保留原数据不变；可按以下 SQL 定位问题行，人工修复后再重跑迁移脚本：

```sql
SELECT a.id, a.title, a.category_id, a.status, a.deleted
FROM cms_article a
LEFT JOIN cms_category c ON c.id = a.category_id
WHERE c.id IS NULL;
```

## 构建和启动

在仓库根目录运行 `mvn clean verify`。WAR 位于 `cms-app/target/cms.war`。复制 WAR 到 Tomcat 的 `webapps`，在启动 Tomcat 的终端设置下列环境变量。示例使用 PowerShell。

```powershell
$env:CMS_DB_URL = 'jdbc:mysql://127.0.0.1:3306/lab_safety_cms?connectionTimeZone=UTC'
$env:CMS_DB_USER = 'lab_cms'
$secret = Read-Host 'MySQL password' -AsSecureString
$env:CMS_DB_PASSWORD = [Net.NetworkCredential]::new('', $secret).Password
& "$env:CATALINA_HOME\bin\catalina.bat" run
```

默认健康检查地址为 `http://localhost:8080/cms/api/health`，它只检查 HTTP 服务。访问 `http://localhost:8080/cms/api/health/db` 会执行 MySQL 的 `SELECT 1`，数据库不可达时返回 HTTP 503。将 [OpenAPI 定义](apifox.openapi.json) 和 [Postman 验收集合](apifox.postman_collection.json) 导入 Apifox。调整集合中的 `baseUrl` 与实际 Tomcat 端口一致，数据库停机用例在隔离测试实例上单独执行。

## 审计事务验证

在专用测试库初始化日志表后，使用测试库连接参数并设置 `CMS_VERIFY_MYSQL=true`，再执行 `mvn clean verify`。测试通过真实 MySQL 验证审计记录的提交和回滚，并清理本次测试写入的记录。
