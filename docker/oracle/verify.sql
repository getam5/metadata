whenever sqlerror exit sql.sqlcode

connect / as sysdba
alter session set container = ORCLPDB1;

set pagesize 100
set linesize 200
set feedback on

column status format a12
column target_owner format a30

select run_id, status, table_count, column_count, target_owner
from METADATA_APP.meta_batch_run
order by run_id;

select count(*) as collected_tables
from METADATA_APP.meta_table_info;

select count(*) as collected_columns
from METADATA_APP.meta_column_info;

select count(*) as collected_constraints
from METADATA_APP.meta_constraint_info;

select count(*) as collected_indexes
from METADATA_APP.meta_index_info;

select owner, table_name, column_name, column_comment
from METADATA_APP.meta_column_dictionary
order by owner, table_name, column_id;

exit
