package com.chengwenfang.identity.application;

import cn.dev33.satoken.exception.NotWebContextException;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.StrUtil;
import com.chengwenfang.common.BusinessException;
import com.chengwenfang.common.ErrorCodes;
import com.chengwenfang.identity.facade.OwnerContext;
import com.chengwenfang.identity.facade.OwnerScope;
import com.chengwenfang.identity.facade.enums.UserRole;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 用户级数据范围默认实现（鉴权始终开启）。
 */
@Service
@RequiredArgsConstructor
public class OwnerScopeImpl implements OwnerScope {
  private final AuthFacadeImpl authFacade;

  /**
   * {@inheritDoc}
   */
  @Override
  public Optional<String> currentOwnerUserId() {
    String contextOwnerId = OwnerContext.get();
    if (StrUtil.isNotBlank(contextOwnerId)) {
      return Optional.of(contextOwnerId);
    }
    // ApplicationRunner / Job 等非 Web 线程无 HttpServletRequest，禁止调 Sa-Token
    try {
      if (StpUtil.isLogin()) {
        return Optional.of(String.valueOf(StpUtil.getLoginId()));
      }
    } catch (NotWebContextException ignored) {
      return Optional.empty();
    }
    return Optional.empty();
  }

  /**
   * {@inheritDoc}
   * <p>失败封闭：无 OwnerContext 且未登录时抛未登录，不再回落种子管理员。
   */
  @Override
  public String effectiveOwnerUserId() {
    return requireOwnerUserIdForWrite().orElseThrow();
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public boolean currentUserIsAdmin() {
    Optional<String> ownerId = currentOwnerUserId();
    if (ownerId.isEmpty()) {
      return false;
    }
    List<String> roles = authFacade.loadRoleCodes(ownerId.get());
    return roles.stream().anyMatch(UserRole::isAdmin);
  }

  /**
   * {@inheritDoc}
   */
  @Override
  public Optional<String> requireOwnerUserIdForWrite() {
    Optional<String> ownerId = currentOwnerUserId();
    if (ownerId.isEmpty()) {
      throw new BusinessException(ErrorCodes.UNAUTHORIZED, "请先登录", 401);
    }
    return ownerId;
  }

  /**
   * {@inheritDoc}
   * <p>管理员亦不绕过：非本人资源一律拒绝（用户管理走独立权限，不经本方法）。
   * 空白 owner 视为不可访问，不再回落种子管理员。
   */
  @Override
  public void assertCanAccess(String resourceOwnerUserId) {
    Optional<String> currentOwnerId = currentOwnerUserId();
    if (currentOwnerId.isEmpty()) {
      throw new BusinessException(ErrorCodes.UNAUTHORIZED, "请先登录", 401);
    }
    if (StrUtil.isBlank(resourceOwnerUserId)
        || !currentOwnerId.get().equals(resourceOwnerUserId.trim())) {
      throw new BusinessException(ErrorCodes.OWNER_MISMATCH, "无权访问该资源", 403);
    }
  }
}
