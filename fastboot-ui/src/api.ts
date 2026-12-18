export class ApiError extends Error {
  status: number;

  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

type Envelope<T> = {
  code: number;
  message: string;
  data: T;
};

export async function request<T>(
  path: string,
  options: {
    method?: string;
    body?: unknown;
    token?: string;
    tenantCode?: string;
  } = {},
): Promise<T> {
  const headers: Record<string, string> = { Accept: "application/json" };
  if (options.body !== undefined) {
    headers["Content-Type"] = "application/json";
  }
  if (options.token) {
    headers.Authorization = `Bearer ${options.token}`;
  }
  if (options.tenantCode) {
    headers["X-Tenant-Code"] = options.tenantCode;
  }
  let response: Response;
  try {
    response = await fetch(path, {
      method: options.method ?? "GET",
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
    });
  } catch {
    throw new ApiError(0, "连不上服务。先启动后端，再刷新这个页面。");
  }
  const payload = (await response.json().catch(() => null)) as Envelope<T> | null;
  if (!payload) {
    throw new ApiError(response.status, "服务没有返回结果。");
  }
  if (!response.ok || payload.code !== 0) {
    throw new ApiError(payload.code || response.status, payload.message || "请求失败");
  }
  return payload.data;
}
