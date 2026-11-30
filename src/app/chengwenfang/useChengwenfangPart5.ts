// @ts-nocheck
import { useEffect, useMemo, useRef, useState } from "react";
import {
  loadAiSettingsFromDatabase,
  saveAiSettingsToDatabase,
} from "../../features/settings/api";
import { loadWechatMpSettings } from "../../features/settings/api";
import {
  loadArticleVersions,
  loadHumanReview,
  loadCourseContent,
  loadCourseVersionScopedImages,
  courseImageDisplayLabel,
  loadChengwenfangData,
  syncLearningContent,
  migrateLegacyBrowserContent,
  migrateLegacyHumanReviews,
  requestImageGeneration,
  deleteGeneratedImage,
  resetHumanReview as resetHumanReviewApi,
  restoreArticleVersion,
  saveHumanReview,
  saveArticleContent,
  listCourseGenerationJobs,
  loadCourseGenerationSettings,
  saveCourseGenerationSettings,
  listContentThemes,
  restoreContentTheme,
  hotNewsThemePath,
  parseHotNewsThemeSearchQueries,
  parseHotNewsThemeGithubQuery,
} from "../../features/course/api";
import type {
  ArticleData,
  ArticleVersionData,
  ContentThemeData,
  CourseGenerationSettingsData,
} from "../../features/course/api";
import { requestContentGeneration } from "../../features/course/api";
import { requestCourseContentGeneration } from "../../features/course/api";
import { setCoursePublished } from "../../features/course/api";
import { unwrapApiResult } from "../../shared/api/http";
import {
  loadJob,
  loadJobArticleVersions,
  loadJobEventHistory,
  loadJobNodes,
  retryFailedJob,
  type JobData,
  type JobEventData,
  type WorkflowNodeData,
} from "../../shared/api/jobs";
import { formatHomeJobTime } from "../../shared/format/time";
import { usePolling } from "../../shared/hooks/usePolling";
import {
  buildHotNewsWorkspacePath,
  matchLegacyHotNewsWorkspacePath,
} from "../legacyRedirects";
import { parseRoute } from "../routes";
import { useRouter } from "../useRouter";
import {
  findThemeBySlug,
  themeCodeFromSlug,
  themePathSlug,
} from "../../shared/theme/themeSlug";
import {
  assertWorkflowFeatureAvailable,
  listWorkflowRuns,
  listWorkflows,
  WorkflowFeatureKey,
} from "../../features/workflow/api";
import type { WorkflowSummary } from "../../features/workflow/api";
import {
  listHotNewsArticles,
  listHotNewsConfirmedTopics,
  listHotNewsRadarCollectRuns,
  listHotNewsRuns,
  getHotNewsArticle,
  getHotNewsTopic,
  resolveHotNewsDocumentIdFromLocation,
  withDocumentIdQuery,
} from "../../features/hotnews/api";
import { defaultAiSettings } from "../../features/settings/model";
import type { AiSettings } from "../../features/settings/model";
import { listPromptPacks } from "../../features/settings/api";
import type { PromptPack } from "../../features/settings/api";
import { jobStatusLabel } from "../../features/executions/pages/ExecutionTrajectoryPage";
import {
  type ArticleVersion,
  type Course,
  type CourseContent,
  type HumanReview,
  type HumanReviewStatus,
  type SyncedImage,
  type TabKey,
  type ChengwenfangData,
  imageCountLabels,
  preferCourseDocumentId,
  extractIllustrationPrompts,
  uniqueImages,
  wordCountLabels,
} from "../../features/course/model";
import {
  pickHomeFeaturedWorkflows,
  isHomeArticleSuccessJob,
  type HomeRecentWorkflowTask,
  type AppDialogState,
} from "../appShellUi";

export function useChengwenfangPart5(s: Record<string, any>) {
  const {
    data,
    setData,
    selectedId,
    setSelectedId,
    activeTab,
    setActiveTab,
    publishingDirty,
    setPublishingDirty,
    activeNav,
    setActiveNav,
    courseModeExpanded,
    setCourseModeExpanded,
    hotNewsModeExpanded,
    setHotNewsModeExpanded,
    contentThemes,
    setContentThemes,
    deletedThemes,
    setDeletedThemes,
    themeDeletedNotice,
    setThemeDeletedNotice,
    hotNewsThemes,
    setHotNewsThemes,
    selectedThemeId,
    setSelectedThemeId,
    selectedHotNewsThemeId,
    setSelectedHotNewsThemeId,
    themeWizardOpen,
    setThemeWizardOpen,
    themeWizardResumeId,
    setThemeWizardResumeId,
    hotNewsThemeWizardOpen,
    setHotNewsThemeWizardOpen,
    hotNewsThemeWizardResumeId,
    setHotNewsThemeWizardResumeId,
    themePickerOpen,
    setThemePickerOpen,
    executionThemePickerOpen,
    setExecutionThemePickerOpen,
    hotNewsThemePickerOpen,
    setHotNewsThemePickerOpen,
    routeCourseId,
    setRouteCourseId,
    routeWorkflowId,
    setRouteWorkflowId,
    routeHotNewsTopicId,
    setRouteHotNewsTopicId,
    routeHotNewsArticleId,
    setRouteHotNewsArticleId,
    routeHotNewsExecutionArticleId,
    setRouteHotNewsExecutionArticleId,
    routeHotNewsCollectThemeId,
    setRouteHotNewsCollectThemeId,
    routeHotNewsResearchTopicId,
    setRouteHotNewsResearchTopicId,
    routeHotNewsSourceManagement,
    setRouteHotNewsSourceManagement,
    routeHotNewsSelected,
    setRouteHotNewsSelected,
    routeHotNewsRadar,
    setRouteHotNewsRadar,
    searchQuery,
    setSearchQuery,
    publishedCourses,
    setPublishedCourses,
    taskRunning,
    setTaskRunning,
    taskMessage,
    setTaskMessage,
    generationSettings,
    setGenerationSettings,
    generationSettingsLoading,
    setGenerationSettingsLoading,
    generationSettingsError,
    setGenerationSettingsError,
    appDialog,
    setAppDialog,
    dialogResolver,
    generationJobs,
    setGenerationJobs,
    selectedGenerationJobId,
    setSelectedGenerationJobId,
    generationEvents,
    setGenerationEvents,
    generationNodes,
    setGenerationNodes,
    generationVersions,
    setGenerationVersions,
    checkedRules,
    setCheckedRules,
    collapsedGroups,
    setCollapsedGroups,
    loadState,
    setLoadState,
    chengwenfangRefreshKey,
    setChengwenfangRefreshKey,
    lastCourseImagesVersionRef,
    courseContent,
    setCourseContent,
    articleVersions,
    setArticleVersions,
    draftArticleVersions,
    setDraftArticleVersions,
    humanReviews,
    setHumanReviews,
    aiSettings,
    setAiSettings,
    aiSettingsUpdatedAt,
    setAiSettingsUpdatedAt,
    wechatConfigured,
    setWechatConfigured,
    settingsSectionHint,
    setSettingsSectionHint,
    homePromptPackCount,
    setHomePromptPackCount,
    homeSelectedTopics,
    setHomeSelectedTopics,
    homeHotArticleCount,
    setHomeHotArticleCount,
    homeWorkflows,
    setHomeWorkflows,
    homeRecentSuccessJobs,
    setHomeRecentSuccessJobs,
    homeJobTitleByEntityId,
    setHomeJobTitleByEntityId,
    homeRecentTasks,
    setHomeRecentTasks,
    refreshCourseSystemThemes,
    showNotice,
    confirmAction,
    syncRoute,
    alignExecutionThemeForJob,
    navigate,
    refreshGenerationJobs,
    courses,
    visibleCourses,
    activeCourseThemeCount,
    courseSeriesCount,
    hotNewsEnabledCount,
    enabledThemeTotal,
    courseArticleCount,
    totalArticleCount,
    failedJobCount,
    activeJobCount,
    aiReady,
    recentSuccessArticles,
    primaryHotNewsTheme,
    selectedCourse,
    courseGroups,
    selectedThemeMeta,
    selectedHotNewsThemeMeta,
    collectHotNewsThemeMeta,
    hotNewsThemeSlug
  } = s;
  const collectHotNewsThemeSlug = useMemo(() => {
    return themePathSlug(
      collectHotNewsThemeMeta?.code ||
        selectedHotNewsThemeMeta?.code ||
        "ai_frontier",
    );
  }, [collectHotNewsThemeMeta, selectedHotNewsThemeMeta]);

  const hotNewsDefaultSearchQueries = useMemo(() => {
    return parseHotNewsThemeSearchQueries(
      selectedHotNewsThemeMeta?.briefingJson,
      selectedHotNewsThemeMeta?.defaultsJson,
    );
  }, [selectedHotNewsThemeMeta]);

  const hotNewsDefaultGithubQuery = useMemo(() => {
    return parseHotNewsThemeGithubQuery(
      selectedHotNewsThemeMeta?.briefingJson,
      selectedHotNewsThemeMeta?.defaultsJson,
    );
  }, [selectedHotNewsThemeMeta]);

  const themeRoutePath = useMemo(() => {
    const code =
      selectedThemeMeta?.code ||
      data?.workspace?.themeCode ||
      "ai_self_study_zero";
    return `/modes/course-system/themes/${themePathSlug(code)}/route`;
  }, [selectedThemeMeta, data?.workspace?.themeCode]);


  /** 按 job 关联课程切到对应主题，保证执行轨迹列表能解析课名。 */

  /** 按采集 job 反查热点主题 code，用于跳转采集轨迹页。 */

  /** 打开课程内容执行轨迹。 */



  /**
   * 首页工作流/任务入口：按场景跳到采集轨迹、热点成文轨迹或课程轨迹。
   */

  /** 最近生成成功 → 课程/热点文章工作区。 */

  useEffect(() => {
    let cancelled = false;
    if (!selectedCourse.id) {
      lastCourseImagesVersionRef.current = {
        courseId: "",
        articleVersionNo: 0,
        draftVersionNo: 0,
      };
      setCourseContent({
        draft: "",
        article: "",
        draftArticleId: null,
        articleArticleId: null,
        draftDocumentId: null,
        articleDocumentId: null,
        images: [],
        loading: false,
      });
      setArticleVersions([]);
      setDraftArticleVersions([]);
      return;
    }

    const courseId = selectedCourse.id;
    const switchingCourse =
      lastCourseImagesVersionRef.current.courseId !== courseId;
    if (switchingCourse) {
      lastCourseImagesVersionRef.current = {
        courseId,
        articleVersionNo: 0,
        draftVersionNo: 0,
      };
      setCourseContent({
        draft: "",
        article: "",
        draftArticleId: null,
        articleArticleId: null,
        draftDocumentId: null,
        articleDocumentId: null,
        images: [],
        loading: true,
      });
    } else {
      // 同课刷新保留正文，避免闪空；也避免与 refresh 并发时写到空壳上
      setCourseContent((current) => ({ ...current, loading: true }));
    }
    setArticleVersions([]);
    setDraftArticleVersions([]);

    /** Load content and version history for the currently selected course. */
    async function loadSelectedCourseContent() {
      const content = await loadCourseContent(courseId, selectedThemeId);
      if (cancelled) return;
      const articleDocumentId = preferCourseDocumentId(
        content.articleDocumentId,
        content.articleArticleId,
      );
      const draftDocumentId = preferCourseDocumentId(
        content.draftDocumentId,
        content.draftArticleId,
      );
      const [versions, draftVersions] = await Promise.all([
        content.articleArticleId
          ? loadArticleVersions(content.articleArticleId, articleDocumentId)
          : [],
        content.draftArticleId
          ? loadArticleVersions(content.draftArticleId, draftDocumentId)
          : [],
      ]);
      if (cancelled) return;
      // 配套图片只跟当前文章版本：有公众号则只看公众号最新版引用
      const articleVersionNo = versions[0]?.versionNo ?? 0;
      const draftVersionNo = draftVersions[0]?.versionNo ?? 0;
      const versionImages = await loadCourseVersionScopedImages({
        articleArticleId: content.articleArticleId,
        articleDocumentId,
        draftArticleId: content.draftArticleId,
        draftDocumentId,
        articleVersionNo: articleVersionNo || null,
        draftVersionNo: draftVersionNo || null,
      });
      const review = content.articleArticleId
        ? await loadHumanReview(content.articleArticleId, articleDocumentId)
        : null;
      if (cancelled) return;
      const mappedImages = versionImages.map((image, index) => ({
        name: courseImageDisplayLabel(image.kind, image.sequenceNo, index),
        path: image.publicUrl || `/api/images/${image.id}`,
        articleId: courseId,
        articleTitle: selectedCourse.title,
        articlePath: "",
        kind: image.kind,
        sequenceNo: image.sequenceNo ?? undefined,
      }));
      setCourseContent((current) => {
        const known = lastCourseImagesVersionRef.current;
        if (known.courseId !== courseId) {
          return current;
        }
        // 水位更高说明 refresh 已写入更新版本的图（含空列表），保留之
        const preferExistingImages = content.articleArticleId
          ? articleVersionNo > 0 && known.articleVersionNo > articleVersionNo
          : draftVersionNo > 0 && known.draftVersionNo > draftVersionNo;
        if (!preferExistingImages) {
          lastCourseImagesVersionRef.current = {
            courseId,
            articleVersionNo,
            draftVersionNo,
          };
        }
        return {
          draft: content.draft,
          article: content.article,
          draftArticleId: content.draftArticleId,
          articleArticleId: content.articleArticleId,
          draftDocumentId,
          articleDocumentId,
          images: preferExistingImages ? current.images : mappedImages,
          loading: false,
        };
      });
      setArticleVersions((current) => {
        const incoming = versions[0]?.versionNo ?? 0;
        const existing = current[0]?.versionNo ?? 0;
        return incoming >= existing ? versions : current;
      });
      setDraftArticleVersions((current) => {
        const incoming = draftVersions[0]?.versionNo ?? 0;
        const existing = current[0]?.versionNo ?? 0;
        return incoming >= existing ? draftVersions : current;
      });
      setHumanReviews((current) => {
        const next = { ...current };
        if (review) {
          next[courseId] = review;
        } else {
          delete next[courseId];
        }
        return next;
      });
    }

    loadSelectedCourseContent().catch(() => {
      if (!cancelled) {
        setCourseContent((current) => ({ ...current, loading: false }));
        setArticleVersions([]);
        setDraftArticleVersions([]);
      }
    });
    return () => {
      cancelled = true;
    };
  }, [selectedCourse.id, selectedThemeId, chengwenfangRefreshKey, routeCourseId]);

  const syncedImages = useMemo(() => {
    // 仅展示当前版本接口返回的图，不再合并课级全量媒资或其他版本残留
    return uniqueImages(
      (courseContent.images ?? []).map((asset, index) => ({
        src: asset.path,
        alt: asset.name,
        label:
          asset.name ||
          courseImageDisplayLabel(asset.kind, asset.sequenceNo, index),
        kind: asset.kind,
        source: "配套图片" as const,
      })),
    );
  }, [courseContent.images]);


  /** Show temporary task feedback for production actions not implemented yet. */









  /** Queue an image generation job and refresh course assets after it commits. */

  /** Delete a generated asset and refresh both article bodies and course metadata. */

  /** Toggle one presentation-only sidebar checklist item. */

  /** Expand or collapse one course series without affecting the others. */

  /** Optimistically save a versioned draft or article edit. */

  /** Restore the initial imported content as a new current version. */

  /** Restore a selected article snapshot as a new version. */

  /** Synchronize a backend-committed repair into React state and version history. */

  /** Persist AI settings before updating the page's saved timestamp. */

  /** Persist the current human decision through the version-bound backend API. */

  /** Withdraw the current version decision and restore the prior course status. */
  function closeAppDialog(result: boolean | string | null = false) {
    dialogResolver.current?.(result);
    dialogResolver.current = null;
    setAppDialog(null);
  }
  function promptAction(
    title: string,
    message: string,
    options: {
      inputLabel?: string;
      placeholder?: string;
      defaultValue?: string;
      minLength?: number;
      tone?: "default" | "danger";
    } = {},
  ) {
    return new Promise<string | null>((resolve) => {
      dialogResolver.current = (result) =>
        resolve(typeof result === "string" ? result : null);
      setAppDialog({
        title,
        message,
        mode: "prompt",
        inputLabel: options.inputLabel,
        placeholder: options.placeholder,
        defaultValue: options.defaultValue,
        minLength: options.minLength,
        tone: options.tone,
      });
    });
  }
  async function changeDetailTab(next: TabKey) {
    if (next === activeTab) return;
    if (activeTab === "mdnice" && publishingDirty) {
      const leave = await confirmAction(
        "离开公众号排版？",
        "文章内容有未保存修改。离开后这些修改会丢失。",
        "danger",
      );
      if (!leave) return;
    }
    setPublishingDirty(false);
    setActiveTab(next);
  }
  function selectGenerationJob(jobId: string) {
    setGenerationEvents([]);
    setGenerationNodes([]);
    setGenerationVersions([]);
    setSelectedGenerationJobId(jobId);
  }
  function mergeGenerationEvent(event: JobEventData) {
    setGenerationEvents((current) =>
      [...current.filter((item) => item.id !== event.id), event].sort(
        (a, b) => a.id - b.id,
      ),
    );
    setTaskMessage(event.message);
  }
  async function togglePublished(courseId: string) {
    const nextValue = !publishedCourses[courseId];
    await setCoursePublished(courseId, nextValue);
    setPublishedCourses((current) => ({ ...current, [courseId]: nextValue }));
    setData((current) => ({
      ...current,
      courses: current.courses.map((course) =>
        course.id === courseId ? { ...course, published: nextValue } : course,
      ),
    }));
  }
  function themeCoursePath(courseId: string) {
    const code =
      selectedThemeMeta?.code ||
      data?.workspace?.themeCode ||
      "ai_self_study_zero";
    return `/modes/course-system/themes/${themePathSlug(code)}/courses/${encodeURIComponent(courseId)}`;
  }

  return {
    ...s,
    collectHotNewsThemeSlug,
    hotNewsDefaultSearchQueries,
    hotNewsDefaultGithubQuery,
    themeRoutePath,
    syncedImages,
    closeAppDialog,
    promptAction,
    changeDetailTab,
    selectGenerationJob,
    mergeGenerationEvent,
    togglePublished,
    themeCoursePath
  };
}
