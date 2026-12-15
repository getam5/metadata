merge into meta_target_schema target
using (select 'SOURCE_APP' owner from dual) source
on (target.owner = source.owner)
when not matched then
    insert (owner, enabled, description)
    values (source.owner, 'Y', 'Oracle 수집 대상 스키마')
@@

merge into meta_role target
using (
    select 'ADMIN' role_id, '관리자' role_name, '시스템 전체 관리 권한' description from dual
    union all
    select 'USER', '사용자', '데이터 사전 조회 권한' from dual
) source
on (target.role_id = source.role_id)
when not matched then
    insert (role_id, role_name, description)
    values (source.role_id, source.role_name, source.description)
@@

merge into meta_standard_term target
using (
    select 'EMPLOYEE' term_name, 'EMP' abbreviation, '직원' description from dual union all
    select 'DEPARTMENT', 'DEPT', '부서' from dual union all
    select 'NAME', 'NM', '이름' from dual union all
    select 'ID', 'ID', '식별자' from dual union all
    select 'DATE', 'DT', '일자' from dual union all
    select 'EMAIL', 'EMAIL', '이메일' from dual
) source
on (target.term_name = source.term_name)
when not matched then
    insert (term_name, abbreviation, description, enabled)
    values (source.term_name, source.abbreviation, source.description, 'Y')
@@
