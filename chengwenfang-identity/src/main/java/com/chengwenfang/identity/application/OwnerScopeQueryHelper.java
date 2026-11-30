package com.chengwenfang.identity.application;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.chengwenfang.identity.facade.OwnerScope;

/**
 * 列表查询按所属用户过滤的通用助手（fail-closed）。
 * <p>任何角色（含管理员）均仅可见本人数据；管理员特权仅在用户管理接口。
 */
public final class OwnerScopeQueryHelper {

  private OwnerScopeQueryHelper() {}

  /**
   * 按 owner 列等值过滤为当前用户；无法解析用户时 {@code 1 = 0}。
   *
   * @param query       MyBatis 查询
   * @param ownerScope  数据范围
   * @param ownerColumn 实体 owner 列
   * @param <T>         实体类型
   */
  public static <T> void applyOwnerEquals(
      LambdaQueryWrapper<T> query, OwnerScope ownerScope, SFunction<T, ?> ownerColumn) {
    String ownerId = ownerScope.currentOwnerUserId().orElse(null);
    if (StrUtil.isBlank(ownerId)) {
      query.apply("1 = 0");
      return;
    }
    query.eq(ownerColumn, ownerId);
  }

  /**
   * 提示词包列表：仅本人（每人已有完整种子副本，不再共享 locked / 种子管理员包）。
   *
   * @param query        查询
   * @param ownerScope   数据范围
   * @param ownerColumn  owner 列
   * @param lockedColumn 保留参数以兼容调用方，不再参与过滤
   * @param <T>          实体类型
   */
  public static <T> void applyOwnerOrLocked(
      LambdaQueryWrapper<T> query,
      OwnerScope ownerScope,
      SFunction<T, ?> ownerColumn,
      SFunction<T, ?> lockedColumn) {
    applyOwnerEquals(query, ownerScope, ownerColumn);
  }

  /**
   * 工作流定义列表：仅本人（每人已有内置工作流副本）。
   *
   * @param query       查询
   * @param ownerScope  数据范围
   * @param ownerColumn owner 列
   * @param <T>         实体类型
   */
  public static <T> void applyOwnerOrSeedAdmin(
      LambdaQueryWrapper<T> query, OwnerScope ownerScope, SFunction<T, ?> ownerColumn) {
    applyOwnerEquals(query, ownerScope, ownerColumn);
  }
}
