import { ReactNode, useCallback, useEffect, useRef, useState } from "react";
import { AUTH_SESSION_EXPIRED_EVENT } from "../../shared/api/http";
import { clearStoredToken, fetchAuthStatus, fetchMe, getStoredToken, type CurrentUser } from "./api";
import { AuthUserContext } from "./AuthUserContext";
import { LoginPage } from "./LoginPage";
import { WorkspaceSeedPage } from "./WorkspaceSeedPage";

type Props = {
  children: ReactNode;
};

type GateState =
  | { kind: "booting" }
  | { kind: "open"; user: CurrentUser | null }
  | { kind: "seed"; user: CurrentUser }
  | { kind: "login"; registerEnabled: boolean };

/**
 * 鉴权门禁：未登录一律展示登录页；未初始化工作区进种子进度页；会话 401 失效时回登录。
 */
export function AuthGate({ children }: Props) {
  const [state, setState] = useState<GateState>({ kind: "booting" });
  const [nonce, setNonce] = useState(0);
  const registerEnabledRef = useRef(false);

  useEffect(() => {
    function onSessionExpired() {
      // 立刻卸掉业务树，避免清 token 后轮询/并行请求继续打受保护接口
      setState({ kind: "login", registerEnabled: registerEnabledRef.current });
    }
    window.addEventListener(AUTH_SESSION_EXPIRED_EVENT, onSessionExpired);
    return () => {
      window.removeEventListener(AUTH_SESSION_EXPIRED_EVENT, onSessionExpired);
    };
  }, []);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const status = await fetchAuthStatus();
        if (cancelled) {
          return;
        }
        registerEnabledRef.current = status.registerEnabled;
        if (!getStoredToken()) {
          setState({ kind: "login", registerEnabled: status.registerEnabled });
          return;
        }
        const me = await fetchMe();
        if (cancelled) {
          return;
        }
        if (!me) {
          clearStoredToken();
          setState({ kind: "login", registerEnabled: status.registerEnabled });
          return;
        }
        // 失败封闭：仅明确已初始化才进首页
        if (me.workspaceSeeded !== true) {
          setState({ kind: "seed", user: me });
          return;
        }
        setState({ kind: "open", user: me });
      } catch {
        if (cancelled) {
          return;
        }
        // 失败封闭：后端不可达时不放行业务页，避免跳过种子门禁
        setState({ kind: "login", registerEnabled: registerEnabledRef.current });
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [nonce]);

  const setUser = useCallback((user: CurrentUser | null) => {
    setState((previous) => (previous.kind === "open" ? { kind: "open", user } : previous));
  }, []);

  const refreshUser = useCallback(async () => {
    const me = await fetchMe();
    if (!me) {
      return;
    }
    if (me.workspaceSeeded !== true) {
      setState({ kind: "seed", user: me });
      return;
    }
    setState({ kind: "open", user: me });
  }, []);

  const onSeedComplete = useCallback(() => {
    void refreshUser();
  }, [refreshUser]);

  if (state.kind === "booting") {
    return (
      <div style={{ minHeight: "100vh", display: "grid", placeItems: "center", color: "#64748b" }}>
        加载中…
      </div>
    );
  }

  if (state.kind === "login") {
    return (
      <LoginPage
        registerEnabled={state.registerEnabled}
        onSuccess={() => setNonce((value) => value + 1)}
      />
    );
  }

  if (state.kind === "seed") {
    return (
      <AuthUserContext.Provider value={{ user: state.user, setUser, refreshUser }}>
        <WorkspaceSeedPage onComplete={onSeedComplete} />
      </AuthUserContext.Provider>
    );
  }

  return (
    <AuthUserContext.Provider value={{ user: state.user, setUser, refreshUser }}>
      {children}
    </AuthUserContext.Provider>
  );
}
