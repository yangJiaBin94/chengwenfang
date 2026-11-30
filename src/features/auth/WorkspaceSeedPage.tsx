import { useEffect, useRef, useState } from "react";
import {
  fetchWorkspaceSeedStatus,
  runWorkspaceSeed,
  type WorkspaceSeedStatus,
  type WorkspaceSeedStep,
} from "./api";

type Props = {
  /** 初始化完成回调（刷新用户后进首页）。 */
  onComplete: () => void;
};

/**
 * 首次登录工作区种子进度页：跑完三步才放行首页。
 */
export function WorkspaceSeedPage({ onComplete }: Props) {
  const [status, setStatus] = useState<WorkspaceSeedStatus | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [retryToken, setRetryToken] = useState(0);
  const completedRef = useRef(false);
  const onCompleteRef = useRef(onComplete);
  onCompleteRef.current = onComplete;

  useEffect(() => {
    let cancelled = false;
    let pollTimer: number | undefined;
    completedRef.current = false;

    function finishIfSeeded(next: WorkspaceSeedStatus) {
      if (cancelled || completedRef.current || !next.seeded) {
        return;
      }
      completedRef.current = true;
      if (pollTimer !== undefined) {
        window.clearInterval(pollTimer);
        pollTimer = undefined;
      }
      onCompleteRef.current();
    }

    function startPolling() {
      if (pollTimer !== undefined) {
        return;
      }
      pollTimer = window.setInterval(async () => {
        try {
          const polled = await fetchWorkspaceSeedStatus();
          if (cancelled) {
            return;
          }
          setStatus(polled);
          finishIfSeeded(polled);
        } catch {
          // 轮询失败不打断主流程
        }
      }, 600);
    }

    async function bootstrap() {
      setError(null);
      try {
        const initial = await fetchWorkspaceSeedStatus();
        if (cancelled) {
          return;
        }
        setStatus(initial);
        if (initial.seeded) {
          finishIfSeeded(initial);
          return;
        }
        startPolling();
        // 若已有进行中的初始化，只靠轮询收敛，避免 StrictMode 双 POST 互相干扰
        if (initial.running) {
          return;
        }
        const result = await runWorkspaceSeed();
        if (cancelled) {
          // 请求可能仍在服务端跑完；轮询由下一次挂载或本轮 cleanup 前已启动的 timer 负责
          // cleanup 会停 timer，因此此处再拉一次状态交给下一次挂载；仍保留 progress 在服务端
          return;
        }
        setStatus(result);
        finishIfSeeded(result);
        // POST 返回未 seeded（异常路径）时继续轮询，直到失败展示或完成
        if (!result.seeded && !cancelled) {
          startPolling();
        }
      } catch (err) {
        if (cancelled) {
          return;
        }
        try {
          const latest = await fetchWorkspaceSeedStatus();
          if (!cancelled) {
            setStatus(latest);
            if (latest.seeded) {
              finishIfSeeded(latest);
              return;
            }
          }
        } catch {
          // 保留已有 status
        }
        setError(err instanceof Error ? err.message : "工作区初始化失败");
        if (pollTimer !== undefined) {
          window.clearInterval(pollTimer);
          pollTimer = undefined;
        }
      }
    }

    void bootstrap();
    return () => {
      cancelled = true;
      if (pollTimer !== undefined) {
        window.clearInterval(pollTimer);
      }
    };
  }, [retryToken]);

  const steps = status?.steps ?? [];
  const doneCount = steps.filter((step) => step.status === "done" || step.status === "skipped").length;
  const total = Math.max(steps.length, 1);
  const percent = status?.seeded ? 100 : Math.round((doneCount / total) * 100);

  return (
    <div className="login-page workspace-seed-page">
      <div className="login-page__atmosphere" aria-hidden="true" />
      <div className="login-page__grain" aria-hidden="true" />

      <div className="login-page__stage">
        <header className="login-page__brand">
          <p className="login-page__mark">成文坊</p>
          <p className="login-page__tagline">正在为你准备专属提示词包、工作流与演示主题</p>
        </header>

        <div className="login-page__panel workspace-seed-page__panel">
          <div className="login-page__panel-head">
            <h1>初始化工作区</h1>
            <p>首次登录会为你拷贝完整工作区数据，完成后进入首页。</p>
          </div>

          <div
            className="workspace-seed-page__bar"
            role="progressbar"
            aria-valuemin={0}
            aria-valuemax={100}
            aria-valuenow={percent}
          >
            <div className="workspace-seed-page__bar-fill" style={{ width: `${percent}%` }} />
          </div>
          <p className="workspace-seed-page__percent">{percent}%</p>

          <ul className="workspace-seed-page__steps">
            {steps.map((step) => (
              <li key={step.key} className={`workspace-seed-page__step is-${step.status}`}>
                <span className="workspace-seed-page__step-mark" aria-hidden="true">
                  {stepMark(step)}
                </span>
                <div>
                  <p className="workspace-seed-page__step-label">{step.label}</p>
                  {step.message ? (
                    <p className="workspace-seed-page__step-msg">{step.message}</p>
                  ) : null}
                </div>
              </li>
            ))}
          </ul>

          {error ? (
            <div className="workspace-seed-page__footer">
              <p className="login-page__error">{error}</p>
              <button
                type="button"
                className="login-page__submit"
                onClick={() => setRetryToken((value) => value + 1)}
              >
                重试
              </button>
            </div>
          ) : (
            <p className="workspace-seed-page__hint">请稍候，不要关闭页面…</p>
          )}
        </div>
      </div>
    </div>
  );
}

function stepMark(step: WorkspaceSeedStep): string {
  if (step.status === "done" || step.status === "skipped") {
    return "✓";
  }
  if (step.status === "failed") {
    return "!";
  }
  if (step.status === "running") {
    return "…";
  }
  return "○";
}
