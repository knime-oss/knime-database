/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.testing.framework;

import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Arrays;
import java.util.function.Function;

import org.junit.After;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;
import org.knime.database.DBType;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.testing.framework.DBValidator.Column;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Abstract class for any database integration test to execute test methods against all registered databases.
 * 
 * @author Viktor Buria
 */
@RunWith(Parameterized.class)
public abstract class AbstractParametrizedDBTest extends AbstractTest {

    /**
     * @return a test data objects for the parameterized unit tests
     */
    @Parameters(name = "{index}: {0}")
    public static Iterable<Object[]> data() {
        return generateData(database -> database.getId().toString());
    }

    /**
     * Creates database column object for the {@link DBValidator} methods.
     * 
     * @param name a name of the database column
     * @param javaType the Java type for conversion
     * @return the new instance of the {@link DBValidator.Column}
     */
    protected static Column column(final String name, final Class<?> javaType) {
        return new Column(name, javaType);
    }

    private static Iterable<Object[]> generateData(final Function<Database<?>, String> testsetNameFunction) {
        final Database<?>[] databases = DatabaseRegistry.AVAILABLE_DATABASES;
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
     * @param testsetName a name of the given test suites
     * @param database the {@link Database} object
     */
    public AbstractParametrizedDBTest(final String testsetName, final Database<?> database) {
        m_database = database;
        m_type = database.getType();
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

    /**
     * @return new instance of external to KNIME type mapping configuration
     */
    protected DataTypeMappingConfiguration<SQLType> createExternalToKnimeMapping() {
        return DBTypeMappingRegistry.getInstance().getDBTypeMappingService(getType())
            .newDefaultExternalToKnimeMappingConfiguration();
    }

    /**
     * @return new instance of KNIME to external type mapping configuration
     */
    protected DataTypeMappingConfiguration<SQLType> createKnimeToExternalMapping() {
        return DBTypeMappingRegistry.getInstance().getDBTypeMappingService(getType())
            .newDefaultKnimeToExternalMappingConfiguration();
    }

    /**
     * Removes all test data from a database.
     *
     * @throws SQLException if database throw an exception
     */
    @After
    public void resetDatabase() throws SQLException {
        if (m_database != null) {
            m_database.reset();
        }
    }

}
