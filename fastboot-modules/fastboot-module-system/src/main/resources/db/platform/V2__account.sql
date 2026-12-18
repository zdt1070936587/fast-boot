create table sys_account (
    id bigserial primary key,
    username varchar(64) not null unique,
    email varchar(128) unique,
    phone varchar(20) unique,
    password_hash varchar(100) not null,
    nickname varchar(64) not null,
    status varchar(16) not null default 'ENABLED',
    created_at timestamptz not null default now()
);

create table sys_account_tenant (
    account_id bigint not null references sys_account (id),
    tenant_id bigint not null references sys_tenant (id),
    user_id bigint not null,
    created_at timestamptz not null default now(),
    primary key (account_id, tenant_id)
);
