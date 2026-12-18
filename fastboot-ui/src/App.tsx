import { useEffect, useState } from "react";
import { Link, Navigate, Outlet, Route, Routes, useNavigate } from "react-router-dom";
import { request } from "./api";
import { ConsoleAccount, ConsoleHome } from "./pages/ConsolePages";
import { ConsoleReferences } from "./pages/CsPages";
import { LoginPage } from "./pages/EntryPages";
import { CreateTenantPage, PlatformHome, TenantConfigPage } from "./pages/PlatformPages";
import { clearSession, readSession, type Portal } from "./session";
import type { Me } from "./types";
import { PageSkeleton } from "./ui";

export function App() {
  return (
    <>
      <a className="skip" href="#content">
        跳到内容
      </a>
      <Routes>
        <Route path="/" element={<LoginPage />} />
        <Route path="/platform/login" element={<Navigate to="/" replace />} />
        <Route path="/console/login" element={<Navigate to="/" replace />} />
        <Route element={<Gate portal="platform" />}>
          <Route path="/platform" element={<PlatformHome />} />
          <Route path="/platform/tenants/new" element={<CreateTenantPage />} />
          <Route path="/platform/tenants/:code" element={<TenantConfigPage />} />
        </Route>
        <Route element={<Gate portal="console" />}>
          <Route path="/console" element={<ConsoleHome />} />
          <Route path="/console/references" element={<ConsoleReferences />} />
          <Route path="/console/account" element={<ConsoleAccount />} />
        </Route>
        <Route path="*" element={<Missing />} />
      </Routes>
    </>
  );
}

function Gate({ portal }: { portal: Portal }) {
  const navigate = useNavigate();
  const [me, setMe] = useState<Me | null>(null);

  useEffect(() => {
    const session = readSession();
    if (!session) {
      navigate("/", { replace: true });
      return;
    }
    request<Me>("/api/auth/me", session)
      .then((profile) => {
        if (profile.tenantCode !== session.tenantCode) {
          clearSession();
          navigate("/", { replace: true });
          return;
        }
        if (portal === "platform" && !profile.platformAdmin) {
          navigate("/console", { replace: true });
          return;
        }
        if (portal === "console" && profile.platformAdmin) {
          navigate("/platform", { replace: true });
          return;
        }
        setMe(profile);
      })
      .catch(() => {
        clearSession();
        navigate("/", { replace: true });
      });
  }, [navigate, portal]);

  if (!me) {
    return <PageSkeleton />;
  }
  return <Outlet context={{ me }} />;
}

function Missing() {
  return (
    <main className="login-page" id="content">
      <section className="card login-card">
        <h1 className="title-1">没有这个页面</h1>
        <p className="body-6">从登录页重新进入。</p>
        <Link className="button" to="/">
          回到登录
        </Link>
      </section>
    </main>
  );
}
