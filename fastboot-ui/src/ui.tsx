import { SignOut } from "@phosphor-icons/react";
import type { ReactNode } from "react";
import { NavLink, useNavigate } from "react-router-dom";
import { request } from "./api";
import { clearSession, readSession, type Portal } from "./session";
import type { Me } from "./types";

export function Field({
  label,
  children,
}: {
  label: string;
  children: ReactNode;
}) {
  return (
    <label className="field">
      <span>{label}</span>
      {children}
    </label>
  );
}

export function Notice({ tone, children }: { tone?: "ok"; children: ReactNode }) {
  return <p className={tone === "ok" ? "notice ok" : "notice"}>{children}</p>;
}

export function Shell({
  portal,
  me,
  children,
}: {
  portal: Portal;
  me: Me;
  children: ReactNode;
}) {
  const navigate = useNavigate();
  const home = portal === "platform" ? "/platform" : "/console";

  async function logout() {
    const session = readSession();
    if (session) {
      await request("/api/auth/logout", {
        method: "POST",
        token: session.token,
        tenantCode: session.tenantCode,
      }).catch(() => undefined);
    }
    clearSession();
    navigate("/");
  }

  return (
    <div className="shell">
      <aside className="rail">
        <div className="wordmark">FASTBOOT</div>
        <nav aria-label={portal === "platform" ? "平台" : "企业"}>
          <NavLink className="nav-link" to={home} end>
            {portal === "platform" ? "租户" : "工作台"}
          </NavLink>
          {portal === "platform" ? (
            <NavLink className="nav-link" to="/platform/tenants/new">
              开通租户
            </NavLink>
          ) : (
            <>
              <NavLink className="nav-link" to="/console/references">
                客服资料
              </NavLink>
              <NavLink className="nav-link" to="/console/account">
                账号
              </NavLink>
            </>
          )}
        </nav>
        <div className="rail-foot">
          <p className="rail-note">
            {me.nickname}
            <br />
            {portal === "platform" ? "平台端" : "企业端"}
          </p>
          <button className="button ghost" type="button" onClick={() => void logout()}>
            <SignOut size={18} />
            退出
          </button>
        </div>
      </aside>
      <main className="workspace" id="content">
        {children}
      </main>
    </div>
  );
}

export function PageSkeleton() {
  return (
    <div className="workspace">
      <div className="skeleton" />
      <div className="skeleton" />
    </div>
  );
}
