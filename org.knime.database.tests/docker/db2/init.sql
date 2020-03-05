create database knime01 @
connect to knime01 user knime01 using password @
-- connect as db2inst1
connect to knime01 @
-- force SYSTOOLS schema creation
BEGIN
  DECLARE tmp INT;
  CALL SYSPROC.DB2LK_GENERATE_DDL('-e -t sysibm.sysdummy1', tmp);
END @
GRANT DATAACCESS ON DATABASE TO USER knime01 @
CALL SYSPROC.SYSINSTALLOBJECTS('EXPLAIN', 'C', 
        CAST (NULL AS VARCHAR(128)), CAST (NULL AS VARCHAR(128))) @
-- temp space
CREATE BUFFERPOOL ibmbp32k PAGESIZE 32k @
CREATE USER TEMPORARY TABLESPACE utempspace32k PAGESIZE 32k BUFFERPOOL ibmbp32k @
GRANT USE OF TABLESPACE utempspace32k TO USER knime01 @
