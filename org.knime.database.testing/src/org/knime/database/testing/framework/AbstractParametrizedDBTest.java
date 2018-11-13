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
import java.sql.SQLType;
import java.util.Arrays;
import java.util.function.Function;

import org.junit.After;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;
import org.knime.database.DBType;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.testing.framework.DBValidator.Column;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Abstract class for any database integration test suite. Any defined test case would be executed against all available
 * databases.
 * 
 * @author Viktor Buria
 */
@RunWith(Parameterized.class)
public abstract class AbstractParametrizedDBTest extends AbstractTest {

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

    private final DataTypeMappingConfiguration<SQLType> m_externalToKnimeMapping;

    private final DataTypeMappingConfiguration<SQLType> m_knimeToExternalMapping;

    /**
     * Constructor for class AbstractParametrizedDBTest.
     *
     * @param testsetName a name of the given testset
     * @param database the {@link Database} object
     */
    public AbstractParametrizedDBTest(final String testsetName, final Database<?> database) {
        m_database = database;
        m_type = database.getType();
        m_validator = m_database.getValidator();

        final DBTypeMappingService<?, ?> typeMappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(getType());

        m_externalToKnimeMapping = typeMappingService.newDefaultExternalToKnimeMappingConfiguration();

        m_knimeToExternalMapping = typeMappingService.newDefaultKnimeToExternalMappingConfiguration();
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
     * @return the external to KNIME type mapping configuration
     */
    protected DataTypeMappingConfiguration<SQLType> getExternalToKnimeMapping() {
        return m_externalToKnimeMapping;
    }

    /**
     * @return the KNIME to external type mapping configuration
     */
    protected DataTypeMappingConfiguration<SQLType> getKnimeToExternalMapping() {
        return m_knimeToExternalMapping;
    }

    @After
    public void resetDatabase() throws SQLException {
        if (m_database != null) {
            m_database.reset();
        }
    }

}
