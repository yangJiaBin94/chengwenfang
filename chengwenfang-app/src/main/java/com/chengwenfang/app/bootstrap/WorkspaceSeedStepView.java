package com.chengwenfang.app.bootstrap;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 工作区种子单步进度。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "工作区种子步骤")
public class WorkspaceSeedStepView {
  /** 步骤键（见 WorkspaceSeedSteps）。 */
  @Schema(description = "步骤键")
  private String key;
  /** 展示文案。 */
  @Schema(description = "步骤文案")
  private String label;
  /** 状态：pending / running / done / failed / skipped。 */
  @Schema(description = "步骤状态")
  private String status;
  /** 可选说明或错误信息。 */
  @Schema(description = "说明")
  private String message;
}
