-- 未配置供应商的默认值切换为设置页推荐的供应商：
--   多模态 AI：DeepSeek flash（可联网搜索）
--   图片 AI：AIHub（gpt-image-2）
--   向量嵌入：智谱 embedding-3
-- 判定「未配置」：没有 API Key，且请求地址仍为初始 OpenAI 默认地址。
-- 已填写密钥或已改过地址的行保持不变，避免覆盖用户自己的配置。

UPDATE `ai_provider_configs`
SET `name` = 'DeepSeek',
    `model` = 'deepseek-flash',
    `base_url` = 'https://api.deepseek.com',
    `updated_at` = CURRENT_TIMESTAMP(3)
WHERE `kind` = 'vision'
  AND (`api_key_ciphertext` IS NULL OR TRIM(`api_key_ciphertext`) = '')
  AND `base_url` = 'https://api.openai.com/v1';

UPDATE `ai_provider_configs`
SET `name` = 'AIHub',
    `base_url` = 'https://aihub.dog',
    `updated_at` = CURRENT_TIMESTAMP(3)
WHERE `kind` = 'image'
  AND (`api_key_ciphertext` IS NULL OR TRIM(`api_key_ciphertext`) = '')
  AND `base_url` = 'https://api.openai.com/v1';

UPDATE `ai_provider_configs`
SET `name` = '智谱',
    `model` = 'embedding-3',
    `base_url` = 'https://open.bigmodel.cn/api/paas/v4',
    `updated_at` = CURRENT_TIMESTAMP(3)
WHERE `kind` = 'embedding'
  AND (`api_key_ciphertext` IS NULL OR TRIM(`api_key_ciphertext`) = '')
  AND `base_url` = 'https://api.openai.com/v1';
