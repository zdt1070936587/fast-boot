import { useEffect, useState, type FormEvent } from "react";
import { Link, useOutletContext, useParams } from "react-router-dom";
import { ApiError, request } from "../api";
import { formatTime, modeExplain, modeName, statusName } from "../labels";
import { readSession } from "../session";
import type { CreatedTenant, Me, TenantProfile } from "../types";
import { Field, Notice, Shell } from "../ui";

type Gate = { me: Me };

export function PlatformHome() {
  const { me } = useOutletContext<Gate>();
  const [tenants, setTenants] = useState<TenantProfile[] | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    const session = readSession();
    if (!session) {
      return;
    }
    request<TenantProfile[]>("/api/platform/tenants", session)
      .then(setTenants)
      .catch((ex: unknown) => setError(ex instanceof ApiError ? ex.message : "租户列表加载失败。"));
  }, []);

  const customers = (tenants ?? []).filter((tenant) => tenant.code !== "default");

  return (
    <Shell portal="platform" me={me}>
      <header className="page-head">
        <div>
          <h1 className="title-1">租户</h1>
          <p className="body-6">开通之后可以改名称和启停。隔离方式保持开通时的选择。</p>
        </div>
        <Link className="button" to="/platform/tenants/new">
          开通租户
        </Link>
      </header>
      {error ? <Notice>{error}</Notice> : null}
      {tenants === null && !error ? (
        <div className="list" aria-hidden="true">
          <div className="skeleton" />
          <div className="skeleton" />
        </div>
      ) : null}
      {tenants && customers.length === 0 ? (
        <section className="card">
          <h2 className="title-3">还没有客户租户</h2>
          <p className="body-6">默认租户只给平台管理员使用。开通第一家企业后，对方用管理员账号登录。</p>
          <Link className="button" to="/platform/tenants/new">
            开通第一家
          </Link>
        </section>
      ) : null}
      <div className="list">
        {(tenants ?? []).map((tenant) => (
          <article className="card tenant" key={tenant.id}>
            <div className="stack">
              <h2 className="title-3">
                {tenant.name}
                <span className="body-6"> {tenant.code}</span>
              </h2>
              <div className="meta">
                <span className="pill">{modeName(tenant.mode)}</span>
                <span className={tenant.status === "ENABLED" ? "pill" : "pill off"}>
                  {statusName(tenant.status)}
                </span>
                <span className="caption-4">{formatTime(tenant.createdAt)}</span>
              </div>
              <p className="body-6">{modeExplain(tenant.mode, tenant.schemaName)}</p>
            </div>
            <Link className="button ghost" to={`/platform/tenants/${tenant.code}`}>
              配置
            </Link>
          </article>
        ))}
      </div>
    </Shell>
  );
}

export function CreateTenantPage() {
  const { me } = useOutletContext<Gate>();
  const [code, setCode] = useState("");
  const [name, setName] = useState("");
  const [mode, setMode] = useState<"COLUMN" | "SCHEMA" | "DATABASE">("COLUMN");
  const [adminUsername, setAdminUsername] = useState("admin");
  const [adminPassword, setAdminPassword] = useState("");
  const [adminEmail, setAdminEmail] = useState("");
  const [adminPhone, setAdminPhone] = useState("");
  const [error, setError] = useState("");
  const [created, setCreated] = useState<CreatedTenant | null>(null);
  const [pending, setPending] = useState(false);

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    if (!/^[a-z][a-z0-9_]{1,30}$/.test(code) || code === "default") {
      setError("编码需为小写字母开头，2 到 31 位，且不能使用 default。");
      return;
    }
    if (!name.trim()) {
      setError("请填写企业名称。");
      return;
    }
    if (!/^[a-zA-Z][a-zA-Z0-9_]{2,63}$/.test(adminUsername)) {
      setError("管理员账号需以字母开头，至少 3 位。");
      return;
    }
    if (adminPassword.length < 6 || adminPassword.length > 64) {
      setError("管理员密码需要 6 到 64 位。");
      return;
    }
    if (adminEmail.trim() && !/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(adminEmail.trim())) {
      setError("邮箱格式不正确。");
      return;
    }
    if (adminPhone.trim() && !/^1[3-9]\d{9}$/.test(adminPhone.trim())) {
      setError("手机号需为 11 位大陆号码。");
      return;
    }
    const session = readSession();
    if (!session) {
      return;
    }
    setPending(true);
    setError("");
    try {
      const result = await request<CreatedTenant>("/api/platform/tenants", {
        method: "POST",
        token: session.token,
        tenantCode: session.tenantCode,
        body: {
          code,
          name: name.trim(),
          mode,
          adminUsername,
          adminPassword,
          adminEmail: adminEmail.trim() || null,
          adminPhone: adminPhone.trim() || null,
        },
      });
      setCreated(result);
    } catch (ex) {
      setError(ex instanceof ApiError ? ex.message : "开通失败。");
    } finally {
      setPending(false);
    }
  }

  return (
    <Shell portal="platform" me={me}>
      <header className="page-head">
        <div>
          <h1 className="title-1">开通租户</h1>
          <p className="body-6">隔离方式提交后不能改。管理员之后用账号、邮箱或手机号登录。</p>
        </div>
        <Link className="text-link" to="/platform">
          返回列表
        </Link>
      </header>
      {created ? (
        <section className="card stack">
          <Notice tone="ok">已开通 {created.name}。管理员登录后进入这家租户。</Notice>
          <p className="body-6">
            管理员账号 {adminUsername}。如果这个账号已经存在，会继续使用原来的密码，并在登录后选择要进入的租户。隔离方式是 {modeName(created.mode)}。
            {modeExplain(created.mode, created.schemaName)}
          </p>
          <div className="actions">
            <Link className="button" to={`/platform/tenants/${created.code}`}>
              去配置
            </Link>
            <Link className="button ghost" to="/platform">
              回到列表
            </Link>
          </div>
        </section>
      ) : (
        <form className="card stack" onSubmit={(event) => void onSubmit(event)}>
          <Field label="租户编码">
            <input value={code} onChange={(event) => setCode(event.target.value.trim())} />
          </Field>
          <Field label="企业名称">
            <input value={name} onChange={(event) => setName(event.target.value)} />
          </Field>
          <fieldset className="choices">
            <legend className="title-3">隔离方式</legend>
            <ModeChoice
              value="COLUMN"
              current={mode}
              title="普通"
              detail="和别的普通租户共用基础库，用字段隔开。"
              onChange={setMode}
            />
            <ModeChoice
              value="SCHEMA"
              current={mode}
              title="VIP"
              detail="仍在基础库，但使用独立 Schema。"
              onChange={setMode}
            />
            <ModeChoice
              value="DATABASE"
              current={mode}
              title="超级 VIP"
              detail="单独一个数据库。"
              onChange={setMode}
            />
          </fieldset>
          <Field label="管理员账号">
            <input value={adminUsername} onChange={(event) => setAdminUsername(event.target.value)} />
          </Field>
          <Field label="管理员密码">
            <input
              type="password"
              value={adminPassword}
              onChange={(event) => setAdminPassword(event.target.value)}
            />
          </Field>
          <Field label="管理员邮箱">
            <input
              value={adminEmail}
              autoComplete="off"
              onChange={(event) => setAdminEmail(event.target.value)}
            />
          </Field>
          <Field label="管理员手机号">
            <input
              value={adminPhone}
              autoComplete="off"
              onChange={(event) => setAdminPhone(event.target.value)}
            />
          </Field>
          {error ? <Notice>{error}</Notice> : null}
          <button className="button" type="submit" disabled={pending}>
            {pending ? "正在开通" : "开通"}
          </button>
        </form>
      )}
    </Shell>
  );
}

function ModeChoice({
  value,
  current,
  title,
  detail,
  onChange,
}: {
  value: "COLUMN" | "SCHEMA" | "DATABASE";
  current: string;
  title: string;
  detail: string;
  onChange: (value: "COLUMN" | "SCHEMA" | "DATABASE") => void;
}) {
  return (
    <label className="choice">
      <input
        type="radio"
        name="mode"
        checked={current === value}
        onChange={() => onChange(value)}
      />
      <span>
        <span className="title-3">{title}</span>
        <span className="body-6">{detail}</span>
      </span>
    </label>
  );
}

export function TenantConfigPage() {
  const { me } = useOutletContext<Gate>();
  const { code = "" } = useParams();
  const [tenant, setTenant] = useState<TenantProfile | null>(null);
  const [name, setName] = useState("");
  const [status, setStatus] = useState("ENABLED");
  const [error, setError] = useState("");
  const [saved, setSaved] = useState("");
  const [pending, setPending] = useState(false);

  useEffect(() => {
    const session = readSession();
    if (!session) {
      return;
    }
    request<TenantProfile[]>("/api/platform/tenants", session)
      .then((rows) => {
        const found = rows.find((item) => item.code === code);
        if (!found) {
          setError("没有这个租户。");
          return;
        }
        setTenant(found);
        setName(found.name);
        setStatus(found.status);
      })
      .catch((ex: unknown) => setError(ex instanceof ApiError ? ex.message : "加载失败。"));
  }, [code]);

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    const session = readSession();
    if (!session || !name.trim()) {
      setError("名称不能为空。");
      return;
    }
    setPending(true);
    setSaved("");
    setError("");
    try {
      const updated = await request<TenantProfile>(`/api/platform/tenants/${code}`, {
        method: "PUT",
        token: session.token,
        tenantCode: session.tenantCode,
        body: { name: name.trim(), status },
      });
      setTenant(updated);
      setSaved("已保存。");
    } catch (ex) {
      setError(ex instanceof ApiError ? ex.message : "保存失败。");
    } finally {
      setPending(false);
    }
  }

  return (
    <Shell portal="platform" me={me}>
      <header className="page-head">
        <div>
          <h1 className="title-1">配置 {code}</h1>
          <p className="body-6">名称和启停可以改。隔离方式和数据位置保持原样。</p>
        </div>
        <Link className="text-link" to="/platform">
          返回列表
        </Link>
      </header>
      {!tenant && !error ? <div className="skeleton" /> : null}
      {error && !tenant ? <Notice>{error}</Notice> : null}
      {tenant ? (
        <form className="card stack" onSubmit={(event) => void onSubmit(event)}>
          <p className="body-6">
            {modeName(tenant.mode)}。{modeExplain(tenant.mode, tenant.schemaName)}
            {tenant.datasourceKey ? ` 数据源 ${tenant.datasourceKey}。` : ""}
          </p>
          <Field label="企业名称">
            <input value={name} onChange={(event) => setName(event.target.value)} />
          </Field>
          <Field label="状态">
            <select
              value={status}
              disabled={tenant.code === "default"}
              onChange={(event) => setStatus(event.target.value)}
            >
              <option value="ENABLED">启用</option>
              <option value="DISABLED">停用</option>
            </select>
          </Field>
          {tenant.code === "default" ? <p className="caption-4">默认租户不能停用。</p> : null}
          {error ? <Notice>{error}</Notice> : null}
          {saved ? <Notice tone="ok">{saved}</Notice> : null}
          <button className="button" type="submit" disabled={pending}>
            {pending ? "正在保存" : "保存"}
          </button>
        </form>
      ) : null}
    </Shell>
  );
}
