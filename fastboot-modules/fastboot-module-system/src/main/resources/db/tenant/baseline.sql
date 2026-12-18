create table if not exists sys_user (
    id bigserial primary key,
    tenant_id bigint not null,
    username varchar(64) not null,
    password_hash varchar(100) not null,
    nickname varchar(64) not null,
    platform_admin boolean not null default false,
    status varchar(16) not null default 'ENABLED',
    created_at timestamptz not null default now(),
    unique (tenant_id, username)
);

create table if not exists cs_reference (
    id bigserial primary key,
    tenant_id bigint not null,
    scene varchar(16) not null,
    title varchar(80) not null,
    content varchar(2000) not null,
    created_at timestamptz not null default now()
);
