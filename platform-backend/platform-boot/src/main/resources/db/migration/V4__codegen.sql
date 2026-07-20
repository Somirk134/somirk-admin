CREATE TABLE IF NOT EXISTS gen_table
(
    id             CHAR(36)     NOT NULL PRIMARY KEY,
    table_name     VARCHAR(128) NOT NULL,
    table_comment  VARCHAR(256) NOT NULL DEFAULT '',
    class_name     VARCHAR(128) NOT NULL,
    module_name    VARCHAR(64)  NOT NULL,
    business_name  VARCHAR(64)  NOT NULL,
    function_name  VARCHAR(128) NOT NULL,
    package_name   VARCHAR(256) NOT NULL,
    author         VARCHAR(64)  NOT NULL,
    preset         VARCHAR(24)  NOT NULL DEFAULT 'fullstack',
    form_layout    VARCHAR(24)  NOT NULL DEFAULT 'grid',
    gen_type       VARCHAR(24)  NOT NULL DEFAULT 'crud',
    parent_menu_id VARCHAR(128) NULL,
    gen_path       VARCHAR(256) NULL,
    remark         VARCHAR(512) NULL,
    created_at     DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at     DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    UNIQUE KEY uk_gen_table_name (table_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS gen_column
(
    id             CHAR(36)     NOT NULL PRIMARY KEY,
    table_id       CHAR(36)     NOT NULL,
    column_name    VARCHAR(128) NOT NULL,
    column_comment VARCHAR(256) NOT NULL DEFAULT '',
    column_type    VARCHAR(128) NOT NULL,
    java_type      VARCHAR(64)  NOT NULL,
    java_field     VARCHAR(128) NOT NULL,
    is_pk          TINYINT(1)   NOT NULL DEFAULT 0,
    is_increment   TINYINT(1)   NOT NULL DEFAULT 0,
    is_required    TINYINT(1)   NOT NULL DEFAULT 0,
    is_insert      TINYINT(1)   NOT NULL DEFAULT 1,
    is_edit        TINYINT(1)   NOT NULL DEFAULT 1,
    is_list        TINYINT(1)   NOT NULL DEFAULT 1,
    is_query       TINYINT(1)   NOT NULL DEFAULT 0,
    query_type     VARCHAR(16)  NOT NULL DEFAULT 'EQ',
    html_type      VARCHAR(24)  NOT NULL DEFAULT 'input',
    dict_type      VARCHAR(128) NULL,
    sort           INT          NOT NULL DEFAULT 0,
    CONSTRAINT fk_gen_column_table FOREIGN KEY (table_id) REFERENCES gen_table (id) ON DELETE CASCADE,
    KEY idx_gen_column_table (table_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO sys_permission (id, code, name, type)
VALUES ('0190f6c4-6200-7000-8000-000000000431', 'dev:codegen:view', '代码生成查看', 'MENU'),
       ('0190f6c4-6200-7000-8000-000000000432', 'dev:codegen:import', '代码生成导入', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000433', 'dev:codegen:edit', '代码生成编辑', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000434', 'dev:codegen:remove', '代码生成删除', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000435', 'dev:codegen:preview', '代码生成预览', 'ACTION'),
       ('0190f6c4-6200-7000-8000-000000000436', 'dev:codegen:generate', '代码生成执行', 'ACTION');

INSERT IGNORE INTO sys_role_permission (role_id, permission_id)
SELECT '0190f6c4-6200-7000-8000-000000000401', id
FROM sys_permission
WHERE code LIKE 'dev:codegen:%';

INSERT IGNORE INTO sys_navigation (id, parent_id, name, path, icon, permission, type, sort, visible)
VALUES ('nav-dev', NULL, '开发工具', NULL, 'HammerOutline', NULL, 'DIR', 90, 1),
       ('nav-codegen', 'nav-dev', '代码生成', '/tool/gen', 'CodeSlashOutline', 'dev:codegen:view', 'ROUTE', 91, 1);
