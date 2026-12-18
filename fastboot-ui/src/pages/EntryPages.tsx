import { useState, type FormEvent } from "react";
import { useNavigate } from "react-router-dom";
import { ApiError, request } from "../api";
import { modeName } from "../labels";
import { writeSession } from "../session";
import type { LoginResult, TenantChoice } from "../types";
import { Field, Notice } from "../ui";

export function LoginPage() {
  const navigate = useNavigate();
  const [account, setAccount] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);
  const [chooseToken, setChooseToken] = useState("");
  const [choices, setChoices] = useState<TenantChoice[] | null>(null);

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    if (!account.trim() || !password) {
      setError("请填写邮箱、手机号或账号，以及密码。");
      return;
    }
    setPending(true);
    setError("");
    try {
      const logged = await request<LoginResult>("/api/auth/login", {
        method: "POST",
        body: { account: account.trim(), password },
      });
      if (logged.entered && logged.tokenValue && logged.tenantCode) {
        finish(logged.tokenValue, logged.tenantCode, Boolean(logged.platformAdmin));
        return;
      }
      setChooseToken(logged.chooseToken ?? "");
      setChoices(logged.tenants ?? []);
    } catch (ex) {
      setError(ex instanceof ApiError ? ex.message : "登录失败。");
    } finally {
      setPending(false);
    }
  }

  async function enter(tenantCode: string) {
    setPending(true);
    setError("");
    try {
      const logged = await request<LoginResult>("/api/auth/enter", {
        method: "POST",
        body: { chooseToken, tenantCode },
      });
      if (!logged.tokenValue || !logged.tenantCode) {
        setError("没有进入这家租户。");
        return;
      }
      finish(logged.tokenValue, logged.tenantCode, Boolean(logged.platformAdmin));
    } catch (ex) {
      setError(ex instanceof ApiError ? ex.message : "进入失败。");
    } finally {
      setPending(false);
    }
  }

  function finish(token: string, tenantCode: string, platformAdmin: boolean) {
    writeSession({ token, tenantCode });
    navigate(platformAdmin ? "/platform" : "/console");
  }

  return (
    <div className="login-page">
      <main className="card login-card" id="content">
        <div className="stack">
          <p className="wordmark">FASTBOOT</p>
          <h1 className="title-1">登录</h1>
          <p className="body-6">使用邮箱、手机号或账号。只绑定一家租户时直接进入，绑定多家时再选择。</p>
        </div>
        <form className="stack" onSubmit={(event) => void onSubmit(event)}>
          <Field label="邮箱、手机号或账号">
            <input
              value={account}
              autoComplete="username"
              onChange={(event) => setAccount(event.target.value)}
            />
          </Field>
          <Field label="密码">
            <input
              type="password"
              value={password}
              autoComplete="current-password"
              onChange={(event) => setPassword(event.target.value)}
            />
          </Field>
          {error && !choices ? <Notice>{error}</Notice> : null}
          <button className="button" type="submit" disabled={pending}>
            {pending && !choices ? "正在登录" : "登录"}
          </button>
        </form>
        <p className="caption-4">本地初始账号 admin，密码见 application.yml 里的 bootstrap。</p>
      </main>
      {choices ? (
        <div className="overlay">
          <section className="dialog" role="dialog" aria-modal="true" aria-labelledby="tenant-choice-title">
            <h2 className="title-1" id="tenant-choice-title">
              选择要进入的租户
            </h2>
            <p className="body-6">这个账号绑定了多家租户。</p>
            <div className="stack">
              {choices.map((tenant) => (
                <button
                  className="tenant-pick"
                  type="button"
                  key={tenant.code}
                  disabled={pending}
                  onClick={() => void enter(tenant.code)}
                >
                  <span className="title-3">{tenant.name}</span>
                  <span className="body-6">
                    {tenant.code} · {modeName(tenant.mode)}
                  </span>
                </button>
              ))}
            </div>
            {error ? <Notice>{error}</Notice> : null}
            <button
              className="button ghost"
              type="button"
              onClick={() => {
                setChoices(null);
                setChooseToken("");
                setError("");
              }}
            >
              返回
            </button>
          </section>
        </div>
      ) : null}
    </div>
  );
}
