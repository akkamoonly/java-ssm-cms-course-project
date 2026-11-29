-- 模块 C 演示稿件（虚构数据，仅供答辩联调）
-- 请在 002-identity.sql、002-taxonomy.sql、003-content.sql 之后执行。
-- 对齐 A 的演示作者 author(id=2) 与 B 的分类「机电类通报」(id=106)、实验室类别「机电类」(id=1)。

INSERT INTO cms_article (
    id, title, body, author_id, category_id, visibility, target_lab_type_id,
    status, published_at, deleted, created_at, updated_at
) VALUES (
    3001,
    '关于加强数控机床防护与用电检查的通报',
    '各机电类实验室：\n\n近期检查发现，部分数控机床防护罩未扣到位，个别工位电源插排裸露。为防止机械伤害和触电事故，现通报如下：\n\n一、开机前必须确认防护罩、急停装置完好。\n二、每日检查用电线路，禁止私拉临时线。\n三、实习学生须在指导教师在场时操作设备。\n\n本通报仅向机电类实验室人员发布，请各实验室于本周内完成自查并做好记录。\n\n实验室安全管理办公室',
    2,
    106,
    'LAB_TYPE',
    1,
    'PUBLISHED',
    '2026-11-20 08:00:00',
    0,
    '2026-11-19 09:00:00',
    '2026-11-20 08:00:00'
);

INSERT INTO cms_review_record (id, article_id, reviewer_id, result, reason, created_at) VALUES
    (3001, 3001, 3, 'RETURNED', '请补充每日用电检查和指导教师在场要求。', '2026-11-19 14:00:00'),
    (3002, 3001, 3, 'APPROVED', '修订内容完整，同意发布。', '2026-11-20 07:30:00');
