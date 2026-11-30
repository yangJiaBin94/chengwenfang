package com.chengwenfang.identity.facade.constant;

/**
 * 首次登录工作区种子步骤键与文案（与进度 API 对齐）。
 */
public final class WorkspaceSeedSteps {
  /** 当前用户提示词包。 */
  public static final String PROMPT_PACKS = "prompt_packs";
  /** 当前用户内置工作流。 */
  public static final String WORKFLOWS = "workflows";
  /** 当前用户演示课程主题。 */
  public static final String COURSE_THEME = "course_theme";
  /** 当前用户演示热点主题。 */
  public static final String HOTNEWS_THEME = "hotnews_theme";
  /** 当前用户排版主题。 */
  public static final String LAYOUT_THEMES = "layout_themes";

  /** 提示词包步骤展示名。 */
  public static final String LABEL_PROMPT_PACKS = "导入提示词包";
  /** 工作流步骤展示名。 */
  public static final String LABEL_WORKFLOWS = "导入内置工作流";
  /** 课程主题步骤展示名。 */
  public static final String LABEL_COURSE_THEME = "创建演示课程主题";
  /** 热点主题步骤展示名。 */
  public static final String LABEL_HOTNEWS_THEME = "创建演示热点主题";
  /** 排版主题步骤展示名。 */
  public static final String LABEL_LAYOUT_THEMES = "导入排版主题";

  private WorkspaceSeedSteps() {}
}
