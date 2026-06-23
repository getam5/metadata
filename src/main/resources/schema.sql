drop view if exists meta_column_dictionary;
drop view if exists meta_index_dictionary;
drop view if exists meta_constraint_dictionary;
drop view if exists meta_table_summary;
drop table if exists sample_all_col_comments;
drop table if exists sample_all_cons_columns;
drop table if exists sample_all_constraints;
drop table if exists sample_all_ind_columns;
drop table if exists sample_all_indexes;
drop table if exists sample_all_tab_columns;
drop table if exists sample_all_tab_comments;
drop table if exists sample_all_tables;
drop table if exists meta_index_info;
drop table if exists meta_constraint_info;
drop table if exists meta_column_info;
drop table if exists meta_table_info;
drop table if exists meta_change_history;
drop table if exists meta_comment_audit;
drop table if exists meta_migration_execution_log;
drop table if exists meta_column_comment_override;
drop table if exists meta_standard_term_audit;
drop table if exists meta_standard_term;
drop table if exists meta_user_role;
drop table if exists meta_role;
drop table if exists meta_user;
drop table if exists meta_target_schema;
drop table if exists meta_batch_run;
drop sequence if exists meta_batch_run_seq;
drop sequence if exists meta_change_history_seq;
drop sequence if exists meta_comment_audit_seq;
drop sequence if exists meta_migration_execution_seq;
drop sequence if exists meta_standard_term_audit_seq;

create sequence meta_batch_run_seq start with 1 increment by 1;
create sequence meta_change_history_seq start with 1 increment by 1;
create sequence meta_comment_audit_seq start with 1 increment by 1;
create sequence meta_migration_execution_seq start with 1 increment by 1;
create sequence meta_standard_term_audit_seq start with 1 increment by 1;

create table meta_batch_run (
    run_id number not null,
    run_dtm timestamp default current_timestamp not null,
    completed_dtm timestamp,
    target_owner varchar2(4000),
    status varchar2(20) not null,
    table_count number default 0 not null,
    column_count number default 0 not null,
    message varchar2(4000),
    constraint pk_meta_batch_run primary key (run_id)
);

create table meta_target_schema (
    owner varchar2(30) not null,
    enabled varchar2(1) default 'Y' not null,
    description varchar2(500),
    created_dtm timestamp default current_timestamp not null,
    constraint pk_meta_target_schema primary key (owner)
);

create table meta_table_info (
    run_id number not null,
    owner varchar2(30) not null,
    table_name varchar2(128) not null,
    table_comment varchar2(4000),
    tablespace_name varchar2(128),
    num_rows number,
    last_analyzed timestamp,
    constraint pk_meta_table_info primary key (run_id, owner, table_name)
);

create table meta_column_info (
    run_id number not null,
    owner varchar2(30) not null,
    table_name varchar2(128) not null,
    table_comment varchar2(4000),
    column_id number not null,
    column_name varchar2(128) not null,
    column_comment varchar2(4000),
    data_type varchar2(106) not null,
    data_length number,
    data_precision number,
    data_scale number,
    nullable varchar2(1) not null,
    data_default varchar2(4000),
    primary_key varchar2(1) default 'N' not null,
    foreign_key varchar2(1) default 'N' not null,
    constraint pk_meta_column_info primary key (run_id, owner, table_name, column_name)
);

create table meta_constraint_info (
    run_id number not null,
    owner varchar2(30) not null,
    table_name varchar2(128) not null,
    constraint_name varchar2(128) not null,
    constraint_type varchar2(1) not null,
    column_name varchar2(128) not null,
    position number,
    referenced_owner varchar2(30),
    referenced_constraint_name varchar2(128),
    referenced_table_name varchar2(128),
    referenced_column_name varchar2(128),
    constraint pk_meta_constraint_info primary key (run_id, owner, constraint_name, column_name)
);

create table meta_index_info (
    run_id number not null,
    owner varchar2(30) not null,
    table_name varchar2(128) not null,
    index_name varchar2(128) not null,
    uniqueness varchar2(20),
    column_name varchar2(128) not null,
    column_position number,
    constraint pk_meta_index_info primary key (run_id, owner, index_name, column_name)
);

create table meta_change_history (
    change_id number not null,
    run_id number not null,
    owner varchar2(30) not null,
    table_name varchar2(128) not null,
    column_name varchar2(128),
    change_type varchar2(50) not null,
    before_value varchar2(4000),
    after_value varchar2(4000),
    change_dtm timestamp default current_timestamp not null,
    constraint pk_meta_change_history primary key (change_id)
);

create table meta_column_comment_override (
    owner varchar2(30) not null,
    table_name varchar2(128) not null,
    column_name varchar2(128) not null,
    display_column_name varchar2(128),
    column_comment varchar2(4000),
    migration_status varchar2(20) default 'PENDING' not null,
    migration_status_by varchar2(50),
    migration_status_dtm timestamp,
    migration_note varchar2(1000),
    updated_by varchar2(50) not null,
    updated_dtm timestamp default current_timestamp not null,
    constraint pk_meta_column_comment_override primary key (owner, table_name, column_name)
);

create table meta_comment_audit (
    audit_id number not null,
    owner varchar2(30) not null,
    table_name varchar2(128) not null,
    column_name varchar2(128) not null,
    before_display_column_name varchar2(128),
    after_display_column_name varchar2(128),
    before_column_comment varchar2(4000),
    after_column_comment varchar2(4000),
    updated_by varchar2(50) not null,
    updated_dtm timestamp default current_timestamp not null,
    constraint pk_meta_comment_audit primary key (audit_id)
);

create table meta_migration_execution_log (
    execution_id number not null,
    owner varchar2(30) not null,
    table_name varchar2(128) not null,
    column_name varchar2(128) not null,
    execution_result varchar2(20) not null,
    execution_message varchar2(1000),
    executed_by varchar2(50) not null,
    executed_dtm timestamp default current_timestamp not null,
    constraint pk_meta_migration_execution_log primary key (execution_id)
);

create table meta_standard_term (
    term_name varchar2(50) not null,
    abbreviation varchar2(30),
    description varchar2(500),
    enabled varchar2(1) default 'Y' not null,
    created_dtm timestamp default current_timestamp not null,
    updated_dtm timestamp,
    constraint pk_meta_standard_term primary key (term_name)
);

create table meta_standard_term_audit (
    audit_id number not null,
    action_type varchar2(20) not null,
    term_name varchar2(50) not null,
    before_abbreviation varchar2(30),
    after_abbreviation varchar2(30),
    before_description varchar2(500),
    after_description varchar2(500),
    before_enabled varchar2(1),
    after_enabled varchar2(1),
    updated_by varchar2(50) not null,
    updated_dtm timestamp default current_timestamp not null,
    constraint pk_meta_standard_term_audit primary key (audit_id)
);

create table meta_user (
    user_id varchar2(50) not null,
    user_name varchar2(100) not null,
    password varchar2(200) not null,
    email varchar2(200),
    dept_name varchar2(100),
    enabled varchar2(1) default 'Y' not null,
    created_dtm timestamp default current_timestamp not null,
    updated_dtm timestamp,
    constraint pk_meta_user primary key (user_id)
);

create table meta_role (
    role_id varchar2(50) not null,
    role_name varchar2(100) not null,
    description varchar2(500),
    created_dtm timestamp default current_timestamp not null,
    constraint pk_meta_role primary key (role_id)
);

create table meta_user_role (
    user_id varchar2(50) not null,
    role_id varchar2(50) not null,
    created_dtm timestamp default current_timestamp not null,
    constraint pk_meta_user_role primary key (user_id, role_id)
);

create view meta_table_summary as
select
    t.owner,
    t.table_name,
    t.table_comment,
    count(c.column_name) as column_count,
    case when sum(case when c.primary_key = 'Y' then 1 else 0 end) > 0 then 'Y' else 'N' end as has_primary_key,
    t.tablespace_name,
    t.num_rows,
    t.last_analyzed,
    sum(case when c.column_comment is null or trim(c.column_comment) = '' then 1 else 0 end) as missing_column_comment_count
from meta_table_info t
join (
    select max(run_id) as run_id
    from meta_batch_run
    where status = 'SUCCESS'
) latest
    on latest.run_id = t.run_id
left join meta_column_info c
    on c.run_id = t.run_id
   and c.owner = t.owner
   and c.table_name = t.table_name
group by t.owner, t.table_name, t.table_comment, t.tablespace_name, t.num_rows, t.last_analyzed;

create view meta_column_dictionary as
select
    c.owner,
    c.table_name,
    t.table_comment,
    c.column_id,
    c.column_name as physical_column_name,
    coalesce(o.display_column_name, c.column_name) as column_name,
    coalesce(o.column_comment, c.column_comment) as column_comment,
    c.column_comment as source_column_comment,
    case when o.column_name is null then 'N' else 'Y' end as override_yn,
    c.data_type,
    c.data_length,
    c.data_precision,
    c.data_scale,
    c.nullable,
    c.data_default,
    c.primary_key,
    c.foreign_key
from meta_column_info c
join meta_table_info t
    on t.run_id = c.run_id
   and t.owner = c.owner
   and t.table_name = c.table_name
left join meta_column_comment_override o
    on o.owner = c.owner
   and o.table_name = c.table_name
   and o.column_name = c.column_name
join (
    select max(run_id) as run_id
    from meta_batch_run
    where status = 'SUCCESS'
) latest
    on latest.run_id = c.run_id;

create view meta_constraint_dictionary as
select
    c.owner,
    c.table_name,
    c.constraint_name,
    c.constraint_type,
    c.column_name,
    c.position,
    c.referenced_owner,
    c.referenced_constraint_name,
    c.referenced_table_name,
    c.referenced_column_name
from meta_constraint_info c
join (
    select max(run_id) as run_id
    from meta_batch_run
    where status = 'SUCCESS'
) latest
    on latest.run_id = c.run_id;

create view meta_index_dictionary as
select
    i.owner,
    i.table_name,
    i.index_name,
    i.uniqueness,
    i.column_name,
    i.column_position
from meta_index_info i
join (
    select max(run_id) as run_id
    from meta_batch_run
    where status = 'SUCCESS'
) latest
    on latest.run_id = i.run_id;

create table sample_all_tables (
    owner varchar2(30) not null,
    table_name varchar2(128) not null,
    tablespace_name varchar2(128),
    num_rows number,
    last_analyzed timestamp,
    constraint pk_sample_all_tables primary key (owner, table_name)
);

create table sample_all_tab_comments (
    owner varchar2(30) not null,
    table_name varchar2(128) not null,
    comments varchar2(4000),
    constraint pk_sample_all_tab_comments primary key (owner, table_name)
);

create table sample_all_tab_columns (
    owner varchar2(30) not null,
    table_name varchar2(128) not null,
    column_name varchar2(128) not null,
    column_id number not null,
    data_type varchar2(106) not null,
    data_length number,
    data_precision number,
    data_scale number,
    nullable varchar2(1) not null,
    data_default varchar2(4000),
    constraint pk_sample_all_tab_columns primary key (owner, table_name, column_name)
);

create table sample_all_col_comments (
    owner varchar2(30) not null,
    table_name varchar2(128) not null,
    column_name varchar2(128) not null,
    comments varchar2(4000),
    constraint pk_sample_all_col_comments primary key (owner, table_name, column_name)
);

create table sample_all_constraints (
    owner varchar2(30) not null,
    constraint_name varchar2(128) not null,
    constraint_type varchar2(1) not null,
    table_name varchar2(128) not null,
    r_owner varchar2(30),
    r_constraint_name varchar2(128),
    constraint pk_sample_all_constraints primary key (owner, constraint_name)
);

create table sample_all_cons_columns (
    owner varchar2(30) not null,
    constraint_name varchar2(128) not null,
    table_name varchar2(128) not null,
    column_name varchar2(128) not null,
    position number not null,
    constraint pk_sample_all_cons_columns primary key (owner, constraint_name, column_name)
);

create table sample_all_indexes (
    owner varchar2(30) not null,
    index_name varchar2(128) not null,
    table_name varchar2(128) not null,
    uniqueness varchar2(20),
    constraint pk_sample_all_indexes primary key (owner, index_name)
);

create table sample_all_ind_columns (
    index_owner varchar2(30) not null,
    index_name varchar2(128) not null,
    table_owner varchar2(30) not null,
    table_name varchar2(128) not null,
    column_name varchar2(128) not null,
    column_position number not null,
    constraint pk_sample_all_ind_columns primary key (index_owner, index_name, column_name)
);
