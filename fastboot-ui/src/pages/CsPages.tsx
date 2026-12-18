import { useEffect, useState, type FormEvent } from "react";
import { useOutletContext } from "react-router-dom";
import { ApiError, request } from "../api";
import { formatTime } from "../labels";
import { readSession } from "../session";
import type { Me } from "../types";
import { Field, Notice, Shell } from "../ui";

type Gate = { me: Me };

type Scene = "PRESALE" | "AFTERSALE";

type ReferenceItem = {
  id: number;
  scene: Scene;
  title: string;
  content: string;
  createdAt: string;
};

type AskResult = {
  text: string;
  handoff: boolean;
  scene: string;
};

function sceneName(scene: string) {
  if (scene === "PRESALE") {
    return "售前";
  }
  if (scene === "AFTERSALE") {
    return "售后";
  }
  return "未判断";
}

export function ConsoleReferences() {
  const { me } = useOutletContext<Gate>();
  const [items, setItems] = useState<ReferenceItem[] | null>(null);
  const [scene, setScene] = useState<Scene>("PRESALE");
  const [title, setTitle] = useState("");
  const [content, setContent] = useState("");
  const [message, setMessage] = useState("");
  const [answer, setAnswer] = useState<AskResult | null>(null);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [pending, setPending] = useState(false);

  function load() {
    const session = readSession();
    if (!session) {
      return;
    }
    request<ReferenceItem[]>("/api/cs/references", session)
      .then((rows) => {
        setItems(rows);
        setError("");
      })
      .catch((ex: unknown) => setError(ex instanceof ApiError ? ex.message : "资料加载失败。"));
  }

  useEffect(() => {
    load();
  }, []);

  async function onAdd(event: FormEvent) {
    event.preventDefault();
    if (!title.trim() || !content.trim()) {
      setError("请填写标题和参考内容。");
      return;
    }
    const session = readSession();
    if (!session) {
      return;
    }
    setPending(true);
    setError("");
    setNotice("");
    try {
      await request("/api/cs/references", {
        method: "POST",
        token: session.token,
        tenantCode: session.tenantCode,
        body: { scene, title: title.trim(), content: content.trim() },
      });
      setTitle("");
      setContent("");
      setNotice("已添加。下一句回复会用到这条资料。");
      load();
    } catch (ex) {
      setError(ex instanceof ApiError ? ex.message : "添加失败。");
    } finally {
      setPending(false);
    }
  }

  async function onDelete(id: number) {
    const session = readSession();
    if (!session) {
      return;
    }
    setPending(true);
    setError("");
    setNotice("");
    try {
      await request(`/api/cs/references/${id}`, {
        method: "DELETE",
        token: session.token,
        tenantCode: session.tenantCode,
      });
      setNotice("已删除。这条资料不再参与回复。");
      load();
    } catch (ex) {
      setError(ex instanceof ApiError ? ex.message : "删除失败。");
    } finally {
      setPending(false);
    }
  }

  async function onAsk(event: FormEvent) {
    event.preventDefault();
    if (!message.trim()) {
      setError("请先写一句客户的话。");
      return;
    }
    const session = readSession();
    if (!session) {
      return;
    }
    setPending(true);
    setError("");
    setAnswer(null);
    try {
      const result = await request<AskResult>("/api/cs/replies", {
        method: "POST",
        token: session.token,
        tenantCode: session.tenantCode,
        body: { text: message.trim() },
      });
      setAnswer(result);
    } catch (ex) {
      setError(ex instanceof ApiError ? ex.message : "回复失败。");
    } finally {
      setPending(false);
    }
  }

  return (
    <Shell portal="console" me={me}>
      <header className="page-head">
        <div>
          <h1 className="title-1">客服资料</h1>
          <p className="body-6">售前和售后分开维护。添加或删除后，下一句客户消息就按最新资料回复。</p>
        </div>
      </header>
      {error ? <Notice>{error}</Notice> : null}
      {notice ? <Notice tone="ok">{notice}</Notice> : null}
      <form className="card stack" onSubmit={(event) => void onAdd(event)}>
        <Field label="场景">
          <select value={scene} onChange={(event) => setScene(event.target.value as Scene)}>
            <option value="PRESALE">售前</option>
            <option value="AFTERSALE">售后</option>
          </select>
        </Field>
        <Field label="标题">
          <input value={title} onChange={(event) => setTitle(event.target.value)} />
        </Field>
        <Field label="参考内容">
          <textarea value={content} onChange={(event) => setContent(event.target.value)} />
        </Field>
        <button className="button" type="submit" disabled={pending}>
          {pending ? "正在保存" : "添加"}
        </button>
      </form>
      <section className="list">
        {items === null ? <div className="skeleton" /> : null}
        {items && items.length === 0 ? (
          <article className="card">
            <h2 className="title-3">还没有参考资料</h2>
            <p className="body-6">没有资料时，具体的租金、库存和订单问题会转人工。</p>
          </article>
        ) : null}
        {items?.map((item) => (
          <article className="card tenant" key={item.id}>
            <div className="stack">
              <div className="meta">
                <span className="pill">{sceneName(item.scene)}</span>
                <span className="caption-4">{formatTime(item.createdAt)}</span>
              </div>
              <h2 className="title-3">{item.title}</h2>
              <p className="body-6">{item.content}</p>
            </div>
            <button className="button danger" type="button" disabled={pending} onClick={() => void onDelete(item.id)}>
              删除
            </button>
          </article>
        ))}
      </section>
      <form className="card stack" onSubmit={(event) => void onAsk(event)}>
        <h2 className="title-3">试一句</h2>
        <Field label="客户这句话">
          <textarea value={message} onChange={(event) => setMessage(event.target.value)} />
        </Field>
        <button className="button" type="submit" disabled={pending}>
          {pending ? "正在回复" : "生成回复"}
        </button>
        {answer ? (
          <div className="stack">
            <p className="body-3">{answer.text}</p>
            <p className="caption-4">
              {sceneName(answer.scene)}
              {answer.handoff ? "，转人工" : "，可直接回复"}
            </p>
          </div>
        ) : null}
      </form>
    </Shell>
  );
}
