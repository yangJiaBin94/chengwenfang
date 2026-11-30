package com.chengwenfang.app.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;

import com.chengwenfang.prompt.facade.builtin.BuiltinConfigInspector;
import org.junit.jupiter.api.Test;

/**
 * 自动种子触发条件与基线齐备判定。
 */
class BuiltinCatalogSeedServiceTest {

  @Test
  void emptyLibraryNeedsSeed() {
    assertThat(BuiltinCatalogSeedService.libraryEmpty(0, 0)).isTrue();
  }

  @Test
  void existingPacksOrWorkflowsNotEmptyLibrary() {
    assertThat(BuiltinCatalogSeedService.libraryEmpty(12, 0)).isFalse();
    assertThat(BuiltinCatalogSeedService.libraryEmpty(0, 3)).isFalse();
    assertThat(BuiltinCatalogSeedService.libraryEmpty(12, 3)).isFalse();
  }

  @Test
  void incompleteThemesOrPromptPacksStillNeedAutoSeed() {
    int expected = BuiltinConfigInspector.expectedPromptPacks().size();
    assertThat(BuiltinCatalogSeedService.seedBaselineComplete(expected, 3, 0, 5)).isFalse();
    assertThat(BuiltinCatalogSeedService.seedBaselineComplete(expected, 3, 4, 0)).isFalse();
    assertThat(BuiltinCatalogSeedService.seedBaselineComplete(expected, 2, 4, 5)).isFalse();
    assertThat(BuiltinCatalogSeedService.seedBaselineComplete(3, 3, 4, 5)).isFalse();
  }

  @Test
  void completeBaselineSkipsAutoSeed() {
    int expected = BuiltinConfigInspector.expectedPromptPacks().size();
    assertThat(BuiltinCatalogSeedService.seedBaselineComplete(expected, 3, 4, 5)).isTrue();
  }

  @Test
  void ensureSeedThemeStubMustNotBlockCourseBriefingSeed() {
    String stub = """
        {"schema_version":1,"step":1,"naming":{"name":"AI 自学零基础","code":"ai_self_study_zero"}}
        """;
    assertThat(BuiltinCatalogSeedService.shouldPreserveCourseBriefing(stub)).isFalse();
    assertThat(BuiltinCatalogSeedService.shouldPreserveCourseBriefing(null)).isFalse();

    String progressed = """
        {"schema_version":1,"step":3,"goals":{"outcomes":["会用"]},"naming":{"name":"用户改过"}}
        """;
    assertThat(BuiltinCatalogSeedService.shouldPreserveCourseBriefing(progressed)).isTrue();
  }

  @Test
  void withThemeIdentityAppendsSuffixForNonAdmin() throws Exception {
    com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
    com.fasterxml.jackson.databind.JsonNode node = mapper.readTree("""
        {"id":"theme-ai-frontier","code":"ai_frontier","briefing":{"naming":{"code":"ai_frontier"}}}
        """);
    com.fasterxml.jackson.databind.JsonNode rewritten =
        BuiltinCatalogSeedService.withThemeIdentity(node, "abcd1234");
    assertThat(rewritten.path("id").asText()).isEqualTo("theme-ai-frontier-abcd1234");
    assertThat(rewritten.path("code").asText()).isEqualTo("ai_frontier_abcd1234");
    assertThat(rewritten.path("briefing").path("naming").path("code").asText())
        .isEqualTo("ai_frontier_abcd1234");
  }

  @Test
  void withThemeIdentityKeepsFixedIdsWhenSuffixBlank() throws Exception {
    com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
    com.fasterxml.jackson.databind.JsonNode node = mapper.readTree("""
        {"id":"theme-ai-self-study-zero","code":"ai_self_study_zero"}
        """);
    com.fasterxml.jackson.databind.JsonNode same =
        BuiltinCatalogSeedService.withThemeIdentity(node, "");
    assertThat(same.path("id").asText()).isEqualTo("theme-ai-self-study-zero");
    assertThat(same.path("code").asText()).isEqualTo("ai_self_study_zero");
  }
}
