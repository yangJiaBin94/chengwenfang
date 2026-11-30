package com.chengwenfang.app.bootstrap;

import cn.hutool.core.util.StrUtil;
import com.chengwenfang.identity.facade.OwnerContext;
import com.chengwenfang.identity.facade.constant.SeedUserIds;
import com.chengwenfang.prompt.facade.PromptPackFacade;
import com.chengwenfang.prompt.facade.WorkflowFacade;
import com.chengwenfang.prompt.facade.dto.view.PromptPackView;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 一次性同步内置工作流节点集后退出（profile={@code sync-builtin-workflows}）。
 * <p>按每位已有工作流定义的用户各同步一份；用于已有库缺新节点时补图，不覆盖提示词包正文。
 */
@Slf4j
@Component
@Order(20)
@Profile("sync-builtin-workflows")
@RequiredArgsConstructor
public class BuiltinWorkflowSyncOnceRunner implements ApplicationRunner {
  /** 工作流门面。 */
  private final WorkflowFacade workflows;
  /** 提示词包门面。 */
  private final PromptPackFacade promptPacks;
  /** 枚举需同步的 owner。 */
  private final JdbcTemplate jdbc;
  /** Spring 上下文。 */
  private final ConfigurableApplicationContext context;

  /**
   * 同步三套内置图并退出。
   *
   * @param args 启动参数（未使用）
   */
  @Override
  public void run(ApplicationArguments args) {
    int[] code = {0};
    for (String ownerUserId : ownersNeedingSync()) {
      OwnerContext.runAs(ownerUserId, () -> {
        try {
          Map<String, String> idsByName = promptPackIdsByName();
          workflows.ensureCourseContentBuiltin(idsByName);
          workflows.ensureHotNewsArticleBuiltin(idsByName);
          workflows.ensureHotNewsRadarCollectBuiltin(idsByName);
          log.info("内置工作流节点集同步完成 owner={}", ownerUserId);
        } catch (Exception exception) {
          log.error("内置工作流同步失败 owner={}：{}", ownerUserId, exception.getMessage(), exception);
          code[0] = 1;
        }
      });
    }
    int springCode = SpringApplication.exit(context, () -> code[0]);
    System.exit(springCode);
  }

  /**
   * 需要核对内置图的用户：种子管理员 + 库内已有工作流定义的 owner。
   *
   * @return 去重后的用户 id
   */
  private Set<String> ownersNeedingSync() {
    Set<String> owners = new LinkedHashSet<>();
    owners.add(SeedUserIds.ADMIN);
    List<String> rows = jdbc.queryForList(
        "SELECT DISTINCT owner_user_id FROM workflow_definitions WHERE owner_user_id IS NOT NULL",
        String.class);
    if (rows == null) {
      return owners;
    }
    for (String ownerUserId : rows) {
      if (StrUtil.isNotBlank(ownerUserId)) {
        owners.add(ownerUserId.trim());
      }
    }
    return owners;
  }

  /**
   * 按提示词包名称建立 id 索引。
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
