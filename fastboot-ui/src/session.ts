export type Portal = "platform" | "console";

export type Session = {
  token: string;
  tenantCode: string;
};

const key = "fb.session";

export function readSession(): Session | null {
  const raw = localStorage.getItem(key);
  if (!raw) {
    return null;
  }
  try {
    const parsed = JSON.parse(raw) as Session;
    if (!parsed.token || !parsed.tenantCode) {
      return null;
    }
    return parsed;
  } catch {
    return null;
  }
}

export function writeSession(session: Session) {
  localStorage.setItem(key, JSON.stringify(session));
  localStorage.removeItem("fb.platform.session");
  localStorage.removeItem("fb.console.session");
}

export function clearSession() {
  localStorage.removeItem(key);
  localStorage.removeItem("fb.platform.session");
  localStorage.removeItem("fb.console.session");
}
