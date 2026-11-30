package com.chengwenfang.identity.facade.enums;

import cn.hutool.core.util.StrUtil;

/**
 * 工作区种子单步状态。
 */
public enum WorkspaceSeedStepStatus {
  /** 未开始。 */
  PENDING("pending"),
  /** 执行中。 */
  RUNNING("running"),
  /** 成功。 */
  DONE("done"),
  /** 失败。 */
  FAILED("failed"),
  /** 无需执行（已齐备）。 */
  SKIPPED("skipped");

  private final String value;

  WorkspaceSeedStepStatus(String value) {
    this.value = value;
  }

  /**
   * @return 持久化 / API 字面量
   */
  public String getValue() {
    return value;
  }

  /**
   * @param raw 原始字符串
   * @return 是否本枚举
   */
  public boolean matches(String raw) {
    return value.equalsIgnoreCase(StrUtil.trim(raw));
  }

  /**
   * @param raw 原始字符串
   * @return 枚举；无法识别则为 null
   */
  public static WorkspaceSeedStepStatus from(String raw) {
    if (StrUtil.isBlank(raw)) {
      return null;
    }
    for (WorkspaceSeedStepStatus item : values()) {
      if (item.matches(raw)) {
        return item;
      }
    }
    return null;
  }
}
