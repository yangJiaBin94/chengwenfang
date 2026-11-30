package com.chengwenfang.identity.facade;

import cn.hutool.core.util.StrUtil;

/**
 * 无 HTTP 会话时的所属用户覆盖（如 Job Worker 按任务快照恢复）。
 */
public final class OwnerContext {
  private static final ThreadLocal<String> HOLDER = new ThreadLocal<>();

  private OwnerContext() {}

  /**
   * 当前覆盖的所属用户；无覆盖返回 null。
   *
   * @return 用户 ID 或 null
   */
  public static String get() {
    return HOLDER.get();
  }

  /**
   * 在指定所属用户下执行，结束时清理。
   * <p>空白 {@code ownerUserId} 失败封闭，不再回落种子管理员。
   *
   * @param ownerUserId 所属用户；空白则抛 {@link IllegalArgumentException}
   * @param action      业务动作
   */
  public static void runAs(String ownerUserId, Runnable action) {
    if (StrUtil.isBlank(ownerUserId)) {
      throw new IllegalArgumentException("ownerUserId 不能为空");
    }
    String previous = HOLDER.get();
    HOLDER.set(ownerUserId.trim());
    try {
      action.run();
    } finally {
      if (previous == null) {
        HOLDER.remove();
      } else {
        HOLDER.set(previous);
      }
    }
  }

  /**
   * 捕获当前所属覆盖，供线程池 / {@code CompletableFuture} 传播。
   *
   * @param action 异步动作
   * @return 进入子线程后自动 {@link #runAs} 的包装
   */
  public static Runnable wrap(Runnable action) {
    String ownerId = requireBoundOwnerId("OwnerContext.wrap");
    return () -> runAs(ownerId, action);
  }

  /**
   * 捕获当前所属覆盖后执行有返回值的异步动作。
   *
   * @param supplier 异步供应
   * @param <T>      结果类型
   * @return 进入子线程后自动 {@link #runAs} 的包装
   */
  public static <T> java.util.function.Supplier<T> wrap(java.util.function.Supplier<T> supplier) {
    String ownerId = requireBoundOwnerId("OwnerContext.wrap");
    return () -> {
      java.util.concurrent.atomic.AtomicReference<T> box =
          new java.util.concurrent.atomic.AtomicReference<>();
      runAs(ownerId, () -> box.set(supplier.get()));
      return box.get();
    };
  }

  /**
   * 捕获时即要求已绑定 owner，避免把 null 延后到子线程再炸。
   *
   * @param apiName 调用方名
   * @return 非空 owner
   */
  private static String requireBoundOwnerId(String apiName) {
    String ownerId = get();
    if (StrUtil.isBlank(ownerId)) {
      throw new IllegalArgumentException(apiName + " 需要当前线程已绑定 owner");
    }
    return ownerId;
  }
}
