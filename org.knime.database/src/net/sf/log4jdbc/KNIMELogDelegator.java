/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   Oct 17, 2017 (Viktor): created
 */
package net.sf.log4jdbc;

import java.io.IOException;
import java.io.LineNumberReader;
import java.io.StringReader;
import java.util.StringTokenizer;

import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeLogger.LEVEL;

public class KNIMELogDelegator implements SpyLogDelegator {

    /**
     * Create a SpyLogDelegator specific to the KNIME.
     */
    public KNIMELogDelegator() {
    }

    // logs for SQL and JDBC

    /**
     * Logger that shows all JDBC calls on INFO level (exception ResultSet calls)
     */
    private final NodeLogger jdbcLogger = NodeLogger.getLogger("org.knime.database.jdbc_audit");

    /**
     * Logger that shows JDBC calls for ResultSet operations
     */
    private final NodeLogger resultSetLogger = NodeLogger.getLogger("org.knime.database.jdbc_resultset");

    /**
     * Logger that shows only the SQL that is occurring
     */
    private final NodeLogger sqlOnlyLogger = NodeLogger.getLogger("org.knime.database.jdbc_sqlonly");

    /**
     * Logger that shows the SQL timing, post execution
     */
    private final NodeLogger sqlTimingLogger = NodeLogger.getLogger("org.knime.database.jdbc_sqltiming");

    /**
     * Logger that shows connection open and close events as well as current number of open connections.
     */
    private final NodeLogger connectionLogger = NodeLogger.getLogger("org.knime.database.jdbc_connection");

    // admin/setup logging for log4jdbc.

    /**
     * Logger just for debugging things within log4jdbc itself (admin, setup, etc.)
     */
    private final NodeLogger debugLogger = NodeLogger.getLogger("org.knime.database.log4jdbc_debug");

    /**
     * Determine if any of the 5 log4jdbc spy loggers are turned on (jdbc.audit | jdbc.resultset | jdbc.sqlonly |
     * jdbc.sqltiming | jdbc.connection)
     *
     * @return true if any of the 5 spy JDBC/SQL loggers are enabled at debug info or error level.
     */
    @Override
    public boolean isJdbcLoggingEnabled() {
        return jdbcLogger.isEnabledFor(LEVEL.FATAL) || resultSetLogger.isEnabledFor(LEVEL.FATAL)
            || sqlOnlyLogger.isEnabledFor(LEVEL.FATAL) || sqlTimingLogger.isEnabledFor(LEVEL.FATAL)
            || connectionLogger.isEnabledFor(LEVEL.FATAL);
    }

    /**
     * Called when a JDBC method throws an Exception.
     *
     * @param spy the Spy wrapping the class that threw an Exception.
     * @param methodCall a description of the name and call parameters of the method generated the Exception.
     * @param e the Exception that was thrown.
     * @param sql optional SQL that occurred just before the exception occurred.
     * @param execTime optional amount of time that passed before an exception was thrown when SQL was being executed.
     *            caller should pass -1 if not used
     */
    @Override
    public void exceptionOccured(final Spy spy, final String methodCall, final Exception e, String sql,
        final long execTime) {
        String classType = spy.getClassType();
        Integer spyNo = spy.getConnectionNumber();
        String header = spyNo + ". " + classType + "." + methodCall;
        if (sql == null) {
            jdbcLogger.error(header + "\n\nCAUSE\t " + e.getMessage() + "\n");
            /*            jdbcLogger.error(header, e);
            sqlOnlyLogger.error(header, e);
            sqlTimingLogger.error(header, e);*/
        } else {
            sql = processSql(sql);
            jdbcLogger.error(header + " " + sql + "\nCAUSE\t " + e.getMessage() + "\n");
            /*            jdbcLogger.error(header + " " + sql, e);
            // if at debug level, display debug info to error log
            if (sqlOnlyLogger.isDebugEnabled()) {
                sqlOnlyLogger.error(getDebugInfo() + nl + spyNo + ". " + sql, e);
            } else {
                sqlOnlyLogger.error(header + " " + sql, e);
            }
            
            // if at debug level, display debug info to error log
            if (sqlTimingLogger.isDebugEnabled()) {
                sqlTimingLogger
                    .error(getDebugInfo() + nl + spyNo + ". " + sql + " {FAILED after " + execTime + " msec}", e);
            } else {
                sqlTimingLogger.error(header + " FAILED! " + sql + " {FAILED after " + execTime + " msec}", e);
            }*/
        }
    }

    /**
     * Called when a JDBC method from a Connection, Statement, PreparedStatement, CallableStatement or ResultSet
     * returns.
     *
     * @param spy the Spy wrapping the class that called the method that returned.
     * @param methodCall a description of the name and call parameters of the method that returned.
     * @param returnMsg return value converted to a String for integral types, or String representation for Object.
     *            Return types this will be null for void return types.
     */
    @Override
    public void methodReturned(final Spy spy, final String methodCall, final String returnMsg) {
        String classType = spy.getClassType();
        NodeLogger logger = ResultSetSpy.classTypeDescription.equals(classType) ? resultSetLogger : jdbcLogger;
        if (logger.isInfoEnabled()) {
            String header = spy.getConnectionNumber() + ". " + classType + "." + methodCall + " returned " + returnMsg;
            if (logger.isDebugEnabled()) {
                logger.debug(header + " " + getDebugInfo());
            } else {
                logger.info(header);
            }
        }
    }

    /**
     * Called when a spied upon object is constructed.
     *
     * @param spy the Spy wrapping the class that called the method that returned.
     * @param constructionInfo information about the object construction
     */
    @Override
    public void constructorReturned(final Spy spy, final String constructionInfo) {
        // not used in this implementation -- yet
    }

    private static String nl = System.getProperty("line.separator");

    /**
     * Determine if the given SQL should be logged or not based on the various DumpSqlXXXXXX flags.
     *
     * @param sql SQL to test.
     * @return true if the SQL should be logged, false if not.
     */
    private boolean shouldSqlBeLogged(String sql) {
        if (sql == null) {
            return false;
        }
        sql = sql.trim();

        if (sql.length() < 6) {
            return false;
        }
        sql = sql.substring(0, 6).toLowerCase();
        return (DriverSpy.DumpSqlSelect && "select".equals(sql)) || (DriverSpy.DumpSqlInsert && "insert".equals(sql))
            || (DriverSpy.DumpSqlUpdate && "update".equals(sql)) || (DriverSpy.DumpSqlDelete && "delete".equals(sql))
            || (DriverSpy.DumpSqlCreate && "create".equals(sql));
    }

    /**
     * Special call that is called only for JDBC method calls that contain SQL.
     *
     * @param spy the Spy wrapping the class where the SQL occurred.
     * @param methodCall a description of the name and call parameters of the method that generated the SQL.
     * @param sql SQL that occurred.
     */
    @Override
    public void sqlOccured(final Spy spy, final String methodCall, final String sql) {
        if (!DriverSpy.DumpSqlFilteringOn || shouldSqlBeLogged(sql)) {
            if (sqlOnlyLogger.isDebugEnabled()) {
                sqlOnlyLogger.debug(getDebugInfo() + nl + spy.getConnectionNumber() + ". " + processSql(sql));
            } else if (sqlOnlyLogger.isInfoEnabled()) {
                sqlOnlyLogger.info(processSql(sql));
            }
        }
    }

    /**
     * Break an SQL statement up into multiple lines in an attempt to make it more readable
     *
     * @param sql SQL to break up.
     * @return SQL broken up into multiple lines
     */
    private String processSql(String sql) {
        if (sql == null) {
            return null;
        }

        if (DriverSpy.TrimSql) {
            sql = sql.trim();
        }

        StringBuilder output = new StringBuilder();

        if (DriverSpy.DumpSqlMaxLineLength <= 0) {
            output.append(sql);
        } else {
            // insert line breaks into SQL to make it more readable
            StringTokenizer st = new StringTokenizer(sql);
            String token;
            int linelength = 0;

            while (st.hasMoreElements()) {
                token = (String)st.nextElement();

                output.append(token);
                linelength += token.length();
                output.append(" ");
                linelength++;
                if (linelength > DriverSpy.DumpSqlMaxLineLength) {
                    output.append("\n");
                    linelength = 0;
                }
            }
        }

        if (DriverSpy.DumpSqlAddSemicolon) {
            output.append(";");
        }

        String stringOutput = output.toString();

        if (DriverSpy.TrimExtraBlankLinesInSql) {
            LineNumberReader lineReader = new LineNumberReader(new StringReader(stringOutput));

            output = new StringBuilder();

            int contiguousBlankLines = 0;
            try {
                while (true) {
                    String line = lineReader.readLine();
                    if (line == null) {
                        break;
                    }

                    // is this line blank?
                    if (line.trim().length() == 0) {
                        contiguousBlankLines++;
                        // skip contiguous blank lines
                        if (contiguousBlankLines > 1) {
                            continue;
                        }
                    } else {
                        contiguousBlankLines = 0;
                        output.append(line);
                    }
                    output.append("\n");
                }
            } catch (IOException e) {
                // since we are reading from a buffer, this isn't likely to happen,
                // but if it does we just ignore it and treat it like its the end of the
                // stream
            }
            stringOutput = output.toString();
        }

        return stringOutput;
    }

    /**
     * Special call that is called only for JDBC method calls that contain SQL.
     *
     * @param spy the Spy wrapping the class where the SQL occurred.
     *
     * @param execTime how long it took the SQL to run, in milliseconds.
     *
     * @param methodCall a description of the name and call parameters of the method that generated the SQL.
     *
     * @param sql SQL that occurred.
     */
    @Override
    public void sqlTimingOccured(final Spy spy, final long execTime, final String methodCall, final String sql) {
        if (sqlTimingLogger.isEnabledFor(LEVEL.ERROR) && (!DriverSpy.DumpSqlFilteringOn || shouldSqlBeLogged(sql))) {
            if (DriverSpy.SqlTimingErrorThresholdEnabled && execTime >= DriverSpy.SqlTimingErrorThresholdMsec) {
                sqlTimingLogger
                    .error(buildSqlTimingDump(spy, execTime, methodCall, sql, sqlTimingLogger.isDebugEnabled()));
            } else if (sqlTimingLogger.isEnabledFor(LEVEL.WARN)) {
                if (DriverSpy.SqlTimingWarnThresholdEnabled && execTime >= DriverSpy.SqlTimingWarnThresholdMsec) {
                    sqlTimingLogger
                        .warn(buildSqlTimingDump(spy, execTime, methodCall, sql, sqlTimingLogger.isDebugEnabled()));
                } else if (sqlTimingLogger.isDebugEnabled()) {
                    sqlTimingLogger.debug(buildSqlTimingDump(spy, execTime, methodCall, sql, true));
                } else if (sqlTimingLogger.isInfoEnabled()) {
                    sqlTimingLogger.info(buildSqlTimingDump(spy, execTime, methodCall, sql, false));
                }
            }
        }
    }

    /**
     * Helper method to quickly build a SQL timing dump output String for logging.
     *
     * @param spy the Spy wrapping the class where the SQL occurred.
     *
     * @param execTime how long it took the SQL to run, in milliseconds.
     *
     * @param methodCall a description of the name and call parameters of the method that generated the SQL.
     *
     * @param sql SQL that occurred.
     *
     * @param debugInfo if true, include debug info at the front of the output.
     *
     * @return a SQL timing dump String for logging.
     */
    private String buildSqlTimingDump(final Spy spy, final long execTime, final String methodCall, String sql,
        final boolean debugInfo) {
        StringBuffer out = new StringBuffer();

        if (debugInfo) {
            out.append(getDebugInfo());
            out.append(nl);
            out.append(spy.getConnectionNumber());
            out.append(". ");
        }

        // NOTE: if both SQL dump and SQL timing dump are on, the processSql
        // algorithm will run TWICE once at the beginning and once at the end
        // this is not very efficient but usually
        // only one or the other dump should be on and not both.

        sql = processSql(sql);

        out.append(sql);
        out.append(" {executed in ");
        out.append(execTime);
        out.append(" msec}");

        return out.toString();
    }

    /**
     * Get debugging info - the module and line number that called the logger version that prints the stack trace
     * information from the point just before we got it (net.sf.log4jdbc)
     *
     * if the optional log4jdbc.debug.stack.prefix system property is defined then the last call point from an
     * application is shown in the debug trace output, instead of the last direct caller into log4jdbc
     *
     * @return debugging info for whoever called into JDBC from within the application.
     */
    private static String getDebugInfo() {
        Throwable t = new Throwable();
        t.fillInStackTrace();

        StackTraceElement[] stackTrace = t.getStackTrace();

        if (stackTrace != null) {
            String className;

            StringBuffer dump = new StringBuffer();

            /**
             * The DumpFullDebugStackTrace option is useful in some situations when we want to see the full stack trace
             * in the debug info- watch out though as this will make the logs HUGE!
             */
            if (DriverSpy.DumpFullDebugStackTrace) {
                boolean first = true;
                for (int i = 0; i < stackTrace.length; i++) {
                    className = stackTrace[i].getClassName();
                    if (!className.startsWith("net.sf.log4jdbc")) {
                        if (first) {
                            first = false;
                        } else {
                            dump.append("  ");
                        }
                        dump.append("at ");
                        dump.append(stackTrace[i]);
                        dump.append(nl);
                    }
                }
            } else {
                dump.append(" ");
                int firstLog4jdbcCall = 0;
                int lastApplicationCall = 0;

                for (int i = 0; i < stackTrace.length; i++) {
                    className = stackTrace[i].getClassName();
                    if (className.startsWith("net.sf.log4jdbc")) {
                        firstLog4jdbcCall = i;
                    } else if (DriverSpy.TraceFromApplication && className.startsWith(DriverSpy.DebugStackPrefix)) {
                        lastApplicationCall = i;
                        break;
                    }
                }
                int j = lastApplicationCall;

                if (j == 0) // if app not found, then use whoever was the last guy that
                            // called a log4jdbc class.
                {
                    j = 1 + firstLog4jdbcCall;
                }

                dump.append(stackTrace[j].getClassName()).append(".").append(stackTrace[j].getMethodName()).append("(")
                    .append(stackTrace[j].getFileName()).append(":").append(stackTrace[j].getLineNumber()).append(")");
            }

            return dump.toString();
        } else {
            return null;
        }
    }

    /**
     * Log a Setup and/or administrative log message for log4jdbc.
     *
     * @param msg message to log.
     */
    @Override
    public void debug(final String msg) {
        //ignore the log4jdbc debug output
        //debugLogger.debug(msg);
    }

    /**
     * Called whenever a new connection spy is created.
     *
     * @param spy ConnectionSpy that was created.
     */
    @Override
    public void connectionOpened(final Spy spy) {
        if (connectionLogger.isDebugEnabled()) {
            connectionLogger.info(spy.getConnectionNumber() + ". Connection opened " + getDebugInfo());
            connectionLogger.debug(ConnectionSpy.getOpenConnectionsDump());
        } else {
            connectionLogger.info(spy.getConnectionNumber() + ". Connection opened");
        }
    }

    /**
     * Called whenever a connection spy is closed.
     *
     * @param spy ConnectionSpy that was closed.
     */
    @Override
    public void connectionClosed(final Spy spy) {
        if (connectionLogger.isDebugEnabled()) {
            connectionLogger.info(spy.getConnectionNumber() + ". Connection closed " + getDebugInfo());
            connectionLogger.debug(ConnectionSpy.getOpenConnectionsDump());
        } else {
            connectionLogger.info(spy.getConnectionNumber() + ". Connection closed");
        }
    }
}
