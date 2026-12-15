whenever sqlerror exit sql.sqlcode

connect / as sysdba

alter session set container = ORCLPDB1;

begin
    execute immediate 'create user METADATA_APP identified by "Metadata123!"';
exception
    when others then
        if sqlcode != -1920 then
            raise;
        end if;
end;
/

alter user METADATA_APP identified by "Metadata123!" account unlock;
grant create session, create table, create view, create sequence to METADATA_APP;
grant unlimited tablespace to METADATA_APP;
grant select any dictionary, select any table to METADATA_APP;
grant alter any table, comment any table to METADATA_APP;

begin
    execute immediate 'create user SOURCE_APP identified by "Source123!"';
exception
    when others then
        if sqlcode != -1920 then
            raise;
        end if;
end;
/

alter user SOURCE_APP identified by "Source123!" account unlock;
grant create session, create table, create sequence to SOURCE_APP;
grant unlimited tablespace to SOURCE_APP;

begin
    execute immediate q'[
        create table SOURCE_APP.DEPARTMENTS (
            DEPARTMENT_ID number(10) not null,
            DEPARTMENT_NAME varchar2(100) not null,
            constraint PK_SOURCE_DEPARTMENTS primary key (DEPARTMENT_ID)
        )
    ]';
exception
    when others then
        if sqlcode != -955 then
            raise;
        end if;
end;
/

begin
    execute immediate q'[
        create table SOURCE_APP.EMPLOYEES (
            EMPLOYEE_ID number(10) not null,
            EMPLOYEE_NAME varchar2(100) not null,
            DEPARTMENT_ID number(10),
            HIRE_DATE date default sysdate not null,
            EMAIL varchar2(200),
            constraint PK_SOURCE_EMPLOYEES primary key (EMPLOYEE_ID),
            constraint FK_SOURCE_EMP_DEPT foreign key (DEPARTMENT_ID)
                references SOURCE_APP.DEPARTMENTS (DEPARTMENT_ID)
        )
    ]';
exception
    when others then
        if sqlcode != -955 then
            raise;
        end if;
end;
/

begin
    execute immediate 'create index SOURCE_APP.IX_SOURCE_EMP_DEPT on SOURCE_APP.EMPLOYEES (DEPARTMENT_ID)';
exception
    when others then
        if sqlcode != -955 then
            raise;
        end if;
end;
/

comment on table SOURCE_APP.DEPARTMENTS is '부서 기본 정보';
comment on column SOURCE_APP.DEPARTMENTS.DEPARTMENT_ID is '부서 ID';
comment on column SOURCE_APP.DEPARTMENTS.DEPARTMENT_NAME is '부서명';
comment on table SOURCE_APP.EMPLOYEES is '직원 기본 정보';
comment on column SOURCE_APP.EMPLOYEES.EMPLOYEE_ID is '직원 ID';
comment on column SOURCE_APP.EMPLOYEES.EMPLOYEE_NAME is '직원명';
comment on column SOURCE_APP.EMPLOYEES.DEPARTMENT_ID is '소속 부서 ID';
comment on column SOURCE_APP.EMPLOYEES.HIRE_DATE is '입사일';

merge into SOURCE_APP.DEPARTMENTS d
using (select 10 DEPARTMENT_ID, '개발팀' DEPARTMENT_NAME from dual) s
on (d.DEPARTMENT_ID = s.DEPARTMENT_ID)
when matched then
    update set d.DEPARTMENT_NAME = s.DEPARTMENT_NAME
when not matched then
    insert (DEPARTMENT_ID, DEPARTMENT_NAME)
    values (s.DEPARTMENT_ID, s.DEPARTMENT_NAME);

merge into SOURCE_APP.EMPLOYEES e
using (
    select 100 EMPLOYEE_ID, '홍길동' EMPLOYEE_NAME, 10 DEPARTMENT_ID,
           date '2026-01-02' HIRE_DATE, 'hong@example.com' EMAIL
    from dual
) s
on (e.EMPLOYEE_ID = s.EMPLOYEE_ID)
when matched then
    update set e.EMPLOYEE_NAME = s.EMPLOYEE_NAME,
               e.DEPARTMENT_ID = s.DEPARTMENT_ID,
               e.HIRE_DATE = s.HIRE_DATE,
               e.EMAIL = s.EMAIL
when not matched then
    insert (EMPLOYEE_ID, EMPLOYEE_NAME, DEPARTMENT_ID, HIRE_DATE, EMAIL)
    values (s.EMPLOYEE_ID, s.EMPLOYEE_NAME, s.DEPARTMENT_ID, s.HIRE_DATE, s.EMAIL);

commit;
