export type Me = {
  userId: number;
  username: string;
  nickname: string;
  platformAdmin: boolean;
  tenantId: number;
  tenantCode: string;
  isolationMode: string;
  schemaName: string;
};

export type TenantChoice = {
  code: string;
  name: string;
  mode: string;
};

export type LoginResult = {
  entered: boolean;
  tokenValue: string | null;
  tenantCode: string | null;
  isolationMode: string | null;
  platformAdmin: boolean | null;
  chooseToken: string | null;
  tenants: TenantChoice[];
};

export type TenantProfile = {
  id: number;
  code: string;
  name: string;
  mode: string;
  schemaName: string;
  datasourceKey: string | null;
  status: string;
  createdAt: string;
};

export type CreatedTenant = {
  id: number;
  code: string;
  name: string;
  mode: string;
  schemaName: string;
  datasourceKey: string | null;
};
