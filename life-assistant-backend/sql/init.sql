CREATE DATABASE IF NOT EXISTS life_assistant
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE life_assistant;

CREATE TABLE IF NOT EXISTS `user` (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    username VARCHAR(32) NOT NULL COMMENT '登录用户名',
    password_hash VARCHAR(100) NOT NULL COMMENT 'BCrypt密码哈希',
    nickname VARCHAR(32) NOT NULL COMMENT '用户昵称',
    mobile VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    email VARCHAR(128) DEFAULT NULL COMMENT '邮箱',
    avatar_url VARCHAR(512) DEFAULT NULL COMMENT '头像URL',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '账号状态：1启用，0禁用',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username),
    KEY idx_user_mobile (mobile),
    KEY idx_user_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';

CREATE TABLE IF NOT EXISTS chat_session (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    title VARCHAR(100) NOT NULL COMMENT '会话标题',
    session_type VARCHAR(32) NOT NULL DEFAULT 'GENERAL' COMMENT '会话类型：GENERAL/RAG/AGENT',
    last_message_at DATETIME DEFAULT NULL COMMENT '最后消息时间',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    PRIMARY KEY (id),
    KEY idx_chat_session_user_update (user_id, update_time),
    KEY idx_chat_session_type (session_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI对话会话表';

CREATE TABLE IF NOT EXISTS chat_message (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    session_id BIGINT UNSIGNED NOT NULL COMMENT '会话ID',
    role VARCHAR(20) NOT NULL COMMENT '消息角色：USER/ASSISTANT/SYSTEM/TOOL',
    content MEDIUMTEXT NOT NULL COMMENT '消息内容',
    model_name VARCHAR(64) DEFAULT NULL COMMENT '模型名称',
    token_count INT DEFAULT NULL COMMENT 'Token使用量预留',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    PRIMARY KEY (id),
    KEY idx_chat_message_session_id (session_id, id),
    KEY idx_chat_message_user_time (user_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI对话消息表';

CREATE TABLE IF NOT EXISTS document (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    original_name VARCHAR(255) NOT NULL COMMENT '原始文件名',
    file_name VARCHAR(255) NOT NULL COMMENT '存储文件名',
    file_path VARCHAR(512) NOT NULL COMMENT '文件存储路径',
    file_type VARCHAR(32) NOT NULL COMMENT '文件类型：PDF/DOCX/TXT',
    file_size BIGINT NOT NULL COMMENT '文件大小字节数',
    parse_status VARCHAR(32) NOT NULL DEFAULT 'UPLOADED' COMMENT '解析状态：UPLOADED/PARSED/FAILED',
    vector_status VARCHAR(32) NOT NULL DEFAULT 'PENDING' COMMENT '向量化状态：PENDING/RUNNING/DONE/FAILED',
    chunk_count INT NOT NULL DEFAULT 0 COMMENT '切片数量',
    summary TEXT DEFAULT NULL COMMENT '文档摘要',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    PRIMARY KEY (id),
    KEY idx_document_user_time (user_id, create_time),
    KEY idx_document_status (parse_status, vector_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='个人知识库文档表';

CREATE TABLE IF NOT EXISTS document_chunk (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    document_id BIGINT UNSIGNED NOT NULL COMMENT '文档ID',
    chunk_index INT NOT NULL COMMENT '切片序号',
    content TEXT NOT NULL COMMENT '切片文本内容',
    content_hash CHAR(64) DEFAULT NULL COMMENT '内容SHA-256哈希',
    token_count INT DEFAULT NULL COMMENT '切片Token数量预留',
    vector_collection VARCHAR(128) DEFAULT NULL COMMENT '向量集合名称',
    vector_point_id VARCHAR(128) DEFAULT NULL COMMENT 'Qdrant Point ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_document_chunk_index (document_id, chunk_index),
    KEY idx_document_chunk_user_doc (user_id, document_id),
    KEY idx_document_chunk_vector (vector_collection, vector_point_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文档切片表';

CREATE TABLE IF NOT EXISTS todo (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    title VARCHAR(100) NOT NULL COMMENT '待办标题',
    description VARCHAR(1000) DEFAULT NULL COMMENT '待办描述',
    due_time DATETIME DEFAULT NULL COMMENT '截止时间',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/DONE/CANCELLED',
    priority TINYINT NOT NULL DEFAULT 3 COMMENT '优先级：1最高，5最低',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    PRIMARY KEY (id),
    KEY idx_todo_user_status_due (user_id, status, due_time),
    KEY idx_todo_user_create (user_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='待办事项表';

CREATE TABLE IF NOT EXISTS calendar_event (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    title VARCHAR(100) NOT NULL COMMENT '日程标题',
    description VARCHAR(1000) DEFAULT NULL COMMENT '日程描述',
    start_time DATETIME NOT NULL COMMENT '开始时间',
    end_time DATETIME NOT NULL COMMENT '结束时间',
    location VARCHAR(128) DEFAULT NULL COMMENT '地点',
    remind_time DATETIME DEFAULT NULL COMMENT '提醒时间',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE/CANCELLED',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    PRIMARY KEY (id),
    KEY idx_calendar_user_start (user_id, start_time),
    KEY idx_calendar_user_status (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='日程表';

CREATE TABLE IF NOT EXISTS bill (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    bill_date DATE NOT NULL COMMENT '账单日期',
    category VARCHAR(32) NOT NULL COMMENT '分类，如餐饮/交通/购物/工资',
    amount DECIMAL(12,2) NOT NULL COMMENT '金额',
    type VARCHAR(20) NOT NULL COMMENT '账单类型：EXPENSE/INCOME',
    merchant VARCHAR(64) DEFAULT NULL COMMENT '商户',
    payment_method VARCHAR(32) DEFAULT NULL COMMENT '支付方式',
    note VARCHAR(500) DEFAULT NULL COMMENT '备注',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    PRIMARY KEY (id),
    KEY idx_bill_user_date (user_id, bill_date),
    KEY idx_bill_user_category (user_id, category),
    KEY idx_bill_user_type_date (user_id, type, bill_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='账单表';

CREATE TABLE IF NOT EXISTS prompt_template (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    template_code VARCHAR(64) NOT NULL COMMENT '模板编码',
    template_name VARCHAR(100) NOT NULL COMMENT '模板名称',
    template_type VARCHAR(32) NOT NULL COMMENT '模板类型：CHAT/RAG/AGENT',
    content TEXT NOT NULL COMMENT 'Prompt模板内容',
    version INT NOT NULL DEFAULT 1 COMMENT '模板版本',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用：1启用，0停用',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_prompt_template_code_version (template_code, version),
    KEY idx_prompt_template_type_enabled (template_type, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Prompt模板表';

CREATE TABLE IF NOT EXISTS model_call_log (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT UNSIGNED DEFAULT NULL COMMENT '用户ID',
    provider VARCHAR(32) NOT NULL COMMENT '模型供应商',
    model_name VARCHAR(64) NOT NULL COMMENT '模型名称',
    call_type VARCHAR(32) NOT NULL COMMENT '调用类型：CHAT/EMBEDDING/RAG/AGENT',
    request_id VARCHAR(128) DEFAULT NULL COMMENT '供应商请求ID',
    prompt_tokens INT DEFAULT NULL COMMENT 'Prompt Token数量',
    completion_tokens INT DEFAULT NULL COMMENT 'Completion Token数量',
    total_tokens INT DEFAULT NULL COMMENT '总Token数量',
    latency_ms INT DEFAULT NULL COMMENT '接口耗时毫秒',
    success TINYINT NOT NULL DEFAULT 1 COMMENT '是否成功：1成功，0失败',
    error_message VARCHAR(1000) DEFAULT NULL COMMENT '错误信息',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    PRIMARY KEY (id),
    KEY idx_model_log_user_time (user_id, create_time),
    KEY idx_model_log_provider_model (provider, model_name),
    KEY idx_model_log_call_type (call_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='模型调用日志表';

CREATE TABLE IF NOT EXISTS agent_task (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    input_text TEXT NOT NULL COMMENT '用户自然语言输入',
    intent VARCHAR(64) NOT NULL COMMENT '识别到的意图',
    tool_name VARCHAR(64) DEFAULT NULL COMMENT '调用工具名称',
    tool_params JSON DEFAULT NULL COMMENT '工具参数',
    tool_result JSON DEFAULT NULL COMMENT '工具执行结果',
    final_answer TEXT DEFAULT NULL COMMENT 'Agent最终回复',
    status VARCHAR(32) NOT NULL DEFAULT 'SUCCESS' COMMENT '执行状态：SUCCESS/FAILED',
    error_message VARCHAR(1000) DEFAULT NULL COMMENT '错误信息',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    PRIMARY KEY (id),
    KEY idx_agent_task_user_time (user_id, create_time),
    KEY idx_agent_task_intent (intent),
    KEY idx_agent_task_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='Agent任务记录表';
