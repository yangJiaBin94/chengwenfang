-- 用户工作区种子是否已初始化（首次登录门禁）
ALTER TABLE users
  ADD COLUMN workspace_seeded_at DATETIME(3) NULL COMMENT '工作区种子初始化完成时间' AFTER last_login_region;
