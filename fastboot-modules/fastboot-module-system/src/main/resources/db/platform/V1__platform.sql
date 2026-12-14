create table sys_tenant (
    id bigserial primary key,
    code varchar(64) not null unique,
    name varchar(128) not null,
    isolation_mode varchar(16) not null,
    schema_name varchar(64) not null,
    datasource_key varchar(64),
    status varchar(16) not null,
    created_at timestamptz not null default now()
);

create table sys_tenant_datasource (
    id bigserial primary key,
    tenant_id bigint not null unique references sys_tenant (id),
    datasource_key varchar(64) not null unique,
    jdbc_url varchar(512) not null,
    username varchar(128) not null,
    password varchar(256) not null,
    pool_max integer not null,
    status varchar(16) not null,
    created_at timestamptz not null default now()
);

insert into sys_tenant (code, name, isolation_mode, schema_name, status)
values ('default', '默认租户', 'COLUMN', 'public', 'ENABLED');
