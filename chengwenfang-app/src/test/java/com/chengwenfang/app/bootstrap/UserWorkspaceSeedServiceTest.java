package com.chengwenfang.app.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;

import com.chengwenfang.identity.facade.constant.SeedUserIds;
import org.junit.jupiter.api.Test;

/**
 * 工作区种子：用户主题后缀与管理员固定 id 策略。
 */
class UserWorkspaceSeedServiceTest {

  @Test
  void adminUsesEmptyThemeSuffixAndFixedIds() {
    assertThat(UserWorkspaceSeedService.themeIdSuffixForUser(SeedUserIds.ADMIN)).isEmpty();
    assertThat(UserWorkspaceSeedService.themeIdSuffixForUser(null)).isEmpty();
    assertThat(UserWorkspaceSeedService.themeIdSuffixForUser("")).isEmpty();
    assertThat(UserWorkspaceSeedService.expectedCourseThemeId(SeedUserIds.ADMIN))
        .isEqualTo(BuiltinCatalogSeedService.COURSE_SEED_THEME_ID);
    assertThat(UserWorkspaceSeedService.expectedHotNewsThemeId(SeedUserIds.ADMIN))
        .isEqualTo(BuiltinCatalogSeedService.HOT_NEWS_SEED_THEME_ID);
  }

  @Test
  void nonAdminThemeSuffixUsesFullCompactUserId() {
    String userId = "a1b2c3d4-e5f6-7890-abcd-ef1234567890";
    String compact = "a1b2c3d4e5f67890abcdef1234567890";
    assertThat(UserWorkspaceSeedService.themeIdSuffixForUser(userId)).isEqualTo(compact);
    assertThat(UserWorkspaceSeedService.expectedCourseThemeId(userId))
        .isEqualTo(BuiltinCatalogSeedService.COURSE_SEED_THEME_ID + "-" + compact);
    assertThat(UserWorkspaceSeedService.expectedHotNewsThemeId(userId))
        .isEqualTo(BuiltinCatalogSeedService.HOT_NEWS_SEED_THEME_ID + "-" + compact);
  }
}
