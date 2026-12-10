# 《JAVA 框架技术（一）》课程设计实验报告

| 项目 | 内容 |
| --- | --- |
| **课程名称** | JAVA 框架技术（一）课程设计 |
| **项目选题** | 基于 SSM 的高校实验室安全知识库与通报内容管理系统 |
| **负责模块** | 成员 D：审计与集成（`modules/platform`、`cms-app` 及四模块联调部署） |
| **学院 / 专业** | （请填写）计算机科学与技术学院 / 软件工程 |
| **班级 / 学号** | （请填写） |
| **学生姓名** | （请填写，GitHub 账号：`akkamoonly`） |
| **指导教师** | （请填写） |
| **完成日期** | 2026 年 12 月 |

---

## 一、实验背景、目的与个人分工

### 1. 项目背景与业务场景

高校实验室日常运行中，安全规章制度、仪器操作培训指引以及突发安全通报数量多、更新快，而且不同学科实验室（如机电类、化学类、生物类）的风险点和关注内容差别很大。如果所有通报都混在一个列表里推送，容易造成信息过载，真正针对某类实验室的关键警示反而会被淹没。

基于这个实际需求，我们小组在课程设计中选定了《基于 SSM 的高校实验室安全知识库与通报内容管理系统》这一题目，延续实验二（EMP 工程）的全注解 SSM 与 WAR 包部署思路，构建一套支持多级分类、稿件审核流转、按实验室类别定向发布、全流程操作审计追溯的内容管理系统。系统首期核心验收场景如下：

> 作者提交一篇面向机电类实验室的安全通报；审核员审核后退回，作者根据退回意见修订并重新提交；审核通过并发布后，机电类账号可在列表、搜索和详情页中正常查看该通报，而其他类别账号在所有公开入口均无法读取；最后，管理员可以通过审计日志接口追溯审核、发布及下架等关键动作的操作者、目标对象和精确时间。

### 2. 实验目的

通过本次课程设计中模块 D（审计与集成）的设计、编码、测试与全组联调，我主要达成了以下几个方面的训练目标：

1. **掌握现代 SSM 全注解整合与多模块工程管理**：将实验二中基于 JDK 11 + Spring 5.3 + Tomcat 9（`javax.servlet`）的单体结构，升级并重构为基于 Java 17 + Spring 6.2.18 + MyBatis-Plus 3.5.16 + Tomcat 10.1（`jakarta.servlet`）的 Maven 多模块工程，理清 Root 容器与 Servlet 容器的职责边界。
2. **建立统一的 Web 接口基础设施**：设计和实现全局响应封装、分页模型、参数校验与全局异常处理机制，避免四个业务模块各自返回五花八门的 JSON 格式或把内部堆栈直接暴露给客户端。
3. **深入理解 Spring 声明式事务传播行为**：在操作审计模块中，通过真实 MySQL 数据库验证 `Propagation.MANDATORY`（成功日志随业务事务同生共死）与 `Propagation.REQUIRES_NEW`（失败日志独立提交、不受主事务回滚影响）的差异。
4. **锻炼跨模块集成与数据库演进能力**：在合并 A、B、C 三个业务模块的过程中，解决权限标识不统一、跨模块引用解耦、并发删改冲突以及旧库无损升级外键等真实的工程联调问题。
5. **落实工程化交付标准**：输出可直接导入 Apifox 的 OpenAPI 3.0.3 规范与 Postman 验收集合，编写可复现的本地部署文档和 SQL 性能对比方案，养成规范的 Git 分支协作与单元测试习惯。

### 3. 小组分工与个人职责边界

整个项目采用单仓库（Monorepo）多模块方式协作，四个业务与平台模块均放在 `modules/` 目录下，最终由 `cms-app` 统一打包为 `cms.war`。各成员分工如下：

- **成员 A（`modules/identity`）**：负责账号注册、登录、退出、会话维护、角色分配及基于 Spring AOP 的 RBAC 权限校验，提供 `CurrentUserProvider` 的真实会话实现。
- **成员 B（`modules/taxonomy`）**：负责多级内容分类的增删改、排序、启停和树形查询，处理循环父级校验与分类引用约束。
- **成员 C（`modules/content`）**：负责文章草稿管理、提交审核、通过/退回、批量发布、下架、多条件分页搜索以及读者端按实验室类别的可见性过滤。
- **成员 D（我，`modules/platform` + `cms-app` + `docs/` + `db/migration/`）**：
  1. 搭建 Maven 父工程 `cms-parent` 与子模块脚手架，确定依赖 BOM 和编译基线；
  2. 编写全注解 SSM 装配类（`CmsInitializer`、`PersistenceConfig`、`WebConfig`），配置 HikariCP、MyBatis-Plus 分页插件及 UTC 时间自动填充；
  3. 设计公共接口契约（`ApiResponse`、`PageQuery`、`PageResult`、`ApiException`、`ApiExceptionHandler`）及身份解耦接口（`CurrentUser`、`CurrentUserProvider`）；
  4. 设计并实现操作审计表 `cms_operation_log`、审计服务 `AuditService` 及审计查询接口 `GET /api/audit/logs`；
  5. 提供服务存活与数据库就绪健康检查接口（`/api/health`、`/api/health/db`）；
  6. 编写 OpenAPI 接口定义、Postman 验收集合、部署说明及文章列表 SQL 性能对比方法文档；
  7. 牵头四模块集成联调（PR #5 `integration/four-modules`），解决跨模块装配、并发外键约束识别和旧库迁移脚本问题。

下面的思维导图梳理了我负责的模块 D 全部工作内容与交付物结构：

```mermaid
flowchart LR
    Root["模块 D：审计与集成<br/>(成员 D / akkamoonly)"]

    Root --> P1["1. 工程骨架与 SSM 装配"]
    P1 --> P1a["Maven 多模块父工程 pom.xml<br/>Spring 6.2.18 + MP 3.5.16 BOM"]
    P1 --> P1b["零 XML 启动 CmsInitializer<br/>UTF-8 Filter + 双容器分离"]
    P1 --> P1c["PersistenceConfig 持久层配置<br/>HikariCP + UTC 时区 + 分页插件"]
    P1 --> P1d["WebConfig Web 层配置<br/>Jackson ISO 时间 + AOP 代理"]

    Root --> P2["2. 公共契约与异常处理"]
    P2 --> P2a["统一响应 ApiResponse & ApiException"]
    P2 --> P2b["分页模型 PageQuery & PageResult"]
    P2 --> P2c["全局异常 ApiExceptionHandler<br/>6类异常归一 + 字段名解析 + 脱敏"]
    P2 --> P2d["会话解耦 CurrentUserProvider<br/>ObjectProvider 延迟获取"]

    Root --> P3["3. 操作审计子系统"]
    P3 --> P3a["数据表 cms_operation_log<br/>TIMESTAMP(6) + 4 组复合索引"]
    P3 --> P3b["AuditService 事务传播控制<br/>MANDATORY 成功 / REQUIRES_NEW 失败"]
    P3 --> P3c["AuditFilter 严格 UTC 解析<br/>无符号4位年 + 1~6位小数秒 + [from,to)"]
    P3 --> P3d["AuditController 鉴权分页查询<br/>校验 audit.read 权限"]

    Root --> P4["4. 健康探针与交付文档"]
    P4 --> P4a["HealthController<br/>/api/health 存活 + /api/health/db 就绪"]
    P4 --> P4b["Apifox OpenAPI 3.0.3 & Postman 集合"]
    P4 --> P4c["deploy.md 部署指南 & performance.md"]

    Root --> P5["5. 四模块集成联调 (PR #5)"]
    P5 --> P5a["权限对齐与 CategoryArticleReference 装配"]
    P5 --> P5b["文章 CAS 更新删除 & 外键精准识别"]
    P5 --> P5c["旧库幂等迁移存储过程<br/>001-add-article-category-fk.sql"]
    P5 --> P5d["测试隔离清理与全量验证"]
```

---

## 二、系统总体架构与技术栈选型

### 1. 技术栈版本对比与升级决策

在动手写代码之前，我先核对了实验二 EMP 参考工程的依赖配置和本机实验环境。实验二采用的是 JDK 11、Spring 5.3、Tomcat 9 与 `javax.servlet` 体系；而当前课程设计所在机器安装的是 JDK 21、Maven 3.9.9、Tomcat 10.1.55 和 MySQL 8.0.44。考虑到 Tomcat 10 及以上版本已经全面切换至 Jakarta EE 规范，如果强行沿用 Spring 5.3，在 Tomcat 10.1 上部署 WAR 包会出现 `NoClassDefFoundError: javax/servlet/ServletContext` 的兼容性报错。

因此，我在搭建公共基线时决定把框架栈整体升级到 Spring 6.2 路线，同时将 Maven 编译目标锁定为 Java 17（`maven.compiler.release=17`），既保证能用上 Java `record`、文本块（Text Blocks）、`var` 和模式匹配等现代语法，又不会强迫组员必须安装 JDK 21 才能编译。核心技术选型对比如下表所示：

| 技术维度 | 实验二 EMP 参考基线 | 本课程设计公共基线 | 选型原因与工程考量 |
| --- | --- | --- | --- |
| **JDK / 编译目标** | JDK 11 | JDK 17+（构建目标 Java 17） | Spring 6 最低要求 JDK 17；支持 `record` 简化不可变 DTO/VO 定义 |
| **Web 容器与 Servlet** | Tomcat 9 / `javax.servlet` | Tomcat 10.1.55 / `jakarta.servlet-api` 6.0.0 | 与本机 Tomcat 10.1 原生匹配，避免 `javax` 到 `jakarta` 的迁移冲突 |
| **核心框架** | Spring Framework 5.3 | Spring Framework 6.2.18（BOM 管理） | 原生支持 Jakarta EE、新式 `HandlerMethodValidationException` 与现代事务管理 |
| **持久层框架** | MyBatis-Plus 3.5.x | MyBatis-Plus 3.5.16 + `mybatis-spring` 3.0.5 | 配合 `mybatis-plus-jsqlparser` 提供物理分页插件与 `MetaObjectHandler` 自动填充 |
| **连接池与驱动** | Druid / MySQL 8.0 | HikariCP 6.3.3 + `mysql-connector-j` 9.6.0 | HikariCP 轻量、启动快，易于在代码里显式配置超时和 `connectionTimeZone=UTC` |
| **参数校验与序列化** | Hibernate Validator 6 / Jackson | Hibernate Validator 8.0.3.Final / Jackson 2.21.2 | 对应 `jakarta.validation` 3.0.2，引入 `jackson-datatype-jsr310` 处理 `LocalDateTime` |
| **切面与测试** | AspectJ / JUnit | `aspectjweaver` 1.9.25 / JUnit Jupiter 5.13.4 | 支持模块 A 的 `@RequiresPermission` AOP 拦截，JUnit 5 结合 Spring MockMvc 做快速单测 |

### 2. Maven 多模块架构与依赖关系

为了防止四位同学在同一个目录里频繁改同一个文件导致 Git 合并冲突，我在根工程 `pom.xml` 中规划了五模块结构：4 个 JAR 业务/平台模块 + 1 个 WAR 聚合打包模块 `cms-app`。

其中最关键的设计约束是**单向依赖**：
- `modules/platform` 处于最底层，不依赖任何业务模块（A、B、C），只向上层暴露公共 API 类型、分页模型、异常体系、审计服务和 `CurrentUserProvider` 接口；
- `modules/identity`、`modules/taxonomy`、`modules/content` 均依赖 `modules/platform`，从而复用统一的 `ApiResponse`、`ApiException`、`AuditService` 和 `AuditConstants`；
- `cms-app` 处于最顶层，汇总四个子模块以及运行时所需的 HikariCP、MySQL 驱动、Jackson、Hibernate Validator、Tomcat Servlet API（`provided`）等依赖，最终通过 `maven-war-plugin` 打出可直接部署的 `cms-app/target/cms.war`。

整个系统的模块分层与依赖关系如下图所示：

```mermaid
flowchart TD
    Client["客户端 / Apifox / 浏览器"] -->|HTTP / JSON| Tomcat["Tomcat 10.1.55 Servlet 容器"]
    Tomcat --> WAR["cms-app (packaging: war -> cms.war)<br/>CmsInitializer / WebConfig / PersistenceConfig / HealthController"]

    subgraph WebLayer["Web 表现层 (Servlet Context)"]
        WAR --> C_A["模块 A Controllers<br/>Auth / AdminUser"]
        WAR --> C_B["模块 B Controllers<br/>Category / AdminCategory"]
        WAR --> C_C["模块 C Controllers<br/>Article / AdminArticle"]
        WAR --> C_D["模块 D Controllers<br/>AuditController / HealthController"]
        WAR --> Advice["ApiExceptionHandler<br/>(@RestControllerAdvice)"]
    end

    subgraph BizLayer["业务与平台层 (Root Context)"]
        M_A["modules/identity<br/>账号、RBAC、SessionCurrentUserProvider"]
        M_B["modules/taxonomy<br/>多级分类、树校验、CategoryArticleReference"]
        M_C["modules/content<br/>文章状态机、审核、定向可见性、ArticleCategoryUsage"]
        M_D["modules/platform<br/>ApiResponse / PageResult / AuditService / TimestampFillHandler"]

        M_A -->|依赖| M_D
        M_B -->|依赖| M_D
        M_C -->|依赖| M_D
        M_A -. 实现 CurrentUserProvider .-> M_D
        M_C -. 通过 PersistenceConfig 装配 .-> M_B
    end

    C_A --> M_A
    C_B --> M_B
    C_C --> M_C
    C_D --> M_D

    M_A & M_B & M_C & M_D --> MP["MyBatis-Plus 3.5.16 + HikariCP (UTC)"]
    MP --> MySQL[("MySQL 8.0.44<br/>lab_safety_cms")]
```

在实际协作中，这种模块拆分效果非常明显：前三天 A、B、C 三位同学各自在独立分支开发，只要对照我先提交到 `main` 的 `modules/platform` 和 `docs/shared-contract.md` 写代码，几乎没有出现过类路径冲突或公共模型打架的情况。

---

## 三、零 XML 全注解 SSM 装配与运行时基础设施

本工程彻底抛弃了传统的 `web.xml`、`applicationContext.xml` 和 `spring-mvc.xml`，全部使用 Java Config 完成初始化。这部分代码集中在 `cms-app/src/main/java/edu/course/lab/cms/app/` 包下，核心由三个配置类构成。

### 1. Servlet 启动引导与父子容器隔离（`CmsInitializer`）

`CmsInitializer` 继承自 `AbstractAnnotationConfigDispatcherServletInitializer`，利用 Servlet 6.0 的 SPI 机制在 Tomcat 启动时自动完成 `DispatcherServlet` 注册，主要做了三件事：

1. **分离 Root 容器与 Servlet 容器**：`getRootConfigClasses()` 加载 `PersistenceConfig.class`，负责数据源、MyBatis-Plus、事务管理器及各模块 Service/Mapper；`getServletConfigClasses()` 加载 `WebConfig.class`，只负责 Web 层的 Controller 和全局异常处理器。
2. **全路径映射**：`getServletMappings()` 返回 `"/"`，接管所有 REST API 请求。
3. **强制 UTF-8 编码**：`getServletFilters()` 注册了 `new CharacterEncodingFilter("UTF-8", true)`，确保请求和响应的中文内容（比如实验室安全通报标题、中文错误提示）在 Windows 环境下不会出现乱码。

这里有一个在 SSM 整合中非常容易踩的坑——**父子容器重复扫描**。如果 `PersistenceConfig` 直接扫描整个 `edu.course.lab.cms`，它会把 `@RestController` 也扫进父容器；而 `WebConfig` 又扫描一遍，导致 Controller 被实例化两次，事务代理或 AOP 切面行为异常。为此，我做了严格的扫描过滤隔离：

- 在 `PersistenceConfig` 中配置 `excludeFilters`，显式排除 `@Controller` 和 `@ControllerAdvice`（注意 `@RestController` 和 `@RestControllerAdvice` 分别元标注了这两个注解，因此也会被自动排除）；
- 在 `WebConfig` 中将 `useDefaultFilters = false`，并通过 `includeFilters` 仅扫描 `@Controller` 和 `@ControllerAdvice`。

同时，在联调模块 A 的 `@RequiresPermission` AOP 切面时，由于权限注解加在 Controller 方法上，而 AOP 默认只作用于当前容器的 Bean，所以我在 `PersistenceConfig` 和 `WebConfig` 上均开启了 `@EnableAspectJAutoProxy`，并在 `WebConfig` 中指定 `proxyTargetClass = true`（强制使用 CGLIB 代理，避免没有实现接口的 Controller 无法被代理）。

### 2. 数据源、UTC 时区双保险与 MyBatis-Plus 装配（`PersistenceConfig`）

`PersistenceConfig` 是整个持久层的核心装配类。在配置数据库连接和 MyBatis-Plus 时，我重点处理了以下几个工程细节：

1. **环境变量注入凭证，杜绝硬编码密码**：通过 Spring `Environment.getRequiredProperty(...)` 读取 `CMS_DB_URL`、`CMS_DB_USER`、`CMS_DB_PASSWORD`，数据库密码绝不写进仓库里的任何文件。
2. **显式指定 MySQL JDBC 驱动类**：在首次将 WAR 包部署到独立 Tomcat 10.1.55 时，遇到过 HikariCP 启动时报 `No suitable driver` 的问题（具体排查过程见第八章），因此在配置中显式设置了 `config.setDriverClassName("com.mysql.cj.jdbc.Driver")`。
3. **启动容错与超时控制**：设置最大连接池大小为 10，`connectionTimeout` 为 3000ms，最关键的是将 `initializationFailTimeout` 设为 `-1`。这样即使启动 Tomcat 时 MySQL 暂时还没起来或者中途停机，应用本身依然能正常启动，`/api/health` 存活接口返回 200，而 `/api/health/db` 就绪接口能够明确返回 503，方便运维排查而不是直接让整个 WAR 启动崩溃。
4. **全链路 UTC 时区双保险**：这是审计时间查询准确性的根基。因为开发机在东八区（`+08:00`），而数据库时间字段约定存 UTC，一旦 JDBC 驱动、MySQL 会话时区、JVM 本地时区三者不对齐，查出来的时间就会差整整 8 小时。我采取了双重锁定：
   - 驱动层：`config.addDataSourceProperty("connectionTimeZone", "UTC")`;
   - 数据库会话层：`config.setConnectionInitSql("SET time_zone = '+00:00'")`。
5. **MyBatis-Plus 核心插件与映射扫描**：
   - 开启下划线转驼峰（`mapUnderscoreToCamelCase = true`）；
   - 注册 `PaginationInnerInterceptor(DbType.MYSQL)` 并设置 `maxLimit = 100L`，从持久层兜底防止恶意请求一次拉取全表数据；
   - 挂载自定义的 `TimestampFillHandler`，在实体插入和更新时统一使用 `LocalDateTime.now(ZoneOffset.UTC)` 自动填充 `createdAt` 与 `updatedAt`；
   - 使用 `classpath*:mapper/**/*.xml` 扫描四个模块的 XML 映射文件（如果还没写 XML 也不会报错），并通过 `@MapperScan(basePackages = "edu.course.lab.cms", annotationClass = Mapper.class)` 精准扫描带 `@Mapper` 注解的接口。

### 3. Web 层 JSON 时间序列化配置（`WebConfig`）

在 `WebConfig` 中，我实现了 `WebMvcConfigurer.extendMessageConverters(...)`，找到默认的 `MappingJackson2HttpMessageConverter` 并关闭 `SerializationFeature.WRITE_DATES_AS_TIMESTAMPS`。如果不关掉这个开关，Jackson 默认会把 `LocalDateTime` 序列化成 `[2026, 11, 26, 9, 0, 0]` 这种数字数组，前端和 Apifox 验收都很难看懂；关闭后，所有时间字段都会输出为标准的 ISO-8601 字符串（如 `"2026-11-26T09:00:00"`），与 `docs/shared-contract.md` 契约完全一致。

---

## 四、统一接口契约与全局异常处理体系

在多人协作开发 RESTful 后端时，最怕出现“A 模块报错返回 `{error: ...}`，B 模块报错返回字符串，C 模块报错直接抛 500 白页”的情况。因此，我在项目第一天就先在 `modules/platform` 里定好了公共 API 基础设施，并写成《公共接口草案》（`docs/shared-contract.md`）发给组员对齐。

### 1. 统一响应模型与防御性分页模型

1. **统一响应体 `ApiResponse<T>`**：采用 Java 17 `record` 定义：
   ```java
   public record ApiResponse<T>(String code, String message, T data) {
       public static <T> ApiResponse<T> success(T data) {
           return new ApiResponse<>("OK", "成功", data);
       }
       public static <T> ApiResponse<T> failure(String code, String message, T data) {
           return new ApiResponse<>(code, message, data);
       }
   }
   ```
   这里特意将 `code` 设计为稳定可读的大写字符串（如 `"OK"`、`"UNAUTHENTICATED"`、`"FORBIDDEN"`、`"VALIDATION_FAILED"`、`"INVALID_TIME_RANGE"`、`"DB_UNAVAILABLE"`），而不是难以记忆的纯数字业务码，同时严格保留 HTTP 原生状态码（200/400/401/403/500/503）。
2. **统一分页参数与结果**：
   - `PageQuery` 规定 `page` 默认为 1（范围 `1 ~ Integer.MAX_VALUE`），`size` 默认为 20（范围 `1 ~ 100`），通过 Jakarta Bean Validation 的 `@Min` / `@Max` 注解自动约束。
   - `PageResult<T>` 同样使用 `record`（包含 `items`、`page`、`size`、`total`），在紧凑构造器里做了防御性拷贝：`items = items == null ? List.of() : List.copyOf(items)`，保证对外返回的列表永远不为 `null` 且不可被意外篡改。
3. **业务异常 `ApiException`**：封装了 `HttpStatusCode status` 和稳定业务码 `code`，各业务模块在遇到业务规则不满足时（比如无权限、分类不存在、时间范围倒挂），直接 `throw new ApiException(...)`，由全局处理器统一翻译为标准的 JSON 错误响应。

### 2. 全局异常处理器（`ApiExceptionHandler`）深度设计

`ApiExceptionHandler` 标注了 `@RestControllerAdvice`，是整个系统对外的“安全阀门”。在开发和评审过程中，我发现 Spring 6.2 在参数校验失败时会根据参数位置（`@RequestBody`、`@ModelAttribute`、`@RequestParam`、`@PathVariable`）抛出多种不同的异常，如果处理得不够细致，就会漏掉某些分支导致误返 500。最终我把系统异常归纳为六大类统一接管，处理流程如下图所示：

```mermaid
flowchart TD
    Req["Controller 抛出异常"] --> CheckType{"异常类型匹配"}

    CheckType -->|ApiException| H1["返回异常自带 HTTP 状态码<br/>code = exception.code()<br/>message = exception.getMessage()"]
    CheckType -->|BindException / MethodArgumentNotValidException| H2["HTTP 400 / VALIDATION_FAILED<br/>提取 FieldError 列表<br/>绑定失败统一提示'参数格式无效'"]
    CheckType -->|ConstraintViolationException| H3["HTTP 400 / VALIDATION_FAILED<br/>提取 PropertyPath 与违规信息"]
    CheckType -->|MethodArgumentTypeMismatchException| H4["HTTP 400 / VALIDATION_FAILED<br/>提取参数名 + '参数格式无效'"]
    CheckType -->|HttpMessageNotReadableException| H5["HTTP 400 / INVALID_REQUEST_BODY<br/>提示'请求体格式无效'，隐藏 Jackson 内部细节"]
    CheckType -->|其他 Exception| H6{"是否实现 Spring 6 ErrorResponse?"}

    H6 -->|是 & HandlerMethodValidationException & 4xx| H7["HTTP 4xx / VALIDATION_FAILED<br/>调用 resolveParameterName 解析对外参数名"]
    H6 -->|是 & 其他 4xx 如 404/405| H8["保留状态码与响应头<br/>code = HTTP_xxx, message = '请求无效'"]
    H6 -->|否（5xx 或未预期异常）| H9["LOGGER.error 记录完整堆栈<br/>对外返回 HTTP 500 / INTERNAL_ERROR<br/>彻底脱敏，不泄露任何敏感信息"]
```

在实现 `ApiExceptionHandler` 时，有两个细节是我反复打磨过的：

1. **统一对外参数名（`resolveParameterName`）**：在 Spring 6.2 中，直接在 Controller 方法参数上写 `@RequestParam(name = "max_items") @Min(1) int internalLimit` 会触发 `HandlerMethodValidationException`。如果直接取 Java 变量名，返回给前端的错误字段就是 `internalLimit`，和接口文档里的 `max_items` 对不上；而一旦没加 `-parameters` 编译选项，甚至会变成 `arg0`。所以我专门写了 `resolveParameterName(MethodParameter)` 方法，按优先级依次检查 `@RequestParam(name/value)` -> `@PathVariable(name/value)` -> Java 参数名 -> `"arg" + index`，确保无论参数是类型转换失败还是约束校验失败，对外暴露的字段名完全一致。
2. **错误信息严格脱敏**：在 `handleBindingValidation` 中，判断 `fieldError.isBindingFailure()`，如果是类型绑定失败（比如给 `page` 传 `"abc"`），绝不把 Spring 内部一长串 `Failed to convert property value of type 'java.lang.String'...` 返给前端，而是统一替换成简洁的 `"参数格式无效"`；在 `handleOther` 兜底分支中，只在服务端通过 SLF4J 记录异常堆栈，客户端只能看到 `code: "INTERNAL_ERROR", message: "服务器内部错误", data: null`，防止数据库连接串或 SQL 语句泄露。

---

## 五、核心业务：操作审计子系统设计与实现

操作审计是高校实验室安全内容管理系统满足“可追溯、可追责”要求的核心支撑模块。凡涉及账号角色变更、分类启停、文章审核通过/退回、发布、下架等敏感管理动作，都必须留下不可抵赖的审计日志。

### 1. 数据库表结构与复合索引设计

审计日志表定义在 `db/init/001-platform.sql` 中，采用 InnoDB 引擎和 `utf8mb4` 字符集：

```sql
CREATE TABLE IF NOT EXISTS cms_operation_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    actor_id BIGINT NOT NULL,
    action VARCHAR(64) NOT NULL,
    target_type VARCHAR(64) NOT NULL,
    target_id BIGINT NOT NULL,
    result ENUM('SUCCESS', 'FAILURE') NOT NULL,
    occurred_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_operation_log_target (target_type, target_id, occurred_at),
    KEY idx_operation_log_actor (actor_id, occurred_at),
    KEY idx_operation_log_action (action, occurred_at),
    KEY idx_operation_log_time (occurred_at, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

这张表看似只有 7 个字段，但每一处设计都有针对性的考量：

- **操作者 ID 快照而非外键强关联**：`actor_id` 只存操作当时会话中的用户 ID 快照，不建指向 `cms_user` 的级联删除外键，保证后续即使业务账号被禁用、改名或清理，历史审计记录依然完整可查。
- **微秒级精度 `TIMESTAMP(6)`**：高并发或批量发布文章（比如一次批量发布 5 篇文章）会在同一毫秒内连续插入多条审计记录，如果只精确到秒，排序和精确时间切片就会出现混乱；使用 `TIMESTAMP(6)` 配合 `DEFAULT CURRENT_TIMESTAMP(6)` 由数据库在 UTC 会话下统一打戳，既避免了应用服务器时钟漂移，又提供了微秒级分辨能力。
- **四组复合索引覆盖全部查询路径**：
  - `idx_operation_log_target (target_type, target_id, occurred_at)`：支持按某篇文章或某个分类追溯其完整操作历史；
  - `idx_operation_log_actor (actor_id, occurred_at)`：支持审计接口按操作者 + 时间区间筛选；
  - `idx_operation_log_action (action, occurred_at)`：支持按动作类型（如查所有 `PUBLISH` 或 `OFFLINE` 记录）+ 时间区间筛选；
  - `idx_operation_log_time (occurred_at, id)`：与查询语句的 `ORDER BY occurred_at DESC, id DESC` 精准对齐，既消除大表 `filesort`，又能在 `occurred_at` 完全相同时通过主键 `id DESC` 保证分页顺序绝对稳定，不会翻页重复或漏行。

### 2. 模块类结构与身份解耦设计

`modules/platform` 内部审计与公共组件的类关系如下图所示：

```mermaid
classDiagram
    class CurrentUser {
        <<record>>
        +long userId
        +Long labTypeId
        +Set~String~ permissions
    }
    class CurrentUserProvider {
        <<interface>>
        +currentUser() Optional~CurrentUser~
    }
    class AuditConstants {
        <<utility>>
        +ACTION_ASSIGN_ROLE : String
        +ACTION_ENABLE_CATEGORY : String
        +ACTION_DISABLE_CATEGORY : String
        +ACTION_APPROVE : String
        +ACTION_RETURN : String
        +ACTION_PUBLISH : String
        +ACTION_OFFLINE : String
        +TARGET_USER : String
        +TARGET_CATEGORY : String
        +TARGET_ARTICLE : String
    }
    class AuditEntry {
        <<record>>
        +long id
        +long actorId
        +String action
        +String targetType
        +long targetId
        +String result
        +LocalDateTime occurredAt
    }
    class PageQuery {
        -long page = 1
        -long size = 20
    }
    class AuditFilter {
        +UTC_TIMESTAMP_FORMATTER : DateTimeFormatter
        -Long actorId
        -String action
        -LocalDateTime from
        -LocalDateTime to
        +parseUtcTimestamp(String raw)$ LocalDateTime
    }
    class AuditMapper {
        <<interface>>
        +insert(actorId, action, targetType, targetId, result) int
        +find(Page~AuditEntry~, AuditFilter) List~AuditEntry~
    }
    class AuditService {
        -AuditMapper mapper
        +recordSuccess(actorId, action, targetType, targetId) void
        +recordFailure(actorId, action, targetType, targetId) void
        +list(AuditFilter) PageResult~AuditEntry~
    }
    class AuditController {
        -AuditService audit
        -ObjectProvider~CurrentUserProvider~ userProvider
        +initBinder(WebDataBinder) void
        +list(AuditFilter) ApiResponse~PageResult~AuditEntry~~
    }

    PageQuery <|-- AuditFilter
    AuditController --> AuditService
    AuditController --> CurrentUserProvider : ObjectProvider 延迟获取
    CurrentUserProvider ..> CurrentUser
    AuditService --> AuditMapper
    AuditService ..> AuditFilter
    AuditService ..> AuditEntry
    AuditService ..> AuditConstants
```

这里值得提一下 `AuditController` 注入 `CurrentUserProvider` 的方式：我没有直接注入 `CurrentUserProvider` 接口，而是注入了 Spring 的 `ObjectProvider<CurrentUserProvider>`。这是因为在开发前期模块 A 还没合并进 `main` 分支时，容器里还没有 `CurrentUserProvider` 的实现 Bean；用 `ObjectProvider` 配合 `getIfAvailable()`，既能让模块 D 在没有模块 A 时独立启动、部署和跑单测（自动按未登录处理返回 401 `UNAUTHENTICATED`），又能在后期模块 A 的 `SessionCurrentUserProvider` 合并进来后无缝生效，完全不需要修改一行代码。

### 3. 核心难点：成功与失败审计的事务传播机制

审计日志写入最容易犯的逻辑错误是“业务失败回滚了，结果表里却留着一条 `SUCCESS` 日志”，或者“业务失败回滚时，顺带把 `FAILURE` 失败日志也给回滚没了”。

针对这两种截然相反的需求，我在 `AuditService` 中严格区分了两个写入方法，利用 Spring 的两种事务传播级别实现精准控制：

1. **成功日志：`recordSuccess(...)` 使用 `@Transactional(propagation = Propagation.MANDATORY)`**
   - 含义：强制要求调用方当前必须已经处于一个活跃事务中，否则 Spring 直接抛出 `IllegalTransactionStateException`。
   - 效果：成功审计记录与业务变更（例如文章状态改为 `PUBLISHED`、插入审核记录）共享同一个数据库事务。如果后续逻辑出错（比如批量发布时第 3 篇文章的 CAS 更新因并发被改而失败，触发整批回滚），前面已经写入的成功审计记录会跟着一起回滚，绝不会产生“假成功”脏日志。
2. **失败日志：`recordFailure(...)` 使用 `@Transactional(propagation = Propagation.REQUIRES_NEW)`**
   - 含义：无论当前是否存在外层事务，都会挂起外层事务（如果有），新开一个独立的数据库连接与事务，写入 `result = 'FAILURE'` 后立即提交。
   - 效果：即使外层业务事务最终被标记为 `rollbackOnly` 或抛出异常回滚，失败审计记录依然稳稳落盘。同时在接口草案中我也约定了最佳实践：业务方可以在捕获业务异常、主事务回滚后调用 `recordFailure`，这样既保留了原始业务异常的抛出，又能防止主事务长持连接导致死锁。

另外，在写入数据库前，`AuditService.validateRecordArguments(...)` 会强制校验：`actorId > 0`、`targetId > 0`，且 `action` 与 `targetType` 必须严格匹配正则 `[A-Z][A-Z0-9_]{0,63}`，并由 `AuditConstants` 提供全组统一的常量，避免各模块手拼字符串出现 `"publish"`、`"Publish"`、`"PUBLISH"` 混用的低级错误。

两种审计写入的事务交互时序如下：

```mermaid
sequenceDiagram
    autonumber
    participant GW as ArticleCommandGateway (事务外)
    participant Biz as ArticleCommandService (@Transactional)
    participant TxMgr as DataSourceTransactionManager
    participant Audit as AuditService
    participant DB as MySQL (cms_operation_log)

    rect rgb(235, 248, 235)
        Note over Biz,DB: 场景一：正常发布（成功日志同事务提交）
        Biz->>TxMgr: 开启业务事务 TX-1
        Biz->>DB: UPDATE cms_article SET status='PUBLISHED' (TX-1)
        Biz->>Audit: recordSuccess(actorId, PUBLISH, ARTICLE, id)
        Note right of Audit: Propagation.MANDATORY 加入 TX-1
        Audit->>DB: INSERT cms_operation_log (SUCCESS) (TX-1)
        Biz->>TxMgr: 提交 TX-1
        TxMgr-->>DB: 业务变更与成功日志同时 COMMIT
    end

    rect rgb(255, 240, 240)
        Note over GW,DB: 场景二：批量发布中途失败（成功日志回滚，失败日志独立落盘）
        GW->>Biz: publishBatch(user, [id1, id2])
        Biz->>TxMgr: 开启业务事务 TX-2
        Biz->>DB: 第 1 篇 CAS 更新 + recordSuccess (TX-2)
        Biz->>DB: 第 2 篇 CAS 更新返回 0 行（已被并发修改）
        Biz->>TxMgr: 抛出 409 冲突异常，回滚 TX-2
        TxMgr-->>DB: 第 1 篇变更及其 SUCCESS 日志全部 ROLLBACK
        Biz-->>GW: 异常向外传播
        GW->>Audit: recordFailure(actorId, PUBLISH, ARTICLE, id1)
        Note right of Audit: 此时已无外层事务，REQUIRES_NEW 新开 TX-3
        Audit->>DB: INSERT cms_operation_log (FAILURE) (TX-3)
        Audit->>TxMgr: 提交 TX-3（独立持久化）
        GW-->>GW: 重新抛出原业务异常，交给 ApiExceptionHandler
    end
```

### 4. 严格 UTC 时间解析与半开区间 `[from, to)` 查询

审计日志查询接口为 `GET /api/audit/logs`，要求登录且拥有 `audit.read` 权限，支持按 `actorId`、`action`、`from`、`to` 组合筛选并分页。

时间区间查询很容易出现边界重复统计的问题（比如查 11 月 26 日全天和 11 月 27 日全天，如果两端都闭区间，恰好落在 `2026-11-27T00:00:00.000000` 的日志会被算两次）。因此我在 `AuditMapper.find(...)` 中采用了**左闭右开 `[from, to)`** 的 SQL 条件：

```xml
<where>
    <if test="filter.actorId != null">AND actor_id = #{filter.actorId}</if>
    <if test="filter.action != null">AND action = #{filter.action}</if>
    <if test="filter.from != null">AND occurred_at &gt;= #{filter.from}</if>
    <if test="filter.to != null">AND occurred_at &lt; #{filter.to}</if>
</where>
ORDER BY occurred_at DESC, id DESC
```

同时，如果 `from` 和 `to` 同时传入，我在 `AuditController` 和 `AuditService` 中做了双层校验：必须满足 `from.isBefore(to)`，否则当 `from >= to`（包括相等）时，Controller 直接返回 HTTP 400 和错误码 `INVALID_TIME_RANGE`，根本不放行到数据库层。

在时间字符串解析方面，我专门通过 `AuditController` 的 `@InitBinder` 注册了自定义 `PropertyEditorSupport`，调用 `AuditFilter.parseUtcTimestamp(String)`，底层使用严格模式的 `DateTimeFormatter`：

```java
public static final DateTimeFormatter UTC_TIMESTAMP_FORMATTER = new DateTimeFormatterBuilder()
        .appendValue(ChronoField.YEAR, 4, 4, SignStyle.NEVER)
        .appendPattern("-MM-dd'T'HH:mm:ss")
        .optionalStart()
        .appendFraction(ChronoField.NANO_OF_SECOND, 1, 6, true)
        .optionalEnd()
        .toFormatter()
        .withResolverStyle(ResolverStyle.STRICT);
```

这个解析器的严谨程度体现在四个边界上（均已写入单元测试覆盖）：
1. `SignStyle.NEVER` 强制无符号 4 位年份，拒绝 `+10000-01-01T00:00:00`、`-0001-01-01T00:00:00`、`+2026-01-01T00:00:00`；
2. `ResolverStyle.STRICT` 拒绝不存在的日历日期（例如 `2026-02-30T10:00:00`）；
3. 可选 1 至 6 位小数秒以对齐 MySQL `TIMESTAMP(6)`，拒绝 7 位小数秒、孤立小数点（`10:00:00.`）以及重复小数点（`10:00:00.100000.1`）；
4. 不带时区后缀，明确拒绝 `2026-11-26T10:00:00Z` 或 `2026-11-26T08:00:00+08:00`，防止调用方误传本地时间导致查询偏移。

### 5. 健康检查探针（`HealthController`）

为了配合部署验收和故障演练，我在 `cms-app` 中实现了两个免登录健康检查接口：
- `GET /api/health`（存活探针 Liveness）：不访问数据库，直接返回 HTTP 200 `{code: "OK", data: {status: "UP"}}`，用来确认 Tomcat 与 Spring MVC 上下文正常；
- `GET /api/health/db`（就绪探针 Readiness）：调用 `HealthMapper.ping()` 执行 `SELECT 1`，成功返回 200；若捕获 `DataAccessException`，不把底层 JDBC 连接异常直接抛给前端，而是转为 HTTP 503 和 `DB_UNAVAILABLE`。

---

## 六、四模块集成联调与关键工程问题攻坚（PR #5）

模块 D 的工作并不止步于搭好 `platform` 基座。2026 年 11 月 26 日到 29 日，成员 B（PR #2）、成员 A（PR #3）、成员 C（PR #4）陆续把各自模块合并进 `main` 后，我创建了 `integration/four-modules` 分支（最终合并为 PR #5，包含 `d89b580`、`a7229b3`、`e1794ed`、`6591d71` 四个核心提交），对全系统做了深度联调与加固。这部分工作暴露并解决了好几个单模块开发时根本看不出来的跨模块集成隐患。

### 1. 跨模块权限标识对齐与分类引用约束装配

在合并四个模块后，我逐一核对了权限字符串和模块间 SPI 装配，发现了两处断层：

1. **权限标识格式统一**：模块 A、B、C 陆续落地后，发现 `docs/shared-contract.md`、模块 B 的 `AdminCategoryController`/`CategoryAccess` 与模块 A 的 `IdentityPermissions` 中，分类管理权限的命名存在不一致风险。最终全组统一确定：账号、分类和文章权限采用冒号格式（`user:manage`、`category:manage`、`article:create`、`article:submit`、`article:review`、`article:publish`），审计查询保留模块 D 原拼写 `audit.read`，同步修正了初始化脚本 `002-identity.sql`、`IdentityPermissions.java`、分类控制层及测试断言。
2. **分类删除前的文章引用检查装配**：模块 B（`taxonomy`）删除分类前需要检查该分类下是否还有文章，但为了避免 `taxonomy` 反向依赖 `content` 造成循环依赖，模块 B 定义了回调接口 `CategoryArticleReference`，模块 C 提供了实现组件 `ArticleCategoryUsage`。单测时各自用的是桩实现，合到一起时必须由聚合层 `cms-app` 穿针引线。我在 `PersistenceConfig` 中补充了如下 Bean 装配：
   ```java
   @Bean
   public CategoryArticleReference categoryArticleReference(ArticleCategoryUsage usage) {
       return usage::countByCategoryId;
   }
   ```
   这样在运行时，删除被文章引用的分类会被立刻拦截，同时保持了模块间零循环依赖。

### 2. 并发删改防护：文章 CAS 更新删除与外键约束精准识别

在联调“删除分类”与“新建/编辑文章”并发执行的边界场景时，我发现只靠应用层的 `countByCategoryId` 检查是不够的：如果在应用层校验“分类存在”之后、文章 `INSERT`/`UPDATE` 执行之前，另一个管理员把该分类删掉了，就会出现竞态条件（Race Condition），导致数据库里产生指向不存在分类的孤立文章。

为此，我们在联调中实施了“应用层 CAS + 数据库外键兜底 + 精确异常翻译”的三重防线：

1. **文章更新与删除补齐 CAS 条件**：修改 `ArticleMapper.java`、`ArticleMapper.xml` 和 `ArticleCommandService.java`，让文章的草稿编辑与逻辑删除同样带上原状态条件校验（Compare-And-Swap），防止作者正在编辑草稿的同时该稿件被其他请求改变状态导致覆盖丢失。
2. **数据库级外键兜底**：在 `db/init/003-content.sql` 中为 `cms_article.category_id` 正式加上指向 `cms_category(id)` 的外键约束，固定命名为 `fk_article_category`，规则为 `ON DELETE RESTRICT ON UPDATE RESTRICT`（禁止级联删除，彻底封死并发删除分类产生孤立文章的漏洞）。
3. **异常精准识别与语义转换**：当并发场景下触发外键违约时，MySQL 会抛出 `DataIntegrityViolationException`。为了把“分类外键失败”精准翻译成友好的 `HTTP 400 CATEGORY_NOT_FOUND`（而不把其他字段的约束报错误判成分类不存在），我在 `ArticleCommandService` 中实现了针对固定约束名 `fk_article_category` 的大小写无关精确正则匹配（避免子串误匹配，也兼容 MySQL 在不同大小写敏感配置下的报错信息），并在 `ArticleMySqlTest` 中补充了显式 `REPEATABLE READ` 事务隔离级别下的并发验证测试。

### 3. 旧库无损升级：幂等且防御性拉满的迁移存储过程

加完新库外键后，马上遇到一个很现实的问题：组员本地或者之前已经按老版本 `003-content.sql` 建好的数据库，重跑 `CREATE TABLE IF NOT EXISTS` 是不会给已有表追加外键的。如果直接丢一条裸的 `ALTER TABLE cms_article ADD CONSTRAINT ...` 让大家跑，重复执行会报错，遇到库里有历史脏数据或手动建过的同名/异名外键更是会直接把库搞乱。

因此，我专门编写了独立、可重复执行的升级脚本 `db/migration/001-add-article-category-fk.sql`，利用临时存储过程 `sp_migrate_article_category_fk()` 配合 `information_schema` 元数据字典做了五步严格防线。它的执行决策流程如下：

```mermaid
flowchart TD
    Start["执行 001-add-article-category-fk.sql"] --> S1{"检查 cms_article 和<br/>cms_category 表是否存在"}
    S1 -->|缺失| Abort1["SIGNAL 45000 中止<br/>提示缺少基础表"]
    S1 -->|均存在| S2{"检查 KEY_COLUMN_USAGE<br/>是否存在涉及 category_id 的异名外键?"}

    S2 -->|存在| Abort2["输出冲突外键元数据与人工修复指引<br/>SIGNAL 45000 中止<br/>(绝不自动删未知约束)"]
    S2 -->|不存在| S3{"检查是否存在同名约束<br/>LOWER(name)='fk_article_category'?"}

    S3 -->|存在| S3a{"严格核对：FOREIGN KEY + 单列 category_id<br/>+ 同库 DATABASE() + 目标 cms_category(id)<br/>+ RESTRICT/NO ACTION?"}
    S3a -->|定义不符| Abort3["输出当前约束元数据<br/>SIGNAL 45000 中止"]
    S3a -->|定义完全合法| MarkValid["标记 v_has_valid_fk = 1"]
    S3 -->|不存在| S4

    MarkValid --> S4{"全量孤立引用检查<br/>(含 deleted=0 与 deleted=1 软删除行)<br/>LEFT JOIN cms_category WHERE c.id IS NULL"}
    S4 -->|孤立行数 > 0| Abort4["输出孤立数量与诊断 SQL<br/>SIGNAL 45000 中止<br/>(不改动数据与外键)"]
    S4 -->|孤立行数 = 0| S5{"v_has_valid_fk == 1 ?"}

    S5 -->|是| Skip["输出安全跳过提示<br/>LEAVE proc (幂等成功)"]
    S5 -->|否| Alter["ALTER TABLE cms_article ADD CONSTRAINT fk_article_category<br/>FOREIGN KEY (category_id) REFERENCES cms_category(id)<br/>ON DELETE RESTRICT ON UPDATE RESTRICT"]
    Alter --> Done["输出外键添加成功<br/>清理临时存储过程"]
```

写这个迁移脚本的过程中，我和代码审查反复推敲了三次（对应提交 `a7229b3`、`e1794ed`、`6591d71`），最终堵住了三个非常隐蔽的漏洞：
1. **跨库外键伪装**：最初只查了 `REFERENCED_TABLE_NAME = 'cms_category'`，没限定 `REFERENCED_TABLE_SCHEMA = DATABASE()`，如果旧库里有人误建了一个指向其他 schema 下 `cms_category` 的外键就会被误判合法；加上同库校验后彻底堵住。
2. **软删除文章的孤立引用**：软删除行（`deleted = 1`）在物理表里依然受 MySQL 外键约束限制，而且如果以前有人临时关掉 `FOREIGN_KEY_CHECKS` 导入过坏数据，即便库里已经存在 `fk_article_category` 也可能残留孤立行。所以在 `6591d71` 中把全量孤立引用检查提前到了“安全跳过”分支之前，只要库里有孤立行，哪怕外键已存在也会报警中止并给出定位 SQL。
3. **大小写不敏感匹配**：在 Windows 下 MySQL 的表名/约束名大小写行为与 Linux 不同，统一用 `LOWER(CONSTRAINT_NAME) = 'fk_article_category'` 进行核对，确保跨平台行为一致。

---

## 七、测试验证、部署实测与性能对比方案

### 1. 模块 D 自动化测试矩阵（18 项全通过）

在 `cms-app/src/test/java/edu/course/lab/cms/app/` 目录下，我围绕公共契约、审计事务、UTC 时间解析、健康探针和全局异常处理编写了 5 个测试类，共 18 个测试用例。2026-11-26 在 JDK 21（编译目标 17）、Maven 3.9.9 与隔离 MySQL 8.0.44 环境下执行 `mvn clean verify` 全部通过（开启 `CMS_VERIFY_MYSQL=true` 运行真实数据库测试）：

| 测试类 | 用例数 | 核心验证场景 | 验证结果 |
| --- | :---: | --- | :---: |
| `ApiExceptionHandlerTest` | 6 | 畸形 JSON 返 `INVALID_REQUEST_BODY` 且隐藏 `JsonParseException`；路径变量类型不匹配；`@ModelAttribute` 绑定失败；方法参数约束与类型不匹配字段名一致；`@RequestParam`/`@PathVariable` 显式别名优先于 Java 变量名；未预期异常返 `INTERNAL_ERROR` 并隐藏敏感信息（如 `secret-db-password`） | 6/6 通过 |
| `AuditControllerTest` | 5 | 缺少 `CurrentUserProvider` Bean 返 401；匿名会话返 401；无 `audit.read` 权限返 403；合法用户按无小数秒及 1~6 位小数秒精确解析 UTC 边界并返回分页；拦截非法 `page`/`size`/`actorId`/`action`、8 种非法时间戳格式（含 `+10000` 年、负年份、重复小数点、7 位小数秒、`Z`、`+08:00`）及倒挂/相等时间区间（确认未触达 Service） | 5/5 通过 |
| `HealthControllerTest` | 2 | `/api/health` 在数据库异常时仍返 200 `UP`；`/api/health/db` 数据库异常时返 503 `DB_UNAVAILABLE` 且不泄露底层连接信息 | 2/2 通过 |
| `PlatformUnitTest` | 4 | `AuditService` 写入与查询参数边界拦截；`AuditFilter.parseUtcTimestamp` 12 组正反时间用例（含 `2026-02-30` 非法日历日期）；`CurrentUser`/`PageResult` 空集合防御性拷贝；`TimestampFillHandler` UTC 插入与更新自动填充 | 4/4 通过 |
| `AuditMySqlTest` | 1 | **真实 MySQL 集成测试**：`HealthMapper.ping()==1`；无事务调用 `recordSuccess` 抛 `IllegalTransactionStateException`；正常事务内 `APPROVE:SUCCESS` 提交成功；回滚事务内 `PUBLISH:SUCCESS` 随业务回滚而 `PUBLISH:FAILURE` 独立保留；事务外调用 `OFFLINE:FAILURE` 独立落盘；验证 `[from, to)` 闭开边界精确命中与排除；验证 `occurred_at DESC, id DESC` 分页排序；`finally` 精准清理测试数据 | 1/1 通过 |

此外，在 PR #5 四模块联调阶段，我还配合优化了 `CategoryMySqlTest` 和 `ArticleMySqlTest` 的测试清理范围，避免测试结束后误删库中非本轮用例创建的演示数据，并补充了 `ArticleWorkflowTest` 对外键冲突与 CAS 并发场景的覆盖。

### 2. 独立 Tomcat 10.1.55 部署与实机验收记录

执行 `mvn clean verify` 生成 `cms-app/target/cms.war` 后，我按照 `docs/deploy.md` 的步骤将 WAR 包部署到了本机独立的 Tomcat 10.1.55，通过 PowerShell 注入 `CMS_DB_URL`（显式携带 `?connectionTimeZone=UTC`）、`CMS_DB_USER` 和 `CMS_DB_PASSWORD` 启动服务，并进行了端到端 HTTP 实测：

| 验收项目 | 请求方式与路径 | 预期行为 | 实机验证结果 |
| --- | --- | --- | --- |
| HTTP 存活探针 | `GET /cms/api/health` | HTTP 200，`code="OK"`, `status="UP"` | 通过 |
| MySQL 就绪探针（正常） | `GET /cms/api/health/db` | HTTP 200，`code="OK"`, `status="UP"` | 通过 |
| 匿名访问审计日志 | `GET /cms/api/audit/logs` | HTTP 401，`code="UNAUTHENTICATED"` | 通过 |
| 非法页大小校验 | `GET /cms/api/audit/logs?size=101` | HTTP 400，`code="VALIDATION_FAILED"` | 通过 |
| 带时区偏移时间参数校验 | `GET /cms/api/audit/logs?from=2026-11-26T08:00:00+08:00` | HTTP 400，`code="VALIDATION_FAILED"` | 通过 |
| 数据库停机故障降级 | 停止临时 MySQL 后依次请求 `/api/health` 与 `/api/health/db` | 存活仍返 200；就绪返 503 `DB_UNAVAILABLE` | 通过 |

同时，我把公共接口规范导出为标准的 OpenAPI 3.0.3 文件（`docs/apifox.openapi.json`）以及带断言脚本的 Postman 验收集合（`docs/apifox.postman_collection.json`），组员在 Apifox 中一键导入并修改 `baseUrl` 即可直接跑通所有公共接口和异常边界用例。

### 3. 文章列表 SQL 性能对比方法设计（`modules/platform/performance.md`）

课程设计要求对查询性能进行量化对比。由于模块 D 搭建基座时文章模块尚未完成，我先起草了标准化的对照实验方案 `modules/platform/performance.md`，用于后续与成员 C 联合执行：

1. **变量控制**：固定 Git 分支/提交号、MySQL 版本、虚构样本数据量（覆盖不同作者、不同分类、全员通报、定向通报与下架文章）、页大小与过滤参数。
2. **预热与采样**：用同一读者会话和相同筛选条件，在预热后分别对基线版（例如可能存在 N+1 逐行补查作者/分类的实现）与优化版（按页批量查询或联表查询）各执行 3 次同一页请求。
3. **指标采集**：从 MyBatis 日志中按单次请求边界提取完整 SQL 序列，统计单次请求的 SQL 总条数（含分页 `COUNT`、主查询、关联补全查询），并先核对两版返回的文章 ID 顺序、可见范围与 `total` 完全一致，再汇报 SQL 条数下降幅度与执行计划差异。

---

## 八、开发与联调踩坑实录

这部分记录的都是在敲代码、跑测试、部署 Tomcat 时真实遇到的几个棘手问题，解决它们的过程让我对 SSM 底层机制的理解比单纯看教材深刻得多。

### 1. Tomcat 10 部署时找不到 MySQL JDBC 驱动

**现象**：在 JUnit 测试环境里跑 `AuditMySqlTest` 一切正常，但把 `cms.war` 丢进独立 Tomcat 10.1.55 的 `webapps` 目录启动后，访问 `/api/health/db` 却一直报 503，看 Tomcat 后台日志发现 HikariCP 抛出了找不到 `jdbc:mysql://...` 驱动的异常。

**原因排查**：在标准 Java 进程里，`DriverManager` 会通过 SPI 自动加载 `mysql-connector-j`；但在 Tomcat 的多层类加载器（Common ClassLoader vs WebappClassLoader）以及 HikariCP 延迟初始化的组合下，如果不显式指定 `driverClassName`，SPI 自动发现机制有时不会触发，导致驱动类未被注册。

**解决办法**：在 `PersistenceConfig.dataSource(...)` 中显式加上 `config.setDriverClassName("com.mysql.cj.jdbc.Driver")`，重新打包部署到 Tomcat 10.1.55 复测，`/api/health/db` 立刻返回 200 `UP`。

### 2. Spring 6.2 新校验异常导致对外字段名不统一

**现象**：在写 `ApiExceptionHandlerTest` 时，我测试了直接在 Controller 方法参数上写 `@RequestParam(name = "max_items") @Min(1) int internalLimit`。当传入 `max_items=abc` 时触发 `MethodArgumentTypeMismatchException`，返回字段名是 `max_items`；但当传入 `max_items=0` 时，Spring 6.2 抛出了新的 `HandlerMethodValidationException`，原本的处理逻辑取到的是 Java 参数名 `internalLimit`（甚至无调试信息时是 `arg0`），前后不一致。

**解决办法**：在 `ApiExceptionHandler` 中新增 `resolveParameterName(MethodParameter)` 辅助方法，优先读取 `@RequestParam` 和 `@PathVariable` 注解上显式声明的 `name`/`value`，读不到再退回 Java 参数名和索引，并专门补了 `explicitRequestParamAndPathVariableNamesTakePrecedenceOverJavaParameterName` 单元测试把这个问题锁死。

### 3. `DateTimeFormatter` 默认年份与小数秒的隐藏陷阱

**现象**：最开始写审计时间解析用的是简单的 `DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss[.SSSSSS]")`，结果在自测边界值时发现两个坑：一是当传入 `+10000-01-01T00:00:00` 或 `+2026-01-01T00:00:00` 时，某些默认模式会被放行；二是嵌套或重复小数点、1 位小数秒（如 `.1`）与 6 位小数秒（`.123456`）的兼容问题很容易写错模式串。

**解决办法**：改用 `DateTimeFormatterBuilder`，显式使用 `appendValue(ChronoField.YEAR, 4, 4, SignStyle.NEVER)` 锁死无符号 4 位年份，配合 `appendFraction(ChronoField.NANO_OF_SECOND, 1, 6, true)` 和 `ResolverStyle.STRICT`。改完后在提交 `3e72221` 和 `7238550` 中补全了 8 种恶意时间格式用例，全部准确拦截并返回 400 `VALIDATION_FAILED`。

### 4. 外键迁移脚本中“先跳过还是先查孤立行”的顺序漏洞

**现象**：在四模块联调写 `001-add-article-category-fk.sql` 时，初版逻辑是“如果检测到 `fk_article_category` 已经存在且定义合法，就直接 `LEAVE proc` 跳过”。后来复盘时意识到一种极端情况：假如某同学之前为了导测试数据临时执行过 `SET FOREIGN_KEY_CHECKS = 0`，库里虽然挂着 `fk_article_category`，但实际上已经混进了指向不存在分类的软删除文章（`deleted = 1`）。此时脚本如果直接跳过，就会给人一种“数据库引用完全健康”的错觉。

**解决办法**：在提交 `6591d71` 中重构了存储过程执行顺序，把 `LEFT JOIN cms_category ... WHERE c.id IS NULL` 的全量孤立引用检查（包含 `deleted = 0` 和 `deleted = 1`）放到“安全跳过”之前，无论外键是否已存在，只要有孤立数据就一律中止并打印诊断 SQL。

---

## 九、个人 Git 提交与 AI 辅助复核记录

按照课程设计要求，本仓库完整保留了个人 Git 提交历史，并记录了 AI 工具的辅助边界与人工校验过程。

### 1. 个人核心 Git 提交清单（`akkamoonly`）

| 提交哈希 | 日期 | 提交说明 | 涉及范围 |
| --- | --- | --- | --- |
| `3f21cfc` | 2026-11-26 | `[D] Build shared CMS foundation and audit module` | 搭建 5 模块 Maven 工程、`cms-app` 装配、审计表与接口、Apifox 集合及部署文档（36 文件，+1414 行） |
| `34f2435` | 2026-11-26 | `[D] Harden platform error handling, UTC audit boundaries, and API specs` | 强化全局异常处理、引入 `AuditConstants`、加固 UTC 审计边界与 OpenAPI 规范（16 文件，+557 行） |
| `3e72221` | 2026-11-26 | `[D] Fix strict UTC audit timestamp parsing and unify validation field names` | 修复严格 UTC 时间解析与对外校验字段名统一（9 文件，+176 行） |
| `7238550` | 2026-11-26 | `[D] Enforce unsigned 4-digit year in audit timestamp parsing` | 锁定无符号 4 位年份解析并补充边界单测（3 文件，+20 行） |
| `d89b580` | 2026-11-29 | `fix(integration): align category permission, wire reference FK, add article CAS update/delete, fix MySQL test and deploy docs` | 四模块首轮联调：权限对齐、`CategoryArticleReference` 装配、文章 CAS 与外键加固（14 文件，+254 行） |
| `a7229b3` | 2026-11-29 | `fix(integration): add idempotent category FK migration, detect fk_article_category on concurrent delete, narrow test cleanup, sync docs` | 新增旧库外键迁移脚本、并发删除外键识别、收窄测试清理范围（12 文件，+517 行） |
| `e1794ed` | 2026-11-29 | `fix(integration): enforce fixed fk_article_category & same-schema migration guards, exact FK regex matching, explicit REPEATABLE READ test` | 加固同库外键检查、精确正则匹配与 `REPEATABLE READ` 并发测试（6 文件，+171 行） |
| `6591d71` | 2026-11-29 | `fix(integration): match fk_article_category case-insensitively and always check orphans before skipping migration` | 大小写无关外键匹配、安全跳过前强制全量孤立行检查（4 文件，+89 行） |

### 2. AI 辅助与人工复核说明

在本次模块 D 开发过程中，我合理使用了 AI 编程助手（Codex）来辅助搭建多模块脚手架、起草 OpenAPI 规范初稿和生成部分单元测试样板，但所有关键技术决策和交付物都经过了严格的人工核对与实机验证：

1. **基线与依赖人工复核**：手动核对了远程 `main` 分支基线、实验二 EMP 工程的依赖结构以及本机 JDK/Maven/Tomcat/MySQL 版本，排除了 AI 生成旧版 `javax.servlet` 或过时插件版本的隐患。
2. **真机编译与容器实测**：没有停留在“代码看着没问题”，而是坚持在本机跑通 `mvn clean verify`、开启真实 MySQL 跑通事务回滚测试、并且真正把 `cms.war` 丢进独立 Tomcat 10.1.55 做了存活/就绪/停库降级实测，从而抓出了 JDBC 驱动未自动发现的问题。
3. **边界条件人工挑刺**：针对时间解析（正负号年份、多小数点、时区偏移）、参数校验对外字段名、`information_schema` 跨库外键和软删除孤立行等隐蔽缺陷，逐轮人工审查并补充了回归测试。

---

## 十、实验环境搭建与部署操作全过程

前面第七章只列了部署后的验收结果，这一章把从零开始搭环境、建库、打包、部署到验证的完整操作过程记录下来。之所以单独写一章，是因为组内联调时发现，大家卡住的地方往往不在代码，而在环境：有人 JDK 版本不对，有人 MySQL 客户端导入中文乱码，有人 Tomcat 端口被占用。把步骤写清楚，组员照着做就能复现。

### 1. 实验软硬件环境

| 类别 | 名称 | 版本 / 配置 | 说明 |
| --- | --- | --- | --- |
| 操作系统 | Windows | Windows 10/11 64 位 | 命令示例均使用 PowerShell |
| JDK | OpenJDK | 21（编译目标 `release 17`） | 组员装 JDK 17 也能编译 |
| 构建工具 | Apache Maven | 3.9.9 | 根目录执行 `mvn clean verify` |
| Web 容器 | Apache Tomcat | 10.1.55 | 需要 Jakarta Servlet 6.0 |
| 数据库 | MySQL Community Server | 8.0.44 | 字符集 `utf8mb4`，会话时区 UTC |
| 接口测试 | Apifox | 桌面版 | 导入 OpenAPI 与 Postman 集合 |
| 版本控制 | Git + GitHub | — | 仓库 `akkamoonly/java-ssm-cms-course-project` |
| IDE | IntelliJ IDEA / VS Code | — | 任选，项目不依赖 IDE 特定配置 |

### 2. 部署整体流程

```mermaid
flowchart LR
    A["克隆仓库<br/>git clone"] --> B["建库<br/>CREATE DATABASE lab_safety_cms"]
    B --> C["按顺序导入 SQL<br/>001 → 002 → 002 → 003"]
    C --> D{"是旧库吗?"}
    D -->|是| E["执行迁移脚本<br/>001-add-article-category-fk.sql"]
    D -->|否| F["构建<br/>mvn clean verify"]
    E --> F
    F --> G["复制 cms.war<br/>到 Tomcat webapps"]
    G --> H["设置环境变量<br/>CMS_DB_URL / USER / PASSWORD"]
    H --> I["启动 Tomcat<br/>catalina.bat run"]
    I --> J["健康检查<br/>/api/health 与 /api/health/db"]
    J --> K["Apifox 导入集合<br/>跑验收用例"]
```

### 3. 详细操作步骤

**第一步：获取代码。** 从 GitHub 克隆仓库，切到最新的 `main` 分支：

```powershell
git clone https://github.com/akkamoonly/java-ssm-cms-course-project.git
cd java-ssm-cms-course-project
git checkout main
git pull
```

**第二步：初始化数据库。** 用有建库权限的账号登录 MySQL。Windows 下一定要加 `--default-character-set=utf8mb4`，不然导入演示数据时中文会变成问号，这个坑组里有两个人踩过。

```powershell
mysql -u root -p --default-character-set=utf8mb4
```

进入 MySQL 后在仓库根目录依次执行（顺序不能乱，因为 `003-content.sql` 里的外键要求 `cms_category` 已经存在）：

```sql
CREATE DATABASE IF NOT EXISTS lab_safety_cms CHARACTER SET utf8mb4;
USE lab_safety_cms;
SOURCE db/init/001-platform.sql;
SOURCE db/init/002-identity.sql;
SOURCE db/init/002-taxonomy.sql;
SOURCE db/init/003-content.sql;
SOURCE db/init/003-content-demo.sql;
```

> （此处插入截图 10-1：MySQL 客户端执行建表脚本成功，`SHOW TABLES;` 列出 9 张表）

**第三步：创建应用专用账号。** 应用不要直接用 root 连库。新建一个只对 `lab_safety_cms` 有读写权限的账号，例如 `lab_cms`，这样即使配置泄露，影响范围也只限这一个库。

**第四步：编译打包。** 在仓库根目录执行：

```powershell
mvn clean verify
```

Maven 会按 `platform → identity → taxonomy → content → cms-app` 的顺序构建五个模块，并跑完所有单元测试。看到 `BUILD SUCCESS` 后，产物在 `cms-app/target/cms.war`。

> （此处插入截图 10-2：`mvn clean verify` 输出 Reactor Summary，五个模块均为 SUCCESS）

如果要同时跑真实 MySQL 集成测试（`AuditMySqlTest` 等），先在当前终端设置数据库环境变量和 `CMS_VERIFY_MYSQL=true` 再执行，测试会自己清理写入的数据。

**第五步：部署到 Tomcat。** 把 `cms.war` 复制到 `%CATALINA_HOME%\webapps\` 下，然后在**同一个 PowerShell 窗口**里设置环境变量并启动。密码用 `Read-Host -AsSecureString` 输入，不会在屏幕和命令历史里留下明文：

```powershell
$env:CMS_DB_URL = 'jdbc:mysql://127.0.0.1:3306/lab_safety_cms?connectionTimeZone=UTC'
$env:CMS_DB_USER = 'lab_cms'
$secret = Read-Host 'MySQL password' -AsSecureString
$env:CMS_DB_PASSWORD = [Net.NetworkCredential]::new('', $secret).Password
& "$env:CATALINA_HOME\bin\catalina.bat" run
```

> （此处插入截图 10-3：Tomcat 控制台输出 `Deployment of web application archive [cms.war] has finished`）

**第六步：健康检查。** 浏览器或 Apifox 访问以下两个地址：

- `http://localhost:8080/cms/api/health` → 应返回 `{"code":"OK","message":"成功","data":{"status":"UP"}}`
- `http://localhost:8080/cms/api/health/db` → 数据库正常时同上；数据库不可用时返回 HTTP 503

> （此处插入截图 10-4：两个健康检查接口在 Apifox 中的返回结果）

**第七步：Apifox 验收。** 导入 `docs/apifox.openapi.json` 和 `docs/apifox.postman_collection.json`，把集合变量 `baseUrl` 改成 `http://localhost:8080/cms`，运行“正常部署”分组的 4 个用例；再手动停掉 MySQL 服务，运行“停止 MySQL 后单独运行”分组的 2 个用例。

> （此处插入截图 10-5：Apifox 集合运行报告，6 个用例断言全部通过）

### 4. 环境搭建中遇到的问题汇总

| 序号 | 问题现象 | 原因 | 解决办法 |
| :---: | --- | --- | --- |
| 1 | 导入演示数据后中文显示为 `???` | MySQL 客户端默认字符集不是 utf8mb4 | 登录时加 `--default-character-set=utf8mb4` 后重新导入 |
| 2 | 执行 `003-content.sql` 报外键错误 | 先导入了文章表，分类表还不存在 | 严格按 `001 → 002-identity → 002-taxonomy → 003` 的顺序执行 |
| 3 | Tomcat 启动后访问 `/api/health/db` 返回 503 | 环境变量设置在另一个终端窗口，Tomcat 进程读不到 | 在启动 Tomcat 的同一个窗口里设置 `CMS_DB_*` 变量 |
| 4 | WAR 部署后找不到 JDBC 驱动 | Tomcat 类加载器下 SPI 自动发现没生效 | `PersistenceConfig` 显式设置 `driverClassName`（见第八部分第 1 节） |
| 5 | 审计查询的时间与实际相差 8 小时 | JDBC 连接没指定 UTC，按东八区解析 | URL 加 `connectionTimeZone=UTC`，连接池初始化 SQL 设置 `time_zone='+00:00'` |
| 6 | Tomcat 8080 端口被占用 | 本机还开着其他 Web 服务 | 关掉占用进程或改 `conf/server.xml` 端口，同时修改 Apifox 的 `baseUrl` |
| 7 | 旧库重跑 `003-content.sql` 后外键仍然没有 | `CREATE TABLE IF NOT EXISTS` 不会修改已有表 | 执行 `db/migration/001-add-article-category-fk.sql` 迁移脚本 |

---

## 十一、数据库整体设计与 E-R 图

模块 D 虽然只负责一张审计表，但作为集成负责人，我需要理解全系统的表结构，才能写出正确的初始化顺序和迁移脚本。这一章从全局角度整理整个数据库的设计。

### 1. 全系统 E-R 图

系统共 9 张表，分属四个模块：

```mermaid
erDiagram
    lab_type ||--o{ sys_user : "所属实验室类别"
    sys_user ||--o{ sys_user_role : "拥有"
    sys_role ||--o{ sys_user_role : "被分配"
    sys_role ||--o{ sys_role_permission : "包含"
    sys_permission ||--o{ sys_role_permission : "被授予"
    cms_category ||--o{ cms_article : "归档 (fk_article_category)"
    cms_article ||--o{ cms_review_record : "审核记录"
    sys_user ||..o{ cms_article : "作者 author_id (逻辑关联)"
    lab_type ||..o{ cms_article : "定向范围 target_lab_type_id (逻辑关联)"
    sys_user ||..o{ cms_operation_log : "操作者 actor_id (快照)"

    lab_type {
        BIGINT id PK
        VARCHAR code UK
        VARCHAR name
    }
    sys_user {
        BIGINT id PK
        VARCHAR username UK
        VARCHAR password_hash
        VARCHAR nickname
        BIGINT lab_type_id FK
        TINYINT enabled
        TINYINT deleted
    }
    sys_role {
        BIGINT id PK
        VARCHAR code UK
        VARCHAR name
    }
    sys_permission {
        BIGINT id PK
        VARCHAR code UK
        VARCHAR name
    }
    sys_user_role {
        BIGINT user_id PK
        BIGINT role_id PK
    }
    sys_role_permission {
        BIGINT role_id PK
        BIGINT permission_id PK
    }
    cms_category {
        BIGINT id PK
        BIGINT parent_id
        VARCHAR name
        INT sort_order
        TINYINT enabled
    }
    cms_article {
        BIGINT id PK
        VARCHAR title
        MEDIUMTEXT body
        BIGINT author_id
        BIGINT category_id FK
        VARCHAR visibility
        BIGINT target_lab_type_id
        VARCHAR status
        TIMESTAMP published_at
        TINYINT deleted
    }
    cms_review_record {
        BIGINT id PK
        BIGINT article_id
        BIGINT reviewer_id
        VARCHAR result
        VARCHAR reason
    }
    cms_operation_log {
        BIGINT id PK
        BIGINT actor_id
        VARCHAR action
        VARCHAR target_type
        BIGINT target_id
        ENUM result
        TIMESTAMP occurred_at
    }
```

图中实线表示数据库里真正建了外键约束的关系，虚线表示只在应用层维护的逻辑关联。比如 `cms_operation_log.actor_id` 故意不建外键，原因在第五部分第 1 节已经说过：审计记录是“历史快照”，不能因为用户表变动而受影响。

### 2. 各模块表归属与初始化顺序

| 脚本 | 所属模块 | 创建的表 | 依赖 |
| --- | --- | --- | --- |
| `001-platform.sql` | D 审计与集成 | `cms_operation_log` | 无 |
| `002-identity.sql` | A 账号与权限 | `lab_type`、`sys_user`、`sys_role`、`sys_permission`、`sys_user_role`、`sys_role_permission` | 无（与审计表独立） |
| `002-taxonomy.sql` | B 内容分类 | `cms_category` | 无 |
| `003-content.sql` | C 文章与审核 | `cms_article`、`cms_review_record` | `cms_category`（外键） |
| `003-content-demo.sql` | C 演示数据 | —（插入演示稿件和审核记录） | A 的演示账号、B 的分类、上述全部表 |
| `migration/001-add-article-category-fk.sql` | D 集成迁移 | —（为旧库补外键） | `cms_article`、`cms_category` |

脚本编号是我在集成阶段统一定的：数字越小越底层，同一层级的两个 `002` 互不依赖，可以任意先后。这样新同学看文件名就知道该按什么顺序执行。

### 3. 审计表数据字典

| 字段名 | 类型 | 允许空 | 默认值 | 说明 |
| --- | --- | :---: | --- | --- |
| `id` | `BIGINT` | 否 | 自增 | 主键 |
| `actor_id` | `BIGINT` | 否 | — | 操作者用户 ID，取自服务端会话，是快照不是外键 |
| `action` | `VARCHAR(64)` | 否 | — | 动作，取值来自 `AuditConstants`，如 `PUBLISH` |
| `target_type` | `VARCHAR(64)` | 否 | — | 对象类型：`USER` / `CATEGORY` / `ARTICLE` |
| `target_id` | `BIGINT` | 否 | — | 被操作对象的主键 |
| `result` | `ENUM('SUCCESS','FAILURE')` | 否 | — | 操作结果 |
| `occurred_at` | `TIMESTAMP(6)` | 否 | `CURRENT_TIMESTAMP(6)` | 发生时间，UTC，微秒精度，由数据库填写 |

审计动作与对象类型的完整取值：

| 常量名 | 取值 | 对象类型 | 触发场景 | 写入模块 |
| --- | --- | --- | --- | --- |
| `ACTION_ASSIGN_ROLE` | `ASSIGN_ROLE` | `USER` | 管理员给用户分配角色 | A |
| `ACTION_ENABLE_CATEGORY` | `ENABLE_CATEGORY` | `CATEGORY` | 启用分类 | B |
| `ACTION_DISABLE_CATEGORY` | `DISABLE_CATEGORY` | `CATEGORY` | 停用分类 | B |
| `ACTION_APPROVE` | `APPROVE` | `ARTICLE` | 审核员通过稿件 | C |
| `ACTION_RETURN` | `RETURN` | `ARTICLE` | 审核员退回稿件 | C |
| `ACTION_PUBLISH` | `PUBLISH` | `ARTICLE` | 发布、批量发布 | C |
| `ACTION_OFFLINE` | `OFFLINE` | `ARTICLE` | 下架已发布文章 | C |

### 4. 演示数据与权限矩阵

为了让验收场景能直接跑，初始化脚本里放了一套虚构的演示数据。角色与权限的对应关系如下（√ 表示拥有）：

| 权限标识 | 含义 | 读者 READER | 作者 AUTHOR | 审核员 REVIEWER | 管理员 ADMIN |
| --- | --- | :---: | :---: | :---: | :---: |
| `user:manage` | 账号与角色管理 | | | | √ |
| `category:manage` | 分类管理 | | | | √ |
| `article:create` | 新建与编辑文章 | | √ | | |
| `article:submit` | 提交审核 | | √ | | |
| `article:review` | 审核文章 | | | √ | |
| `article:publish` | 发布文章 | | √ | | |
| `audit.read` | 审计查询 | | | | √ |

演示账号共 5 个：`admin`（管理员）、`author`（作者）、`reviewer`（审核员）、`reader_mech`（机电类读者）和 `reader_other`（其他类读者）。口令在库里只存 BCrypt 哈希。实验室类别有“机电类”和“其他类”两种。分类树有三个根节点：“安全制度”“培训指引”“安全通报”，下面挂 6 个子分类，其中“机电类通报”（id = 106）就是验收场景里那篇通报的归档分类。

演示稿件 3001《关于加强数控机床防护与用电检查的通报》带了两条审核记录：第一次被审核员退回，理由是“请补充每日用电检查和指导教师在场要求”；修订后第二次审核通过。这和 README 里的验收场景一一对应，答辩时可以直接拿来演示。

---

## 十二、业务模块审计接入实现与核对

审计模块写好之后，真正有价值的是业务模块有没有按约定接进来、接得对不对。四个模块合并后，我逐个检查了 A、B、C 调用 `AuditService` 的位置，并对照事务传播规则核对了一遍。

### 1. 审计接入点总览

| 模块 | 调用位置 | 审计动作 | 调用方式 | 所在事务 |
| --- | --- | --- | --- | --- |
| A | `UserAdminService.assignRoles` | `ASSIGN_ROLE` | `recordSuccess`，每授予一个角色写一条 | 方法上的 `@Transactional` |
| B | `CategoryService.setEnabled` | `ENABLE_CATEGORY` / `DISABLE_CATEGORY` | `recordSuccess` | 方法上的 `@Transactional` |
| C | `ArticleCommandService.review` | `APPROVE` / `RETURN` | `recordSuccess`，和审核记录插入在同一事务 | 方法上的 `@Transactional` |
| C | `ArticleCommandService.publish` | `PUBLISH` | `recordSuccess` | 方法上的 `@Transactional` |
| C | `ArticleCommandService.offline` | `OFFLINE` | `recordSuccess` | 方法上的 `@Transactional` |
| C | `ArticleCommandGateway.call` | 审核、发布、批量发布、下架 | `recordFailure`，捕获业务异常后写入 | 业务事务之外 |

可以看到三个模块都用了 `AuditConstants` 里的常量，没有一处手写字符串，第四章定公共契约时的约定算是落实了。

### 2. C 模块的“网关”写法分析

C 模块的失败审计写法很值得一说。成员 C 没有在 `ArticleCommandService` 内部 `try-catch`，而是在外面套了一层 `ArticleCommandGateway`，管理端 Controller 调用的是网关：

```java
private <T> T call(long actorId, String action, long targetId, Supplier<T> body) {
    try {
        return body.get();                // 进入带 @Transactional 的业务方法
    } catch (RuntimeException exception) {
        try {
            audit.recordFailure(actorId, action, AuditConstants.TARGET_ARTICLE, targetId);
        } catch (RuntimeException auditException) {
            LOGGER.error("写入失败审计记录失败, action={}, targetId={}", action, targetId, auditException);
        }
        throw exception;                  // 原业务异常继续往外抛
    }
}
```

这种写法有三个好处：

1. **执行 `catch` 时业务事务已经回滚结束**。`body.get()` 调用的是 Spring 代理对象，异常抛出代理时事务就已经回滚了，所以 `recordFailure` 一定是在事务外执行，`REQUIRES_NEW` 会开一个干净的新事务，不存在“挂起外层事务、同时占两个连接”的情况。
2. **审计写失败不会吞掉业务异常**。内层再包一个 `try-catch`，审计本身出问题只记服务端日志，前端看到的仍然是原来的业务错误码（比如 409 状态冲突），不会被审计异常替换成 500。
3. **业务代码保持干净**。`ArticleCommandService` 只关心状态流转和成功审计，失败审计这个横切逻辑集中在一个地方。

这和我在《公共接口草案》里写的“由调用方捕获业务异常，在业务事务结束后调用 `recordFailure`”完全一致，说明组员确实看了契约文档。

### 3. 批量发布中的事务“自调用”问题

核对 `publishBatch` 时我注意到一个 Spring 经典知识点。批量发布的代码是这样的：

```java
@Transactional
public List<ArticleView> publishBatch(CurrentUser user, PublishBatchRequest request) {
    // ……先对所有文章做 assertReadyToPublish 预检查……
    for (Article article : batch) {
        published.add(publish(user, article.getId()));   // 调用本类的 publish()
    }
    return published;
}
```

`publish()` 上也有 `@Transactional`，但这里是 `this.publish()` 自调用，不经过 Spring 代理，所以 `publish()` 上的注解**不生效**。一开始我担心这会导致 `recordSuccess`（`MANDATORY`）报“没有事务”的错，仔细分析后发现没问题：外层 `publishBatch` 已经通过代理开启了事务，自调用的 `publish()` 直接运行在这个事务里，`recordSuccess` 能找到活跃事务。结果正好是我们想要的：整批文章的状态更新和每篇的成功日志都在同一个事务中，任意一篇 CAS 失败，整批连同日志一起回滚。

这个例子让我对“Spring 事务是基于代理实现的”理解深了一层：自调用会让内层方法的事务注解失效，但只要外层有事务，内层代码就照样在事务里运行。如果内层方法需要 `REQUIRES_NEW` 这种独立事务，自调用就会出问题，这时必须像 C 那样把逻辑拆到另一个 Bean（网关）里。

### 4. 核对中发现的不足

核对过程中也发现了几个可以改进的地方，记录如下，留作后续迭代：

| 序号 | 问题 | 影响 | 改进思路 |
| :---: | --- | --- | --- |
| 1 | 批量发布失败时，网关只用第一篇文章 ID 写一条 `FAILURE` | 审计里看不出是哪一篇导致失败 | 失败时按请求中的每个文章 ID 各写一条，或者让业务异常带上出错的 ID |
| 2 | A 的 `assignRoles` 在角色列表为空（清空所有角色）时不写审计 | “收回全部角色”这个敏感操作无法追溯 | 角色集合为空时也写一条 `ASSIGN_ROLE`，或者新增 `REVOKE_ROLE` 动作 |
| 3 | A、B 两个模块只写成功审计，没有失败审计 | 越权或冲突的角色分配、分类启停失败没有记录 | 参照 C 的网关写法，为管理接口统一加一层失败审计 |
| 4 | B 的 `setEnabled` 在状态没变时直接返回，不写审计 | 重复点击“启用”不留记录 | 属于合理的幂等设计，可保持现状，在文档里说明 |

这些问题都不影响验收场景的主流程，但如果系统真正上线，第 1、2 项最好先补上。

---

## 十三、公共接口文档与错误码规范

### 1. 全系统接口一览

集成完成后，系统一共暴露以下接口（路径前缀统一为 `/cms`）。其中模块 D 负责的是最后 3 个，其他接口我在联调时逐一用 Apifox 验证过可达性和统一响应格式。

| 模块 | 方法 | 路径 | 功能 | 权限要求 |
| --- | --- | --- | --- | --- |
| A | POST | `/api/auth/register` | 注册（默认读者角色） | 匿名 |
| A | POST | `/api/auth/login` | 登录，建立服务端会话 | 匿名 |
| A | POST | `/api/auth/logout` | 退出 | 已登录 |
| A | GET | `/api/auth/me` | 当前用户信息 | 已登录 |
| A | GET | `/api/admin/users` | 用户列表 | `user:manage` |
| A | PUT | `/api/admin/users/{userId}/roles` | 分配角色（写审计） | `user:manage` |
| A | PUT | `/api/admin/users/{userId}/lab-type` | 分配实验室类别 | `user:manage` |
| A | GET | `/api/admin/lab-types` | 实验室类别列表 | `user:manage` |
| B | GET | `/api/categories/tree` | 读者端分类树 | 匿名 / 已登录 |
| B | GET | `/api/admin/categories` | 管理端分类列表 | `category:manage` |
| B | POST | `/api/admin/categories` | 新增分类 | `category:manage` |
| B | PUT | `/api/admin/categories/{id}` | 修改分类 | `category:manage` |
| B | PUT | `/api/admin/categories/{id}/enabled` | 启停分类（写审计） | `category:manage` |
| B | PUT | `/api/admin/categories/sort` | 同级排序 | `category:manage` |
| B | DELETE | `/api/admin/categories/{id}` | 删除分类（被引用时拒绝） | `category:manage` |
| C | GET | `/api/articles` | 读者端列表与搜索（按实验室类别过滤） | 已登录 |
| C | GET | `/api/articles/{articleId}` | 读者端详情 | 已登录 |
| C | GET | `/api/admin/articles` | 管理端文章列表 | 文章相关权限 |
| C | GET | `/api/admin/articles/{articleId}` | 管理端文章详情 | 文章相关权限 |
| C | POST | `/api/admin/articles` | 新建草稿 | `article:create` |
| C | PUT | `/api/admin/articles/{articleId}` | 编辑草稿（CAS） | `article:create` |
| C | DELETE | `/api/admin/articles/{articleId}` | 逻辑删除（CAS） | `article:create` |
| C | POST | `/api/admin/articles/{articleId}/submit` | 提交审核 | `article:submit` |
| C | POST | `/api/admin/articles/{articleId}/review` | 通过 / 退回（写审计） | `article:review` |
| C | POST | `/api/admin/articles/{articleId}/publish` | 发布（写审计） | `article:publish` |
| C | POST | `/api/admin/articles/publish-batch` | 批量发布（写审计） | `article:publish` |
| C | POST | `/api/admin/articles/{articleId}/offline` | 下架（写审计） | `article:publish` |
| D | GET | `/api/health` | HTTP 存活检查 | 匿名 |
| D | GET | `/api/health/db` | MySQL 就绪检查 | 匿名 |
| D | GET | `/api/audit/logs` | 审计日志分页查询 | `audit.read` |

### 2. 模块 D 接口详细说明

#### 2.1 HTTP 存活检查

- **请求**：`GET /cms/api/health`，无参数，无需登录。
- **用途**：判断 Tomcat 和 Spring MVC 是否正常运行。故意不访问数据库，保证数据库出问题时它仍然返回 200，便于区分“应用挂了”和“数据库挂了”。
- **成功响应**（HTTP 200）：

```json
{ "code": "OK", "message": "成功", "data": { "status": "UP" } }
```

#### 2.2 MySQL 就绪检查

- **请求**：`GET /cms/api/health/db`，无参数，无需登录。
- **处理逻辑**：通过 `HealthMapper.ping()` 执行 `SELECT 1`，结果为 1 返回成功；捕获到 `DataAccessException` 或结果不对时抛出 503。
- **成功响应**（HTTP 200）：同上。
- **失败响应**（HTTP 503）：

```json
{ "code": "DB_UNAVAILABLE", "message": "数据库暂不可用", "data": null }
```

注意失败响应里没有任何连接地址、账号或异常信息，这些只在服务端日志里能看到。

#### 2.3 审计日志分页查询

- **请求**：`GET /cms/api/audit/logs`，需要登录且拥有 `audit.read` 权限（演示数据中只有管理员有）。
- **请求参数**：

| 参数 | 类型 | 必填 | 默认值 | 约束 | 说明 |
| --- | --- | :---: | --- | --- | --- |
| `page` | 整数 | 否 | 1 | 1 ～ 2147483647 | 页码 |
| `size` | 整数 | 否 | 20 | 1 ～ 100 | 每页条数 |
| `actorId` | 长整数 | 否 | — | 大于 0 | 按操作者筛选 |
| `action` | 字符串 | 否 | — | `[A-Z][A-Z0-9_]{0,63}` | 按动作筛选，如 `PUBLISH` |
| `from` | 字符串 | 否 | — | UTC，`yyyy-MM-dd'T'HH:mm:ss[.SSSSSS]` | 起始时间，包含 |
| `to` | 字符串 | 否 | — | 同上，且必须晚于 `from` | 结束时间，不包含 |

- **请求示例**：查询 2026 年 11 月 26 日（UTC）全天所有发布操作，每页 20 条：

```
GET /cms/api/audit/logs?action=PUBLISH&from=2026-11-26T00:00:00&to=2026-11-27T00:00:00&page=1&size=20
```

- **成功响应**（HTTP 200）：

```json
{
  "code": "OK",
  "message": "成功",
  "data": {
    "items": [
      { "id": 1, "actorId": 2, "action": "PUBLISH", "targetType": "ARTICLE",
        "targetId": 3, "result": "SUCCESS", "occurredAt": "2026-11-26T09:00:00" }
    ],
    "page": 1,
    "size": 20,
    "total": 1
  }
}
```

- **失败响应**：

| HTTP 状态 | code | 触发条件 |
| :---: | --- | --- |
| 400 | `VALIDATION_FAILED` | `page`、`size`、`actorId`、`action` 不合法，或时间格式错误；`data` 中列出出错字段 |
| 400 | `INVALID_TIME_RANGE` | `from` 不早于 `to` |
| 401 | `UNAUTHENTICATED` | 未登录，或身份模块未提供会话 |
| 403 | `FORBIDDEN` | 已登录但没有 `audit.read` 权限 |

参数校验失败时的 `data` 示例：

```json
{
  "code": "VALIDATION_FAILED",
  "message": "参数校验失败",
  "data": [ { "field": "size", "message": "must be less than or equal to 100" } ]
}
```

### 3. 全局错误码规范

下表汇总了平台层定义的通用错误码，各业务模块在此基础上增加自己的业务错误码（比如 C 模块的 `CATEGORY_NOT_FOUND`、`REVIEW_REASON_REQUIRED`、`LAB_TYPE_INVALID`，B 模块的 `CATEGORY_STATE_CONFLICT`）：

| code | HTTP 状态 | 含义 | 产生位置 |
| --- | :---: | --- | --- |
| `OK` | 200 | 成功 | `ApiResponse.success` |
| `VALIDATION_FAILED` | 400 | 参数校验或类型转换失败 | `ApiExceptionHandler`（多种校验异常统一） |
| `INVALID_REQUEST_BODY` | 400 | JSON 请求体无法解析 | `ApiExceptionHandler` |
| `INVALID_TIME_RANGE` | 400 | 审计查询起止时间倒挂或相等 | `AuditController` |
| `UNAUTHENTICATED` | 401 | 未登录 | 各模块会话检查 |
| `FORBIDDEN` | 403 | 无权限 | 各模块权限检查 |
| `HTTP_404` / `HTTP_405` 等 | 4xx | 路径不存在、方法不允许等框架级错误 | `ApiExceptionHandler` 兜底 |
| `INTERNAL_ERROR` | 500 | 未预期异常，已脱敏 | `ApiExceptionHandler` 兜底 |
| `DB_UNAVAILABLE` | 503 | 数据库不可达 | `HealthController` |

定这套规范时我参考了几个原则：HTTP 状态码表达“大类”，字符串 `code` 表达“具体原因”；`code` 一旦发布就不改名，前端可以放心用它做判断；`message` 是给人看的中文提示，可以调整措辞，不能拿来做程序判断。

### 4. Apifox 验收集合用例

`docs/apifox.postman_collection.json` 中的 6 个验收用例都带有自动断言脚本，同时检查 HTTP 状态码和 JSON 里的 `code`：

| 分组 | 用例名称 | 请求 | 断言 |
| --- | --- | --- | --- |
| 正常部署 | HTTP 存活 | `GET {{baseUrl}}/api/health` | 状态 200，`code = OK` |
| 正常部署 | MySQL 就绪 | `GET {{baseUrl}}/api/health/db` | 状态 200，`code = OK` |
| 正常部署 | 匿名审计查询受限 | `GET {{baseUrl}}/api/audit/logs` | 状态 401，`code = UNAUTHENTICATED` |
| 正常部署 | 非法分页参数校验 | `GET {{baseUrl}}/api/audit/logs?size=101` | 状态 400，`code = VALIDATION_FAILED` |
| 停止 MySQL 后单独运行 | 数据库断开时 HTTP 仍存活 | `GET {{baseUrl}}/api/health` | 状态 200，`code = OK` |
| 停止 MySQL 后单独运行 | 数据库断开时返回 503 | `GET {{baseUrl}}/api/health/db` | 状态 503，`code = DB_UNAVAILABLE` |

把“停库”用例单独分组，是因为它需要手动停掉数据库，不能和正常用例一起自动跑，否则会把其他组员正在用的测试库也影响了。

---

## 十四、测试用例详细设计

第七章给出的是按测试类汇总的结果，这一章按软件测试课上学的等价类划分和边界值分析方法，把模块 D 的关键测试用例逐条列出来。

### 1. 测试设计思路

模块 D 的测试分三层：

```mermaid
flowchart TD
    T["模块 D 测试体系"] --> U["单元测试<br/>PlatformUnitTest"]
    T --> W["Web 层测试<br/>MockMvc standaloneSetup"]
    T --> I["集成测试<br/>真实 MySQL"]
    T --> M["手工验收<br/>Tomcat + Apifox"]

    U --> U1["参数校验边界"]
    U --> U2["UTC 时间解析"]
    U --> U3["防御性拷贝 / 自动填充"]

    W --> W1["ApiExceptionHandlerTest<br/>6 类异常归一"]
    W --> W2["AuditControllerTest<br/>401 / 403 / 400 / 200"]
    W --> W3["HealthControllerTest<br/>存活与就绪"]

    I --> I1["AuditMySqlTest<br/>事务传播 / 分页 / 区间"]

    M --> M1["6 个 Apifox 用例"]
    M --> M2["停库故障演练"]
```

- **单元测试**不启动 Spring 容器，直接 `new AuditService(null)` 测参数校验，跑得最快。
- **Web 层测试**用 `MockMvcBuilders.standaloneSetup` 只装配被测 Controller 和 `ApiExceptionHandler`，不连数据库。`CurrentUserProvider` 用 lambda 造假，比如 `() -> Optional.of(new CurrentUser(1L, 1L, Set.of("audit.read")))`，想测哪种身份就造哪种。
- **集成测试**通过环境变量 `CMS_VERIFY_MYSQL=true` 开关，平时 `mvn verify` 默认跳过，不会因为组员本机没装 MySQL 就构建失败。

### 2. 时间参数的等价类划分

审计查询的 `from`/`to` 参数是最容易出问题的输入，我先把它的输入空间划分成等价类：

| 编号 | 等价类 | 类型 | 代表值 | 预期 |
| :---: | --- | :---: | --- | --- |
| E1 | 不带小数秒的合法时间 | 有效 | `2026-11-26T10:00:00` | 解析成功 |
| E2 | 带 1 位小数秒 | 有效 | `2026-11-26T10:00:00.1` | 解析为 100 毫秒 |
| E3 | 带 6 位小数秒（微秒） | 有效 | `2026-11-26T10:00:00.123456` | 解析为 123456 微秒 |
| E4 | 年份超过 4 位 | 无效 | `+10000-01-01T00:00:00` | 400 |
| E5 | 负年份 | 无效 | `-0001-01-01T00:00:00` | 400 |
| E6 | 带正号的 4 位年份 | 无效 | `+2026-01-01T00:00:00` | 400 |
| E7 | 小数秒超过 6 位 | 无效 | `2026-11-26T10:00:00.1234567` | 400 |
| E8 | 只有小数点没有数字 | 无效 | `2026-11-26T10:00:00.` | 400 |
| E9 | 出现两个小数点 | 无效 | `2026-11-26T10:00:00.100000.1` | 400 |
| E10 | 带 `Z` 后缀 | 无效 | `2026-11-26T10:00:00Z` | 400 |
| E11 | 带时区偏移 | 无效 | `2026-11-26T08:00:00+08:00` | 400 |
| E12 | 日历上不存在的日期 | 无效 | `2026-02-30T10:00:00` | 400 |

有效等价类 3 个、无效等价类 9 个，全部都有对应的测试用例。其中 E4 ～ E6 是在 `7238550` 这次提交里才补上的，之前的写法会把 `+2026` 这种带符号的年份放过去。

### 3. 分页与区间参数的边界值分析

| 参数 | 下边界外 | 下边界 | 正常值 | 上边界 | 上边界外 |
| --- | --- | --- | --- | --- | --- |
| `page` | 0 → 400 | 1 → 通过 | 2 → 通过 | 2147483647 → 通过 | — |
| `size` | 0 → 400 | 1 → 通过 | 20 → 通过 | 100 → 通过 | 101 → 400 |
| `actorId` | 0 → 400 | 1 → 通过 | 2 → 通过 | — | — |
| `from` 与 `to` 的关系 | `from > to` → 400 | `from = to` → 400 | `from < to` → 通过 | — | — |
| 日志时间与 `from` | 早于 `from` → 不返回 | 恰好等于 `from` → **返回** | — | — | — |
| 日志时间与 `to` | — | — | 早于 `to` → 返回 | 恰好等于 `to` → **不返回** | — |

最后两行是 `[from, to)` 半开区间的边界，在 `AuditMySqlTest` 里用真实数据验证过：把某条日志自己的 `occurredAt` 作为 `from` 能查到，作为 `to` 就查不到。

### 4. 详细测试用例表

| 用例编号 | 所属测试类 | 测试目的 | 输入 / 前置条件 | 预期结果 | 实际结果 |
| --- | --- | --- | --- | --- | :---: |
| TC-D-01 | PlatformUnitTest | 拒绝非正数操作者 | `recordSuccess(0, PUBLISH, ARTICLE, 1)` | 抛 `IllegalArgumentException` | 通过 |
| TC-D-02 | PlatformUnitTest | 拒绝非正数对象 ID | `recordFailure(1, PUBLISH, ARTICLE, 0)` | 抛 `IllegalArgumentException` | 通过 |
| TC-D-03 | PlatformUnitTest | 拒绝小写动作 | `action = "publish"` | 抛 `IllegalArgumentException` | 通过 |
| TC-D-04 | PlatformUnitTest | 拒绝小写对象类型 | `targetType = "article"` | 抛 `IllegalArgumentException` | 通过 |
| TC-D-05 | PlatformUnitTest | 查询条件不能为空 | `list(null)` | 抛 `NullPointerException` | 通过 |
| TC-D-06 | PlatformUnitTest | Service 层拒绝相等区间 | `from = to = 12:00` | 抛 `IllegalArgumentException` | 通过 |
| TC-D-07 | PlatformUnitTest | 时间解析等价类 E1 ～ E12 | 见第十四部分第 2 节 | 有效类成功、无效类抛异常 | 通过 |
| TC-D-08 | PlatformUnitTest | 空集合防御 | `new CurrentUser(1, null, null)`、`new PageResult(null, …)` | 权限集合、列表均为空而非 `null` | 通过 |
| TC-D-09 | PlatformUnitTest | UTC 自动填充 | 对带 `@TableField(fill)` 的实体调用 `insertFill` / `updateFill` | `createdAt = updatedAt`，在当前 UTC 时间 ±2 秒内；更新后 `updatedAt` 非空 | 通过 |
| TC-D-10 | ApiExceptionHandlerTest | 畸形 JSON | POST 请求体 `{bad-json` | 400 `INVALID_REQUEST_BODY`，响应不含 `JsonParseException` | 通过 |
| TC-D-11 | ApiExceptionHandlerTest | 路径变量类型错误 | `GET /api/probe/items/not-a-number` | 400 `VALIDATION_FAILED`，字段 `id` | 通过 |
| TC-D-12 | ApiExceptionHandlerTest | 对象绑定失败 | `GET /api/probe/query?page=abc` | 400 `VALIDATION_FAILED`，字段 `page` | 通过 |
| TC-D-13 | ApiExceptionHandlerTest | 约束失败与类型失败字段名一致 | `limit=0` 与 `limit=abc` | 两次都返回字段 `limit` | 通过 |
| TC-D-14 | ApiExceptionHandlerTest | 注解别名优先 | `max_items=0`；路径 `/renamed-path/0` | 字段分别为 `max_items`、`item_id` | 通过 |
| TC-D-15 | ApiExceptionHandlerTest | 未知异常脱敏 | Controller 抛出含 `secret-db-password` 的异常 | 500 `INTERNAL_ERROR`，响应不含该字符串 | 通过 |
| TC-D-16 | AuditControllerTest | 未接入身份模块 | 容器中没有 `CurrentUserProvider` | 401 `UNAUTHENTICATED` | 通过 |
| TC-D-17 | AuditControllerTest | 匿名会话 | Provider 返回 `Optional.empty()` | 401 `UNAUTHENTICATED` | 通过 |
| TC-D-18 | AuditControllerTest | 无审计权限 | 用户权限集合为空 | 403 `FORBIDDEN` | 通过 |
| TC-D-19 | AuditControllerTest | 正常查询 | 拥有 `audit.read`，带全部筛选条件 | 200，`total = 1`，`occurredAt` 为 ISO 字符串，传给 Service 的边界精确 | 通过 |
| TC-D-20 | AuditControllerTest | 小数秒精度透传 | `from=…10:00:00.1`，`to=…10:00:00.123456` | 解析为 100,000,000 和 123,456,000 纳秒 | 通过 |
| TC-D-21 | AuditControllerTest | 非法分页与筛选 | `size=101`、`page=0`、`actorId=0`、`action=publish` | 均为 400 `VALIDATION_FAILED` | 通过 |
| TC-D-22 | AuditControllerTest | 非法时间格式 | E4 ～ E11 分别作为 `from`、`to` | 400，出错字段分别为 `from`、`to` | 通过 |
| TC-D-23 | AuditControllerTest | 区间倒挂与相等 | `from` 晚于或等于 `to` | 400 `INVALID_TIME_RANGE`，且 Service 一次都没被调用 | 通过 |
| TC-D-24 | HealthControllerTest | 存活不依赖数据库 | Mapper 抛连接异常 | `/api/health` 仍返回 200 `UP` | 通过 |
| TC-D-25 | HealthControllerTest | 就绪检查脱敏 | Mapper 抛含 `private connection details` 的异常 | 503 `DB_UNAVAILABLE`，响应不含该字符串 | 通过 |
| TC-D-26 | AuditMySqlTest | 数据库连通 | 真实 MySQL | `ping() = 1` | 通过 |
| TC-D-27 | AuditMySqlTest | `MANDATORY` 无事务报错 | 事务外直接调用 `recordSuccess` | 抛 `IllegalTransactionStateException` | 通过 |
| TC-D-28 | AuditMySqlTest | 成功日志随事务提交 | 事务内 `recordSuccess(APPROVE)` 后提交 | 表中有 `APPROVE:SUCCESS` | 通过 |
| TC-D-29 | AuditMySqlTest | 成功回滚、失败保留 | 事务内先 `recordSuccess(PUBLISH)` 再 `recordFailure(PUBLISH)`，然后 `setRollbackOnly` | 只剩 `PUBLISH:FAILURE`，没有 `PUBLISH:SUCCESS` | 通过 |
| TC-D-30 | AuditMySqlTest | 事务外失败日志 | 事务外调用 `recordFailure(OFFLINE)` | 表中有 `OFFLINE:FAILURE` | 通过 |
| TC-D-31 | AuditMySqlTest | 记录顺序 | 按 `id` 查询本次 `targetId` 的记录 | 依次为 `APPROVE:SUCCESS`、`PUBLISH:FAILURE`、`OFFLINE:FAILURE` | 通过 |
| TC-D-32 | AuditMySqlTest | 区间左闭 | `from` = 该记录时间 | 命中 1 条 | 通过 |
| TC-D-33 | AuditMySqlTest | 区间右开 | `to` = 该记录时间 | 命中 0 条 | 通过 |
| TC-D-34 | AuditMySqlTest | 分页与倒序 | `size = 2`，共 3 条 | 第 1 页 2 条、第 2 页 1 条，`total` 都是 3，`id` 严格递减 | 通过 |
| TC-D-35 | AuditMySqlTest | 测试数据清理 | `finally` 块 | 按随机 `targetId` 只删本次写入的记录 | 通过 |
| TC-D-36 | 手工验收 | 部署后存活 | Tomcat 10.1.55 | 200 | 通过 |
| TC-D-37 | 手工验收 | 部署后就绪 | MySQL 正常运行 | 200 | 通过 |
| TC-D-38 | 手工验收 | 停库降级 | 手动停止 MySQL | 存活 200，就绪 503 | 通过 |

TC-D-29 是整个审计模块最关键的一条：同一个事务里先写成功、再写失败、最后回滚，结果只剩失败那条，一条用例就同时证明了 `MANDATORY` 和 `REQUIRES_NEW` 都按预期工作。TC-D-35 也很重要：测试用 `ThreadLocalRandom` 生成随机的 `targetId`，清理时只删这个 ID 的记录，组员在共享测试库上同时跑测试也不会互相误删数据。

---

## 十五、实验总结与心得体会

做完整个模块 D 和四模块联调，最大的感受是：**业务功能“能跑通”和系统“工程上可靠”之间，其实隔着一整套基础设施和边界细节。**

以前做单人小作业，都是一个项目写到底，报错随便抛，时间直接 `new Date()`，数据库建完表就不管了。这次以四人协作的方式做实验室安全 CMS，而且由我来搭公共基座和牵头联调，逼着我必须从“给别人提供稳定契约”的角度去思考问题——比如怎么用 `ObjectProvider` 解耦还没写完的模块 A，怎么用 `MANDATORY` 和 `REQUIRES_NEW` 保证审计日志既不丢失败记录也不留假成功记录，怎么在不动组员已有数据的前提下写出安全幂等的数据库迁移脚本。这些经验比单纯背框架八股文扎实得多。

当然，目前系统里也还有两处可以继续打磨的地方：
1. **未登录请求与参数校验的执行顺序**：目前 Spring MVC 的 `@Valid` 参数校验在进入 Controller 方法体之前触发，如果一个未登录用户传了非法参数访问 `/api/audit/logs?size=101`，会先返回 400 `VALIDATION_FAILED` 而不是 401 `UNAUTHENTICATED`。如果后续要求所有受保护接口在未登录时一律优先返回 401，可以把登录态检查下沉到 `HandlerInterceptor` 或 Servlet `Filter` 层统一拦截。
2. **全组联调下的实测数据补全**：目前 `modules/platform/performance.md` 已经定好了文章列表 SQL 优化前后的对比方法论，后续结合模块 C 的演示数据跑完基线版与优化版三次采样后，可以把真实的 SQL 次数和执行日志摘录补充进结题总报告里，让性能对比这部分有实打实的数字支撑。
