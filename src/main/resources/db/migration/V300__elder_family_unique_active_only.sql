-- 家属绑定唯一约束只约束“有效”关系：被撤销 / 驳回（is_deleted=1）的历史记录保留备查，
-- 同一家属可以对同一长者重新申请或重新绑定，而不会因旧记录触发唯一键冲突。
-- MySQL 不支持部分索引，用虚拟列：有效行为 1，已删除行为 NULL（唯一索引允许多个 NULL）。
ALTER TABLE elder_family
  ADD COLUMN active_unique TINYINT GENERATED ALWAYS AS (IF(is_deleted = 0, 1, NULL)) VIRTUAL,
  DROP INDEX uk_elder_family,
  ADD UNIQUE KEY uk_elder_family_active (org_id, elder_id, family_user_id, active_unique);
