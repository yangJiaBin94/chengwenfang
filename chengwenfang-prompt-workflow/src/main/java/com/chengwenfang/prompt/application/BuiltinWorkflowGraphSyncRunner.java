package com.chengwenfang.prompt.application;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.chengwenfang.identity.facade.OwnerContext;
import com.chengwenfang.identity.facade.constant.SeedUserIds;
import com.chengwenfang.prompt.domain.entity.WorkflowDefinitionEntity;
import com.chengwenfang.prompt.facade.PromptPackFacade;
import com.chengwenfang.prompt.facade.WorkflowFacade;
import com.chengwenfang.prompt.facade.dto.view.PromptPackView;
import com.chengwenfang.prompt.infrastructure.mapper.WorkflowDefinitionMapper;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 启动时按规范补齐内置工作流节点集（缺 builtin typeKey 则覆盖发布；可多不可少）。
 * <p>按每位已有工作流定义的用户各同步一份，避免仅修种子管理员、其它账号仍持旧图。
 */
@Slf4j
@Component
@Order(70)
@Profile("!bootstrap-seed & !sync-builtin-workflows")
@RequiredArgsConstructor
public class BuiltinWorkflowGraphSyncRunner implements ApplicationRunner {
  /** 工作流门面。 */
  private final WorkflowFacade workflows;
  /** 提示词包门面（解析节点绑定 id）。 */
  private final PromptPackFacade promptPacks;
  /** 工作流定义表（枚举需同步的 owner）。 */
  private final WorkflowDefinitionMapper definitionMapper;
  /** 同步失败时清 workspace_seeded_at，迫使登录门禁重跑种子。 */
  private final JdbcTemplate jdbc;

  /**
   * 同步课程 / 热点成文 / 雷达采集内置图。
   *
   * @param args 启动参数（未使用）
   */
  @Override
  public void run(ApplicationArguments args) {
    for (String ownerUserId : ownersNeedingSync()) {
      OwnerContext.runAs(ownerUserId, () -> {
        try {
          Map<String, String> idsByName = promptPackIdsByName();
          workflows.ensureCourseContentBuiltin(idsByName);
          workflows.ensureHotNewsArticleBuiltin(idsByName);
          workflows.ensureHotNewsRadarCollectBuiltin(idsByName);
          log.info("内置工作流节点集已按规范核对 owner={}", ownerUserId);
        } catch (Exception exception) {
          log.error("内置工作流节点同步失败 owner={}：{}", ownerUserId, exception.getMessage(), exception);
          // 失败封闭：清误标，下次登录走种子页补齐，避免带着缺节点图进业务
          int cleared = jdbc.update(
              "UPDATE users SET workspace_seeded_at=NULL WHERE id=? AND workspace_seeded_at IS NOT NULL",
              ownerUserId);
          if (cleared > 0) {
            log.warn("已清除工作区种子标记以便重播 owner={}", ownerUserId);
          }
        }
      });
    }
  }

  /**
   * 需要核对内置图的用户：种子管理员 + 库内已有工作流定义的 owner。
   *
   * @return 去重后的用户 id
   */
  private Set<String> ownersNeedingSync() {
    Set<String> owners = new LinkedHashSet<>();
    owners.add(SeedUserIds.ADMIN);
    List<WorkflowDefinitionEntity> definitions = definitionMapper.selectList(
        new LambdaQueryWrapper<WorkflowDefinitionEntity>()
            .select(WorkflowDefinitionEntity::getOwnerUserId));
    if (definitions == null) {
      return owners;
    }
    for (WorkflowDefinitionEntity definition : definitions) {
      if (definition != null && StrUtil.isNotBlank(definition.getOwnerUserId())) {
        owners.add(definition.getOwnerUserId().trim());
      }
    }
    return owners;
  }

  /**
   * 按提示词包名称建立 id 索引（同名取先出现者）。
   *
   * @return 名 → id
   */
  private Map<String, String> promptPackIdsByName() {
    List<PromptPackView> all = promptPacks.listPromptPacks();
    Map<String, String> ids = new LinkedHashMap<>();
    if (all == null) {
      return ids;
    }
    for (PromptPackView promptPack : all) {
      if (promptPack == null || StrUtil.isBlank(promptPack.getName()) || StrUtil.isBlank(promptPack.getId())) {
        continue;
      }
      ids.putIfAbsent(promptPack.getName().trim(), promptPack.getId());
    }
    return ids;
  }
}
