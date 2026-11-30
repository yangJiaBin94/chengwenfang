package com.chengwenfang.app.bootstrap;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 当前用户工作区种子状态。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "工作区种子状态")
public class WorkspaceSeedStatusView {
  /** 是否已完成初始化（可进首页）。 */
  @Schema(description = "是否已完成")
  private boolean seeded;
  /** 是否正在执行 POST 初始化。 */
  @Schema(description = "是否执行中")
  private boolean running;
  /** 分步进度。 */
  @Schema(description = "步骤列表")
  @Builder.Default
  private List<WorkspaceSeedStepView> steps = new ArrayList<>();
}
