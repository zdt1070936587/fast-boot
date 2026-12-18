import { useOutletContext } from "react-router-dom";
import { modeExplain, modeName } from "../labels";
import type { Me } from "../types";
import { Shell } from "../ui";

type Gate = { me: Me };

export function ConsoleHome() {
  const { me } = useOutletContext<Gate>();
  return (
    <Shell portal="console" me={me}>
      <header className="page-head">
        <div>
          <h1 className="title-1">{me.nickname || me.tenantCode}</h1>
          <p className="body-6">当前登录的是企业端。业务模块会接在这个工作台上。</p>
        </div>
      </header>
      <section className="facts">
        <article className="card">
          <p className="caption-4">租户编码</p>
          <h2 className="title-1">{me.tenantCode}</h2>
        </article>
        <article className="card">
          <p className="caption-4">隔离方式</p>
          <h2 className="title-1">{modeName(me.isolationMode)}</h2>
          <p className="body-6">{modeExplain(me.isolationMode, me.schemaName)}</p>
        </article>
        <article className="card">
          <p className="caption-4">当前账号</p>
          <h2 className="title-1">{me.username}</h2>
          <p className="body-6">{me.nickname}</p>
        </article>
      </section>
    </Shell>
  );
}

export function ConsoleAccount() {
  const { me } = useOutletContext<Gate>();
  return (
    <Shell portal="console" me={me}>
      <header className="page-head">
        <div>
          <h1 className="title-1">账号</h1>
          <p className="body-6">这些信息来自当前登录会话。</p>
        </div>
      </header>
      <section className="card stack">
        <p className="body-3">昵称 {me.nickname}</p>
        <p className="body-6">账号 {me.username}</p>
        <p className="body-6">用户编号 {me.userId}</p>
        <p className="body-6">租户编号 {me.tenantId}</p>
      </section>
    </Shell>
  );
}
