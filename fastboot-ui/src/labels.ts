export function modeName(mode: string) {
  if (mode === "COLUMN") {
    return "普通";
  }
  if (mode === "SCHEMA") {
    return "VIP";
  }
  if (mode === "DATABASE") {
    return "超级 VIP";
  }
  return mode;
}

export function modeExplain(mode: string, schemaName: string) {
  if (mode === "COLUMN") {
    return "业务表在基础库 public，靠租户字段隔开。";
  }
  if (mode === "SCHEMA") {
    return `业务表在 Schema ${schemaName}。`;
  }
  if (mode === "DATABASE") {
    return "业务表在单独的数据库里。";
  }
  return schemaName;
}

export function statusName(status: string) {
  return status === "ENABLED" ? "启用" : "停用";
}

export function formatTime(value: string) {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }
  return new Intl.DateTimeFormat("zh-CN", {
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
  }).format(date);
}
