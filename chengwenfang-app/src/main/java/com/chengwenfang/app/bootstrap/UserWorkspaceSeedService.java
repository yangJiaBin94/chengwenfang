package com.chengwenfang.app.bootstrap;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.StrUtil;
import com.chengwenfang.common.BusinessException;
import com.chengwenfang.common.ErrorCodes;
import com.chengwenfang.identity.facade.AuthFacade;
import com.chengwenfang.identity.facade.OwnerContext;
import com.chengwenfang.identity.facade.constant.SeedUserIds;
import com.chengwenfang.identity.facade.constant.WorkspaceSeedSteps;
import com.chengwenfang.identity.facade.dto.view.CurrentUserView;
import com.chengwenfang.identity.facade.enums.WorkspaceSeedStepStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 首次登录工作区种子：为当前用户拷贝提示词包、工作流、演示主题与排版主题。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserWorkspaceSeedService {
  /** 认证门面。 */
  private final AuthFacade authFacade;
  /** 目录种子服务。 */
  private final BuiltinCatalogSeedService catalogSeedService;

  /** 按用户缓存的进度快照。 */
  private final ConcurrentHashMap<String, WorkspaceSeedStatusView> progressByUser =
      new ConcurrentHashMap<>();
  /** 按用户串行执行锁。 */
  private final ConcurrentHashMap<String, Object> userLocks = new ConcurrentHashMap<>();

  /**
   * 查询当前用户工作区种子状态。
   *
   * @return 状态视图
   */
  public WorkspaceSeedStatusView status() {
    CurrentUserView user = requireUser();
    if (user.isWorkspaceSeeded()) {
      // 误标自愈：标记已完成但基线不齐时清标记，继续走补种
      if (isWorkspaceReady(user.getId())) {
        return completedView();
      }
      authFacade.clearWorkspaceSeeded();
    }
    WorkspaceSeedStatusView live = progressByUser.get(user.getId());
    if (live != null) {
      return copyOf(live);
    }
    if (isWorkspaceReady(user.getId())) {
      authFacade.markWorkspaceSeeded();
      return completedView();
    }
    return pendingView();
  }

  /**
   * 执行当前用户工作区种子（幂等）。
   *
   * @return 最终状态
   */
  public WorkspaceSeedStatusView run() {
    CurrentUserView user = requireUser();
    if (user.isWorkspaceSeeded()) {
      if (isWorkspaceReady(user.getId())) {
        return completedView();
      }
      authFacade.clearWorkspaceSeeded();
    }
    Object lock = userLocks.computeIfAbsent(user.getId(), ignored -> new Object());
    synchronized (lock) {
      CurrentUserView refreshed = requireUser();
      if (refreshed.isWorkspaceSeeded()) {
        if (isWorkspaceReady(refreshed.getId())) {
          return completedView();
        }
        authFacade.clearWorkspaceSeeded();
      }
      if (isWorkspaceReady(user.getId())) {
        authFacade.markWorkspaceSeeded();
        progressByUser.remove(user.getId());
        return completedView();
      }
      WorkspaceSeedStatusView existing = progressByUser.get(user.getId());
      if (existing != null && existing.isRunning()) {
        return copyOf(existing);
      }
      WorkspaceSeedStatusView progress = pendingView();
      progress.setRunning(true);
      progressByUser.put(user.getId(), progress);
      String failedStepKey = null;
      try {
        failedStepKey = WorkspaceSeedSteps.PROMPT_PACKS;
        runOwnedStep(progress, WorkspaceSeedSteps.PROMPT_PACKS, user.getId(),
            ignoredSuffix -> catalogSeedService.seedPromptPacksForCurrentOwner());
        failedStepKey = WorkspaceSeedSteps.WORKFLOWS;
        runOwnedStep(progress, WorkspaceSeedSteps.WORKFLOWS, user.getId(),
            ignoredSuffix -> catalogSeedService.seedWorkflowsForCurrentOwner());
        failedStepKey = WorkspaceSeedSteps.COURSE_THEME;
        runOwnedStep(progress, WorkspaceSeedSteps.COURSE_THEME, user.getId(),
            suffix -> catalogSeedService.seedCourseThemeForCurrentOwner(suffix));
        failedStepKey = WorkspaceSeedSteps.HOTNEWS_THEME;
        runOwnedStep(progress, WorkspaceSeedSteps.HOTNEWS_THEME, user.getId(),
            suffix -> catalogSeedService.seedHotNewsThemeForCurrentOwner(suffix));
        failedStepKey = WorkspaceSeedSteps.LAYOUT_THEMES;
        runOwnedStep(progress, WorkspaceSeedSteps.LAYOUT_THEMES, user.getId(),
            ignoredSuffix -> catalogSeedService.seedLayoutThemesForCurrentOwner());
        if (!isWorkspaceReady(user.getId())) {
          throw new IllegalStateException("工作区种子写入后基线仍未齐");
        }
        authFacade.markWorkspaceSeeded();
        progress.setSeeded(true);
        progress.setRunning(false);
        progressByUser.remove(user.getId());
        return copyOf(progress);
      } catch (Exception exception) {
        progress.setRunning(false);
        if (failedStepKey != null) {
          markStep(
              progress,
              failedStepKey,
              WorkspaceSeedStepStatus.FAILED,
              StrUtil.blankToDefault(exception.getMessage(), "初始化失败"));
        }
        log.warn("工作区种子失败 userId={} reason={}", user.getId(), exception.getMessage());
        throw new BusinessException(
            ErrorCodes.WORKSPACE_SEED_FAILED,
            StrUtil.blankToDefault(exception.getMessage(), "工作区初始化失败"),
            500);
      }
    }
  }

  /**
   * 非管理员主题 id/code 后缀：用户 id 去横线后的完整小写串。
   *
   * @param userId 用户主键
   * @return 后缀；管理员返回空串
   */
  static String themeIdSuffixForUser(String userId) {
    if (StrUtil.isBlank(userId) || SeedUserIds.ADMIN.equals(userId)) {
      return "";
    }
    return userId.replace("-", "").toLowerCase();
  }

  /**
   * @param userId 用户主键
   * @return 期望课程主题 id
   */
  static String expectedCourseThemeId(String userId) {
    return withOptionalSuffix(BuiltinCatalogSeedService.COURSE_SEED_THEME_ID, themeIdSuffixForUser(userId));
  }

  /**
   * @param userId 用户主键
   * @return 期望热点主题 id
   */
  static String expectedHotNewsThemeId(String userId) {
    return withOptionalSuffix(BuiltinCatalogSeedService.HOT_NEWS_SEED_THEME_ID, themeIdSuffixForUser(userId));
  }

  private static String withOptionalSuffix(String baseId, String idSuffix) {
    if (StrUtil.isBlank(idSuffix)) {
      return baseId;
    }
    return baseId + "-" + idSuffix;
  }

  /**
   * @param userId 用户 id
   * @return 本人工作区基线是否齐备
   */
  private boolean isWorkspaceReady(String userId) {
    return catalogSeedService.isOwnerWorkspaceReady(
        userId, expectedCourseThemeId(userId), expectedHotNewsThemeId(userId));
  }

  /**
   * 在用户 OwnerContext 下执行一步种子写入。
   *
   * @param progress 进度
   * @param stepKey  步骤键
   * @param userId   用户 id
   * @param seeder   写入动作
   * @throws Exception 写入失败
   */
  private void runOwnedStep(
      WorkspaceSeedStatusView progress,
      String stepKey,
      String userId,
      ThemeSeeder seeder) throws Exception {
    markStep(progress, stepKey, WorkspaceSeedStepStatus.RUNNING, null);
    String suffix = themeIdSuffixForUser(userId);
    Exception[] failure = new Exception[1];
    OwnerContext.runAs(userId, () -> {
      try {
        seeder.seed(suffix);
      } catch (Exception exception) {
        failure[0] = exception;
      }
    });
    if (failure[0] != null) {
      throw failure[0];
    }
    markStep(progress, stepKey, WorkspaceSeedStepStatus.DONE, null);
  }

  /**
   * 按 id 后缀写入一类种子（布局/提示词包可忽略后缀）。
   */
  @FunctionalInterface
  interface ThemeSeeder {
    /**
     * @param idSuffix 主题后缀
     * @throws Exception 写入失败
     */
    void seed(String idSuffix) throws Exception;
  }

  private CurrentUserView requireUser() {
    if (!StpUtil.isLogin()) {
      throw new BusinessException(ErrorCodes.UNAUTHORIZED, "请先登录", 401);
    }
    CurrentUserView user = authFacade.currentUser();
    if (user == null) {
      throw new BusinessException(ErrorCodes.UNAUTHORIZED, "请先登录", 401);
    }
    return user;
  }

  private static WorkspaceSeedStatusView pendingView() {
    return WorkspaceSeedStatusView.builder()
        .seeded(false)
        .running(false)
        .steps(defaultSteps(WorkspaceSeedStepStatus.PENDING))
        .build();
  }

  private static WorkspaceSeedStatusView completedView() {
    return WorkspaceSeedStatusView.builder()
        .seeded(true)
        .running(false)
        .steps(defaultSteps(WorkspaceSeedStepStatus.DONE))
        .build();
  }

  private static List<WorkspaceSeedStepView> defaultSteps(WorkspaceSeedStepStatus status) {
    List<WorkspaceSeedStepView> steps = new ArrayList<>(5);
    steps.add(step(WorkspaceSeedSteps.PROMPT_PACKS, WorkspaceSeedSteps.LABEL_PROMPT_PACKS, status, null));
    steps.add(step(WorkspaceSeedSteps.WORKFLOWS, WorkspaceSeedSteps.LABEL_WORKFLOWS, status, null));
    steps.add(step(WorkspaceSeedSteps.COURSE_THEME, WorkspaceSeedSteps.LABEL_COURSE_THEME, status, null));
    steps.add(step(WorkspaceSeedSteps.HOTNEWS_THEME, WorkspaceSeedSteps.LABEL_HOTNEWS_THEME, status, null));
    steps.add(step(WorkspaceSeedSteps.LAYOUT_THEMES, WorkspaceSeedSteps.LABEL_LAYOUT_THEMES, status, null));
    return steps;
  }

  private static WorkspaceSeedStepView step(
      String key, String label, WorkspaceSeedStepStatus status, String message) {
    return WorkspaceSeedStepView.builder()
        .key(key)
        .label(label)
        .status(status.getValue())
        .message(message)
        .build();
  }

  private void markStep(
      WorkspaceSeedStatusView progress,
      String key,
      WorkspaceSeedStepStatus status,
      String message) {
    for (WorkspaceSeedStepView stepView : progress.getSteps()) {
      if (key.equals(stepView.getKey())) {
        stepView.setStatus(status.getValue());
        stepView.setMessage(message);
        break;
      }
    }
  }

  private static WorkspaceSeedStatusView copyOf(WorkspaceSeedStatusView source) {
    List<WorkspaceSeedStepView> steps = new ArrayList<>();
    if (source.getSteps() != null) {
      for (WorkspaceSeedStepView stepView : source.getSteps()) {
        steps.add(WorkspaceSeedStepView.builder()
            .key(stepView.getKey())
            .label(stepView.getLabel())
            .status(stepView.getStatus())
            .message(stepView.getMessage())
            .build());
      }
    }
    return WorkspaceSeedStatusView.builder()
        .seeded(source.isSeeded())
        .running(source.isRunning())
        .steps(steps)
        .build();
  }
}
