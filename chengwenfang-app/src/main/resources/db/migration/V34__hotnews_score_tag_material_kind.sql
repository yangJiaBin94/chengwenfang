-- 选题评分标签类型新增 material_kind（素材形态，对应 details.materialKind）。
-- V1 基线的 CHECK 只允许 source_type / signal，写入 material_kind 会报 ck_htst_type 违反。
-- 先删除旧约束，再按完整类型集合重建。

ALTER TABLE `hotnews_topic_score_tags` DROP CHECK `ck_htst_type`;

ALTER TABLE `hotnews_topic_score_tags`
  ADD CONSTRAINT `ck_htst_type` CHECK (`tag_type` IN ('source_type', 'signal', 'material_kind'));

ALTER TABLE `hotnews_topic_score_tags`
  MODIFY COLUMN `tag_type` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '类型：source_type / signal / material_kind';
