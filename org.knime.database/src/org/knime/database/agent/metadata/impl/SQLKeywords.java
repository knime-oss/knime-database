/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
 * ---------------------------------------------------------------------
 *
 * History
 *   2018. márc. 8. (mor_kalla): created
 */
package org.knime.database.agent.metadata.impl;

/**
 *
 * @author Mor Kalla
 */
public final class SQLKeywords {

    private SQLKeywords() {

    }

    /**
     * Gets the SQL keywords based on the database's SQL standard.
     *
     * @param sqlStandardType the type of the SQL standard that the database supports
     * @return list of SQL keywords based on SQL standard type
     */
    public static String[] getSQLKeywords(final String sqlStandardType) {
        return SQL_KEYWORDS;
    }

    /**
     * Gets the SQL functions based on the database's SQL standard.
     *
     * @param sqlStandardType the type of the SQL standard that the database supports
     * @return list of SQL functions based on SQL standard type
     */
    public static String[] getFunctions(final String sqlStandardType) {
        return SQL2003_FUNCTIONS;
    }

    public static final String[] TABLE_KEYWORDS = {"FROM", "UPDATE", "INTO", "TABLE", "VIEW", "JOIN"};

    public static final String[] COLUMN_KEYWORDS = {"SELECT", "WHERE", "SET", "ON", "AND", "OR", "BY", "HAVING"};

    public static final String[] DDL_KEYWORDS = {"CREATE", "ALTER", "DROP"};

    public static final String[] SQL_KEYWORDS = {"ALL", "ALLOCATE", "ALTER", "AND", "ANY", "ARE", "ARRAY", "AS",
        "ASENSITIVE", "ASYMMETRIC", "AT", "ATOMIC", "AUTHORIZATION", "BEGIN", "BETWEEN", "BINARY", "BOTH", "BY", "CALL",
        "CALLED", "CARDINALITY", "CASCADE", "CASCADED", "CASE", "CAST", "CEIL", "CEILING", "CHARACTER", "CHECK",
        "CLOSE", "COALESCE", "COLLATE", "COLLECT", "COLUMN", "COMMIT", "CONDITION", "CONNECT", "CONSTRAINT", "CONVERT",
        "CORR", "CORRESPONDING", "COVAR_POP", "COVAR_SAMP", "CREATE", "CROSS", "CUBE", "CUME_DIST", "CURRENT", "CURSOR",
        "CYCLE", "DAY", "DEALLOCATE", "DEC", "DECLARE", "DEFAULT", "DELETE", "DENSE_RANK", "DEREF", "DESCRIBE",
        "DETERMINISTIC", "DISCONNECT", "DISTINCT", "DROP", "DYNAMIC", "EACH", "ELEMENT", "ELSE", "END", "END-EXEC",
        "ESCAPE", "EVERY", "EXCEPT", "EXEC", "EXECUTE", "EXISTS", "EXP", "EXTERNAL", "EXTRACT", "FALSE", "FETCH",
        "FILTER", "FOR", "FOREIGN", "FREE", "FROM", "FULL", "FUNCTION", "FUSION", "GET", "GLOBAL", "GRANT", "GROUP",
        "GROUPING", "HAVING", "HOLD", "HOUR", "IDENTITY", "IF", "IN", "INDEX", "INDICATOR", "INNER", "INOUT",
        "INSENSITIVE", "INSERT", "INTERSECT", "INTERSECTION", "INTERVAL", "INTO", "IS", "JOIN", "LANGUAGE", "LARGE",
        "LATERAL", "LEFT", "LIKE", "LN", "LOCAL", "LOCALTIME", "LOCALTIMESTAMP", "MATCH", "MEMBER", "MERGE", "METHOD",
        "MINUTE", "MOD", "MODIFIES", "MONTH", "MULTISET", "NATIONAL", "NATURAL", "NEW", "NO", "NONE", "NORMALIZE",
        "NOT", "NULL", "NULLIF", "NUMERIC", "OF", "OLD", "ON", "ONLY", "OPEN", "OR", "ORDER", "OUT", "OUTER", "OVER",
        "OVERLAPS", "OVERLAY", "PARAMETER", "PARTITION", "POSITION", "PRECISION", "PREPARE", "PRIMARY", "PROCEDURE",
        "RANGE", "RANK", "READS", "REAL", "RECURSIVE", "REF", "REFERENCES", "REFERENCING", "RELEASE", "RENAME",
        "RESULT", "RETURN", "RETURNS", "REVOKE", "RIGHT", "ROLLBACK", "ROLLUP", "ROW", "ROW_NUMBER", "ROWS",
        "SAVEPOINT", "SCOPE", "SCROLL", "SEARCH", "SECOND", "SELECT", "SENSITIVE", "SESSION_USER", "SET", "SIMILAR",
        "SMALLINT", "SOME", "SPECIFIC", "SPECIFICTYPE", "SQL", "SQLEXCEPTION", "SQLSTATE", "SQLWARNING", "START",
        "STATIC", "STDDEV_POP", "STDDEV_SAMP", "SUBMULTISET", "SYMMETRIC", "SYSTEM", "SYSTEM_USER", "TABLE",
        "TABLESAMPLE", "THEN", "TIMEZONE_HOUR", "TIMEZONE_MINUTE", "TO", "TRAILING", "TRANSLATE", "TRANSLATION",
        "TREAT", "TRIGGER", "TRUE", "UNION", "UNIQUE", "UNKNOWN", "UNNEST", "UPDATE", "USER", "USING", "VALUES",
        "VAR_POP", "VAR_SAMP", "VARYING", "WHEN", "WHENEVER", "WHERE", "WIDTH_BUCKET", "WINDOW", "WITH", "WITHIN",
        "WITHOUT", "YEAR", "NULLS", "FIRST", "LAST", "FOLLOWING", "PRECEDING", "UNBOUNDED", "LENGTH", "KEY", "LEVEL",
        "VIEW", "SEQUENCE", "SCHEMA", "ROLE", "RESTRICT", "ASC", "DESC"

    };

    public static final String[] EXTENDED_RESERVED_KEYWORDS =
        {"ABSOLUTE", "ACTION", "ADD", "AFTER", "ALWAYS", "ASSERTION", "ASSIGNMENT", "ATTRIBUTE", "ATTRIBUTES", "BEFORE",
            "CASCADE", "CATALOG", "CHAIN", "CHARACTERISTICS", "CHARACTERS", "COLLATION", "COMMITTED", "CONNECTION",
            "CONSTRAINTS", "CONSTRUCTOR", "CONTAINS", "CONTINUE", "CURSOR_NAME", "DATA", "DEFAULTS", "DEFERRABLE",
            "DEFERRED", "DEFINED", "DEFINER", "DEGREE", "DEPTH", "DERIVED", "DESCRIPTOR", "DIAGNOSTICS", "DISPATCH",
            "DOMAIN", "EQUALS", "EXCEPTION", "EXCLUDE", "EXCLUDING", "FINAL", "FIRST", "FOUND", "GENERAL", "GENERATED",
            "GO", "GOTO", "GRANTED", "HIERARCHY", "IMMEDIATE", "IMPLEMENTATION", "INCLUDING", "INCREMENT", "INITIALLY",
            "INPUT", "INSTANCE", "INSTANTIABLE", "INVOKER", "ISOLATION", "KEY_TYPE", "LAST", "LOCATOR", "MAP",
            "MATCHED", "MAXVALUE", "MINVALUE", "MORE", "MUMPS", "NESTING", "NEXT", "NORMALIZED", "OBJECT", "OCTETS",
            "OPTION", "OPTIONS", "ORDERING", "ORDINALITY", "OTHERS", "OUTPUT", "OVERRIDING", "PAD", "PARTIAL", "PATH",
            "PLACING", "PRESERVE", "PRIOR", "PRIVILEGES", "READ", "RELATIVE", "REPEATABLE", "RESTART", "ROUTINE",
            "SCALE", "SECTION", "SECURITY", "SELF", "SERIALIZABLE", "SESSION", "SETS", "SIZE", "SOURCE", "SPACE",
            "STATEMENT", "STRUCTURE", "STYLE", "TEMPORARY", "TIES", "TRANSACTION", "TRANSFORM", "TRANSFORMS", "TYPE",
            "UNCOMMITTED", "UNDER", "UNNAMED", "USAGE", "WORK", "WRITE", "ZONE"};

    public static final String[] SQL2003_FUNCTIONS = {"ABS", "AVG", "CHAR_LENGTH", "CHARACTER_LENGTH", "COUNT",
        "CURRENT_DATE", "CURRENT_DEFAULT_TRANSFORM_GROUP", "CURRENT_PATH", "CURRENT_ROLE", "CURRENT_TIME",
        "CURRENT_TIMESTAMP", "CURRENT_TRANSFORM_GROUP_FOR_TYPE", "CURRENT_USER", "FLOOR", "LEADING", "LOWER", "MAX",
        "MIN", "OCTET_LENGTH", "PERCENT_RANK", "PERCENTILE_CONT", "PERCENTILE_DISC", "POWER", "REGR_AVGX", "REGR_AVGY",
        "REGR_COUNT", "REGR_INTERCEPT", "REGR_R2", "REGR_SLOPE", "REGR_SXX", "REGR_SXY", "REGR_SYY", "SQRT",
        "SUBSTRING", "SUM", "TRIM", "UESCAPE", "UPPER"};

    public static final String[] SQL_EX_KEYWORDS = {"CHANGE", "MODIFY"};

    public static final String[] DEFAULT_TYPES =
        {"BOOLEAN", "CHAR", "VARCHAR", "BINARY", "VARBINARY", "INT", "INTEGER", "SMALLINT", "BIGINT", "NUMBER",
            "NUMERIC", "DECIMAL", "FLOAT", "DOUBLE", "DATE", "TIME", "TIMESTAMP", "CLOB", "BLOB"};

}
