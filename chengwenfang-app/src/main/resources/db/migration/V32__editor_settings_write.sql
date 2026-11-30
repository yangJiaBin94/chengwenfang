-- 每人自管设置：EDITOR 恢复 settings:write（覆盖 V21 删除）
INSERT IGNORE INTO `role_permissions` (`role_code`, `permission_code`)
VALUES ('EDITOR', 'settings:write');
