/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.connection.logger;

import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;

import org.hamcrest.Matchers;
import org.junit.Before;
import org.junit.Test;

/**
 * @author Viktor Buria
 */
@SuppressWarnings("javadoc")
public class JDBCLoggerTest {

    private static final JDBCLoggerConfig LOGGER_CONFIG = new JDBCLoggerConfig(true);

    private JDBCLogger m_jdbcLogger;

    @Before
    public void sertUp() {
        m_jdbcLogger = new JDBCLogger(LOGGER_CONFIG);
    }

    @Test
    public void shouldIgnoreLineCompressionForEmptyArray() {
        //given
        final String[] sqls = {};

        //when
        final String[] result = m_jdbcLogger.compressSQLs(sqls);

        //then
        assertThat(result, Matchers.emptyArray());
    }

    @Test
    public void shouldIgnoreLineCompressionForOneLine() {
        //given
        String[] sqls = {"one line"};

        //when
        final String[] result = m_jdbcLogger.compressSQLs(sqls);

        //then
        assertThat(result, is(new String[]{"one line"}));
    }

    @Test
    public void canCompressLinesWhenLinesAreTheSame() {
        //given
        String[] sqls = {"same", "same"};

        //when
        final String[] result = m_jdbcLogger.compressSQLs(sqls);

        //then
        assertThat(result, is(new String[]{"(2): same"}));
    }

    @Test
    public void canCompressLinesWhenLastLineaIsUnique() {
        //given
        String[] sqls = {"same", "same", "other"};

        //when
        final String[] result = m_jdbcLogger.compressSQLs(sqls);

        //then
        assertThat(result, is(new String[]{"(2): same", "(1): other"}));
    }

    @Test
    public void canCompressLinesWhenUniqueLineInTheMiddle() {
        //given
        String[] sqls = {"same", "same", "same", "other", "same", "same"};

        //when
        final String[] result = m_jdbcLogger.compressSQLs(sqls);

        //then
        assertThat(result, is(new String[]{"(3): same", "(1): other", "(2): same"}));
    }

    @Test
    public void canAppendSingleSQL() {
        //given
        String[] sqls = {"one line"};

        //when
        final StringBuilder builder = new StringBuilder();
        m_jdbcLogger.appendSQLs(builder, sqls);

        //then
        assertThat(builder.toString(), is(": one line ;"));
    }

    @Test
    public void canAppendMultipleSQLs() {
        //given
        String[] sqls = {"same", "other"};

        //when
        final StringBuilder builder = new StringBuilder();
        m_jdbcLogger.appendSQLs(builder, sqls);

        //then
        assertThat(builder.toString(), is(": (1): same ;\n(1): other ;"));
    }

}
