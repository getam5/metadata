insert into meta_target_schema (owner, enabled, description)
values ('HR', 'Y', '인사 샘플 스키마');

insert into meta_target_schema (owner, enabled, description)
values ('SALES', 'Y', '영업 샘플 스키마');

insert into meta_role (role_id, role_name, description)
values ('ADMIN', '관리자', '시스템 전체 관리 권한');

insert into meta_role (role_id, role_name, description)
values ('USER', '사용자', '데이터 사전 조회 권한');

insert into meta_standard_term (term_name, abbreviation, description, enabled)
values ('EMPLOYEE', 'EMP', '직원', 'Y');
insert into meta_standard_term (term_name, abbreviation, description, enabled)
values ('DEPARTMENT', 'DEPT', '부서', 'Y');
insert into meta_standard_term (term_name, abbreviation, description, enabled)
values ('CUSTOMER', 'CUST', '고객', 'Y');
insert into meta_standard_term (term_name, abbreviation, description, enabled)
values ('ORDER', 'ORD', '주문', 'Y');
insert into meta_standard_term (term_name, abbreviation, description, enabled)
values ('PRODUCT', 'PRD', '상품', 'Y');
insert into meta_standard_term (term_name, abbreviation, description, enabled)
values ('NAME', 'NM', '이름', 'Y');
insert into meta_standard_term (term_name, abbreviation, description, enabled)
values ('ID', 'ID', '식별자', 'Y');
insert into meta_standard_term (term_name, abbreviation, description, enabled)
values ('DATE', 'DT', '일자', 'Y');
insert into meta_standard_term (term_name, abbreviation, description, enabled)
values ('DTM', 'DTM', '일시', 'Y');
insert into meta_standard_term (term_name, abbreviation, description, enabled)
values ('EMAIL', 'EMAIL', '이메일', 'Y');
insert into meta_standard_term (term_name, abbreviation, description, enabled)
values ('LINE', 'LINE', '라인', 'Y');
insert into meta_standard_term (term_name, abbreviation, description, enabled)
values ('NO', 'NO', '번호', 'Y');
insert into meta_standard_term (term_name, abbreviation, description, enabled)
values ('QTY', 'QTY', '수량', 'Y');

insert into meta_batch_run (run_id, run_dtm, completed_dtm, target_owner, status, table_count, column_count, message)
values (next value for meta_batch_run_seq, timestamp '2026-06-17 02:00:00', timestamp '2026-06-17 02:00:03', 'HR,SALES', 'SUCCESS', 4, 13, '초기 샘플 스냅샷');

insert into sample_all_tables (owner, table_name, tablespace_name, num_rows, last_analyzed)
values ('HR', 'EMPLOYEES', 'USERS', 120, timestamp '2026-06-18 02:00:00');

insert into sample_all_tables (owner, table_name, tablespace_name, num_rows, last_analyzed)
values ('HR', 'DEPARTMENTS', 'USERS', 27, timestamp '2026-06-17 02:00:00');

insert into sample_all_tables (owner, table_name, tablespace_name, num_rows, last_analyzed)
values ('SALES', 'ORDERS', 'DATA', 15820, timestamp '2026-06-17 02:05:00');

insert into sample_all_tables (owner, table_name, tablespace_name, num_rows, last_analyzed)
values ('SALES', 'ORDER_ITEMS', 'DATA', 48210, timestamp '2026-06-17 02:05:00');

insert into sample_all_tables (owner, table_name, tablespace_name, num_rows, last_analyzed)
values ('SALES', 'CUSTOMERS', 'DATA', 3200, timestamp '2026-06-18 02:05:00');

insert into sample_all_tab_comments (owner, table_name, comments)
values ('HR', 'EMPLOYEES', '직원 마스터 정보');

insert into sample_all_tab_comments (owner, table_name, comments)
values ('HR', 'DEPARTMENTS', '부서 기본 정보');

insert into sample_all_tab_comments (owner, table_name, comments)
values ('SALES', 'ORDERS', '주문 헤더');

insert into sample_all_tab_comments (owner, table_name, comments)
values ('SALES', 'ORDER_ITEMS', null);

insert into sample_all_tab_comments (owner, table_name, comments)
values ('SALES', 'CUSTOMERS', '고객 기본 정보');

insert into sample_all_tab_columns (owner, table_name, column_name, column_id, data_type, data_length, data_precision, data_scale, nullable, data_default)
values ('HR', 'EMPLOYEES', 'EMPLOYEE_ID', 1, 'NUMBER', 22, 10, 0, 'N', null);
insert into sample_all_tab_columns (owner, table_name, column_name, column_id, data_type, data_length, data_precision, data_scale, nullable, data_default)
values ('HR', 'EMPLOYEES', 'EMPLOYEE_NAME', 2, 'VARCHAR2', 150, null, null, 'N', null);
insert into sample_all_tab_columns (owner, table_name, column_name, column_id, data_type, data_length, data_precision, data_scale, nullable, data_default)
values ('HR', 'EMPLOYEES', 'DEPARTMENT_ID', 3, 'NUMBER', 22, 10, 0, 'Y', null);
insert into sample_all_tab_columns (owner, table_name, column_name, column_id, data_type, data_length, data_precision, data_scale, nullable, data_default)
values ('HR', 'EMPLOYEES', 'HIRE_DATE', 4, 'DATE', 7, null, null, 'N', null);
insert into sample_all_tab_columns (owner, table_name, column_name, column_id, data_type, data_length, data_precision, data_scale, nullable, data_default)
values ('HR', 'EMPLOYEES', 'EMAIL', 5, 'VARCHAR2', 200, null, null, 'Y', null);
insert into sample_all_tab_columns (owner, table_name, column_name, column_id, data_type, data_length, data_precision, data_scale, nullable, data_default)
values ('HR', 'DEPARTMENTS', 'DEPARTMENT_ID', 1, 'NUMBER', 22, 10, 0, 'N', null);
insert into sample_all_tab_columns (owner, table_name, column_name, column_id, data_type, data_length, data_precision, data_scale, nullable, data_default)
values ('HR', 'DEPARTMENTS', 'DEPARTMENT_NAME', 2, 'VARCHAR2', 100, null, null, 'N', null);
insert into sample_all_tab_columns (owner, table_name, column_name, column_id, data_type, data_length, data_precision, data_scale, nullable, data_default)
values ('SALES', 'ORDERS', 'ORDER_ID', 1, 'NUMBER', 22, 12, 0, 'N', null);
insert into sample_all_tab_columns (owner, table_name, column_name, column_id, data_type, data_length, data_precision, data_scale, nullable, data_default)
values ('SALES', 'ORDERS', 'CUSTOMER_ID', 2, 'NUMBER', 22, 12, 0, 'N', null);
insert into sample_all_tab_columns (owner, table_name, column_name, column_id, data_type, data_length, data_precision, data_scale, nullable, data_default)
values ('SALES', 'ORDERS', 'ORDER_DTM', 3, 'TIMESTAMP', 11, null, null, 'N', null);
insert into sample_all_tab_columns (owner, table_name, column_name, column_id, data_type, data_length, data_precision, data_scale, nullable, data_default)
values ('SALES', 'ORDER_ITEMS', 'ORDER_ID', 1, 'NUMBER', 22, 12, 0, 'N', null);
insert into sample_all_tab_columns (owner, table_name, column_name, column_id, data_type, data_length, data_precision, data_scale, nullable, data_default)
values ('SALES', 'ORDER_ITEMS', 'LINE_NO', 2, 'NUMBER', 22, 5, 0, 'N', null);
insert into sample_all_tab_columns (owner, table_name, column_name, column_id, data_type, data_length, data_precision, data_scale, nullable, data_default)
values ('SALES', 'ORDER_ITEMS', 'PRODUCT_ID', 3, 'NUMBER', 22, 12, 0, 'N', null);
insert into sample_all_tab_columns (owner, table_name, column_name, column_id, data_type, data_length, data_precision, data_scale, nullable, data_default)
values ('SALES', 'ORDER_ITEMS', 'ORDER_QTY', 4, 'NUMBER', 22, 10, 0, 'N', '1');
insert into sample_all_tab_columns (owner, table_name, column_name, column_id, data_type, data_length, data_precision, data_scale, nullable, data_default)
values ('SALES', 'CUSTOMERS', 'CUSTOMER_ID', 1, 'NUMBER', 22, 12, 0, 'N', null);
insert into sample_all_tab_columns (owner, table_name, column_name, column_id, data_type, data_length, data_precision, data_scale, nullable, data_default)
values ('SALES', 'CUSTOMERS', 'CUSTOMER_NAME', 2, 'VARCHAR2', 200, null, null, 'N', null);

insert into sample_all_col_comments (owner, table_name, column_name, comments)
values ('HR', 'EMPLOYEES', 'EMPLOYEE_ID', '직원 ID');
insert into sample_all_col_comments (owner, table_name, column_name, comments)
values ('HR', 'EMPLOYEES', 'EMPLOYEE_NAME', '직원 성명');
insert into sample_all_col_comments (owner, table_name, column_name, comments)
values ('HR', 'EMPLOYEES', 'DEPARTMENT_ID', '부서 ID');
insert into sample_all_col_comments (owner, table_name, column_name, comments)
values ('HR', 'EMPLOYEES', 'HIRE_DATE', '입사일');
insert into sample_all_col_comments (owner, table_name, column_name, comments)
values ('HR', 'EMPLOYEES', 'EMAIL', '이메일');
insert into sample_all_col_comments (owner, table_name, column_name, comments)
values ('HR', 'DEPARTMENTS', 'DEPARTMENT_ID', '부서 ID');
insert into sample_all_col_comments (owner, table_name, column_name, comments)
values ('HR', 'DEPARTMENTS', 'DEPARTMENT_NAME', '부서명');
insert into sample_all_col_comments (owner, table_name, column_name, comments)
values ('SALES', 'ORDERS', 'ORDER_ID', '주문 ID');
insert into sample_all_col_comments (owner, table_name, column_name, comments)
values ('SALES', 'ORDERS', 'CUSTOMER_ID', '고객 ID');
insert into sample_all_col_comments (owner, table_name, column_name, comments)
values ('SALES', 'ORDERS', 'ORDER_DTM', '주문 일시');
insert into sample_all_col_comments (owner, table_name, column_name, comments)
values ('SALES', 'ORDER_ITEMS', 'ORDER_ID', '주문 ID');
insert into sample_all_col_comments (owner, table_name, column_name, comments)
values ('SALES', 'ORDER_ITEMS', 'LINE_NO', '주문 라인 번호');
insert into sample_all_col_comments (owner, table_name, column_name, comments)
values ('SALES', 'ORDER_ITEMS', 'PRODUCT_ID', null);
insert into sample_all_col_comments (owner, table_name, column_name, comments)
values ('SALES', 'ORDER_ITEMS', 'ORDER_QTY', '주문 수량');
insert into sample_all_col_comments (owner, table_name, column_name, comments)
values ('SALES', 'CUSTOMERS', 'CUSTOMER_ID', '고객 ID');
insert into sample_all_col_comments (owner, table_name, column_name, comments)
values ('SALES', 'CUSTOMERS', 'CUSTOMER_NAME', '고객명');

insert into sample_all_constraints (owner, constraint_name, constraint_type, table_name, r_owner, r_constraint_name)
values ('HR', 'PK_EMPLOYEES', 'P', 'EMPLOYEES', null, null);
insert into sample_all_constraints (owner, constraint_name, constraint_type, table_name, r_owner, r_constraint_name)
values ('HR', 'PK_DEPARTMENTS', 'P', 'DEPARTMENTS', null, null);
insert into sample_all_constraints (owner, constraint_name, constraint_type, table_name, r_owner, r_constraint_name)
values ('HR', 'FK_EMP_DEPT', 'R', 'EMPLOYEES', 'HR', 'PK_DEPARTMENTS');
insert into sample_all_constraints (owner, constraint_name, constraint_type, table_name, r_owner, r_constraint_name)
values ('SALES', 'PK_ORDERS', 'P', 'ORDERS', null, null);
insert into sample_all_constraints (owner, constraint_name, constraint_type, table_name, r_owner, r_constraint_name)
values ('SALES', 'PK_ORDER_ITEMS', 'P', 'ORDER_ITEMS', null, null);
insert into sample_all_constraints (owner, constraint_name, constraint_type, table_name, r_owner, r_constraint_name)
values ('SALES', 'FK_ITEM_ORDER', 'R', 'ORDER_ITEMS', 'SALES', 'PK_ORDERS');
insert into sample_all_constraints (owner, constraint_name, constraint_type, table_name, r_owner, r_constraint_name)
values ('SALES', 'PK_CUSTOMERS', 'P', 'CUSTOMERS', null, null);

insert into sample_all_cons_columns (owner, constraint_name, table_name, column_name, position)
values ('HR', 'PK_EMPLOYEES', 'EMPLOYEES', 'EMPLOYEE_ID', 1);
insert into sample_all_cons_columns (owner, constraint_name, table_name, column_name, position)
values ('HR', 'PK_DEPARTMENTS', 'DEPARTMENTS', 'DEPARTMENT_ID', 1);
insert into sample_all_cons_columns (owner, constraint_name, table_name, column_name, position)
values ('HR', 'FK_EMP_DEPT', 'EMPLOYEES', 'DEPARTMENT_ID', 1);
insert into sample_all_cons_columns (owner, constraint_name, table_name, column_name, position)
values ('SALES', 'PK_ORDERS', 'ORDERS', 'ORDER_ID', 1);
insert into sample_all_cons_columns (owner, constraint_name, table_name, column_name, position)
values ('SALES', 'PK_ORDER_ITEMS', 'ORDER_ITEMS', 'ORDER_ID', 1);
insert into sample_all_cons_columns (owner, constraint_name, table_name, column_name, position)
values ('SALES', 'PK_ORDER_ITEMS', 'ORDER_ITEMS', 'LINE_NO', 2);
insert into sample_all_cons_columns (owner, constraint_name, table_name, column_name, position)
values ('SALES', 'FK_ITEM_ORDER', 'ORDER_ITEMS', 'ORDER_ID', 1);
insert into sample_all_cons_columns (owner, constraint_name, table_name, column_name, position)
values ('SALES', 'PK_CUSTOMERS', 'CUSTOMERS', 'CUSTOMER_ID', 1);

insert into sample_all_indexes (owner, index_name, table_name, uniqueness)
values ('HR', 'PK_EMPLOYEES', 'EMPLOYEES', 'UNIQUE');
insert into sample_all_indexes (owner, index_name, table_name, uniqueness)
values ('HR', 'PK_DEPARTMENTS', 'DEPARTMENTS', 'UNIQUE');
insert into sample_all_indexes (owner, index_name, table_name, uniqueness)
values ('HR', 'IX_EMP_DEPT', 'EMPLOYEES', 'NONUNIQUE');
insert into sample_all_indexes (owner, index_name, table_name, uniqueness)
values ('SALES', 'PK_ORDERS', 'ORDERS', 'UNIQUE');
insert into sample_all_indexes (owner, index_name, table_name, uniqueness)
values ('SALES', 'PK_ORDER_ITEMS', 'ORDER_ITEMS', 'UNIQUE');
insert into sample_all_indexes (owner, index_name, table_name, uniqueness)
values ('SALES', 'IX_ITEM_PRODUCT', 'ORDER_ITEMS', 'NONUNIQUE');
insert into sample_all_indexes (owner, index_name, table_name, uniqueness)
values ('SALES', 'PK_CUSTOMERS', 'CUSTOMERS', 'UNIQUE');

insert into sample_all_ind_columns (index_owner, index_name, table_owner, table_name, column_name, column_position)
values ('HR', 'PK_EMPLOYEES', 'HR', 'EMPLOYEES', 'EMPLOYEE_ID', 1);
insert into sample_all_ind_columns (index_owner, index_name, table_owner, table_name, column_name, column_position)
values ('HR', 'PK_DEPARTMENTS', 'HR', 'DEPARTMENTS', 'DEPARTMENT_ID', 1);
insert into sample_all_ind_columns (index_owner, index_name, table_owner, table_name, column_name, column_position)
values ('HR', 'IX_EMP_DEPT', 'HR', 'EMPLOYEES', 'DEPARTMENT_ID', 1);
insert into sample_all_ind_columns (index_owner, index_name, table_owner, table_name, column_name, column_position)
values ('SALES', 'PK_ORDERS', 'SALES', 'ORDERS', 'ORDER_ID', 1);
insert into sample_all_ind_columns (index_owner, index_name, table_owner, table_name, column_name, column_position)
values ('SALES', 'PK_ORDER_ITEMS', 'SALES', 'ORDER_ITEMS', 'ORDER_ID', 1);
insert into sample_all_ind_columns (index_owner, index_name, table_owner, table_name, column_name, column_position)
values ('SALES', 'PK_ORDER_ITEMS', 'SALES', 'ORDER_ITEMS', 'LINE_NO', 2);
insert into sample_all_ind_columns (index_owner, index_name, table_owner, table_name, column_name, column_position)
values ('SALES', 'IX_ITEM_PRODUCT', 'SALES', 'ORDER_ITEMS', 'PRODUCT_ID', 1);
insert into sample_all_ind_columns (index_owner, index_name, table_owner, table_name, column_name, column_position)
values ('SALES', 'PK_CUSTOMERS', 'SALES', 'CUSTOMERS', 'CUSTOMER_ID', 1);

insert into meta_table_info (run_id, owner, table_name, table_comment, tablespace_name, num_rows, last_analyzed)
select 1, t.owner, t.table_name, tc.comments, t.tablespace_name, t.num_rows, t.last_analyzed
from sample_all_tables t
left join sample_all_tab_comments tc
    on tc.owner = t.owner
   and tc.table_name = t.table_name;

insert into meta_column_info (
    run_id, owner, table_name, table_comment, column_id, column_name, column_comment,
    data_type, data_length, data_precision, data_scale, nullable, data_default, primary_key, foreign_key
)
select
    1,
    c.owner,
    c.table_name,
    tc.comments as table_comment,
    c.column_id,
    c.column_name,
    cc.comments as column_comment,
    c.data_type,
    c.data_length,
    c.data_precision,
    c.data_scale,
    c.nullable,
    c.data_default,
    case when pk.column_name is not null then 'Y' else 'N' end as primary_key,
    case when fk.column_name is not null then 'Y' else 'N' end as foreign_key
from sample_all_tab_columns c
left join sample_all_tab_comments tc
    on tc.owner = c.owner
   and tc.table_name = c.table_name
left join sample_all_col_comments cc
    on cc.owner = c.owner
   and cc.table_name = c.table_name
   and cc.column_name = c.column_name
left join (
    select acc.owner, acc.table_name, acc.column_name
    from sample_all_cons_columns acc
    join sample_all_constraints ac
        on ac.owner = acc.owner
       and ac.constraint_name = acc.constraint_name
    where ac.constraint_type = 'P'
) pk
    on pk.owner = c.owner
   and pk.table_name = c.table_name
   and pk.column_name = c.column_name
left join (
    select acc.owner, acc.table_name, acc.column_name
    from sample_all_cons_columns acc
    join sample_all_constraints ac
        on ac.owner = acc.owner
       and ac.constraint_name = acc.constraint_name
    where ac.constraint_type = 'R'
) fk
    on fk.owner = c.owner
   and fk.table_name = c.table_name
   and fk.column_name = c.column_name;

insert into meta_constraint_info (
    run_id, owner, table_name, constraint_name, constraint_type, column_name, position,
    referenced_owner, referenced_constraint_name, referenced_table_name, referenced_column_name
)
select
    1,
    ac.owner,
    ac.table_name,
    ac.constraint_name,
    ac.constraint_type,
    acc.column_name,
    acc.position,
    ac.r_owner,
    ac.r_constraint_name,
    rc.table_name as referenced_table_name,
    racc.column_name as referenced_column_name
from sample_all_constraints ac
join sample_all_cons_columns acc
    on acc.owner = ac.owner
   and acc.constraint_name = ac.constraint_name
   and acc.table_name = ac.table_name
left join sample_all_constraints rc
    on rc.owner = ac.r_owner
   and rc.constraint_name = ac.r_constraint_name
left join sample_all_cons_columns racc
    on racc.owner = rc.owner
   and racc.constraint_name = rc.constraint_name
   and racc.position = acc.position;

insert into meta_index_info (
    run_id, owner, table_name, index_name, uniqueness, column_name, column_position
)
select
    1,
    ai.owner,
    ai.table_name,
    ai.index_name,
    ai.uniqueness,
    aic.column_name,
    aic.column_position
from sample_all_indexes ai
join sample_all_ind_columns aic
    on aic.index_owner = ai.owner
   and aic.index_name = ai.index_name
   and aic.table_name = ai.table_name;

delete from meta_column_info
where run_id = 1
  and owner = 'SALES'
  and table_name = 'CUSTOMERS';

delete from meta_column_info
where run_id = 1
  and owner = 'HR'
  and table_name = 'EMPLOYEES'
  and column_name = 'EMAIL';

delete from meta_table_info
where run_id = 1
  and owner = 'SALES'
  and table_name = 'CUSTOMERS';

delete from meta_constraint_info
where run_id = 1
  and owner = 'SALES'
  and table_name = 'CUSTOMERS';

delete from meta_index_info
where run_id = 1
  and owner = 'SALES'
  and table_name = 'CUSTOMERS';

update meta_table_info
set table_comment = '직원 기본 정보',
    num_rows = 107,
    last_analyzed = timestamp '2026-06-17 02:00:00'
where run_id = 1
  and owner = 'HR'
  and table_name = 'EMPLOYEES';

update meta_column_info
set table_comment = '직원 기본 정보'
where run_id = 1
  and owner = 'HR'
  and table_name = 'EMPLOYEES';

update meta_column_info
set column_comment = '직원명',
    data_length = 100
where run_id = 1
  and owner = 'HR'
  and table_name = 'EMPLOYEES'
  and column_name = 'EMPLOYEE_NAME';
