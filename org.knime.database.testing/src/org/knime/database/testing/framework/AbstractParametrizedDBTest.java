/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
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

package org.knime.database.testing.framework;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.function.Function;

import org.junit.After;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;
import org.knime.database.DBType;

@SuppressWarnings("javadoc")
@RunWith(Parameterized.class)
public abstract class AbstractParametrizedDBTest extends AbstractTest {

    @Parameters(name = "{index}: {0}")
    public static Iterable<Object[]> data() throws SQLException {
        return generateData(database -> database.getDbType().getDescription());
    }

    private static Iterable<Object[]> generateData(final Function<Database<?>, String> testsetNameFunction) throws SQLException {
        final Database<?>[] databases = DatabaseRegistry.getSupportedDatabases();
        final Object[][] data = new Object[databases.length][2];
        for (int i = 0; i < databases.length; i++) {
            final Database<?> database = databases[i];
            data[i][0] = testsetNameFunction.apply(database);
            data[i][1] = database;
        }

        return Arrays.asList(data);
    }

    private final Database<?> m_database;

    private final DBType m_type;

    private final DBValidator m_validator;

    /**
     * Constructor for class AbstractParametrizedDBTest.
     *
     * @param testsetName
     * @param database
     */
    public AbstractParametrizedDBTest(final String testsetName, final Database<?> database) {
        m_database = database;
        m_type = database.getDbType();
        m_validator = m_database.getValidator();
    }

    /**
     * @return the database object
     */
    protected Database<?> getDatabase() {
        return m_database;
    }

    /**
     * @return the type of database
     */
    protected DBType getType() {
        return m_type;
    }

    /**
     * @return the database validator
     */
    protected DBValidator getValidator() {
        return m_validator;
    }

    @After
    public void resetDatabase() throws SQLException {
        if (m_database != null) {
            m_database.reset();
        }
    }

}
