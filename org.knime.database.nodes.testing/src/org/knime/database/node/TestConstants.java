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

package org.knime.database.node;

import java.sql.SQLType;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;

import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.node.workflow.ICredentials;
import org.knime.database.DBType;
import org.knime.database.VariableContext;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.h2.dialect.H2DBSQLDialect;
import org.knime.database.session.DBSessionID;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

/**
 * Constants holder for the Node model testing.
 *
 * @author Viktor Buria
 */
public final class TestConstants {

    /**
     * A database type for the <em>node model</em> tests.
     */
    public static final DBType TEST_DB_TYPE = H2.DB_TYPE;

    /**
     * A database dialect for the <em>node model</em> tests.
     */
    public static final String TEST_DIALECT = H2DBSQLDialect.ID;

    /**
     * A database driver for the <em>node model</em> tests.
     */
    public static final String TEST_DRIVER = "H2";

    /**
     * A JDBC URL for the <em>node model</em> tests.
     */
    public static final String TEST_JDBC_URL = "jdbc:h2:mem:test";

    /**
     * The default session ID for tests.
     */
    public static final DBSessionID TEST_SESSION_ID = new DBSessionID("test_session");

    /**
     * The other session ID for tests.
     */
    public static final DBSessionID TEST_SESSION_ID_OTHER = new DBSessionID("test_other_session");

    /**
     * The default mappings between the KNIME and JDBC types.
     */
    public static final DataTypeMappingConfiguration<SQLType> KNIME_TO_EXTERNAL_MAPPING = DBTypeMappingRegistry
        .getInstance().getDBTypeMappingService(TEST_DB_TYPE).newDefaultKnimeToExternalMappingConfiguration();

    /**
     * The raw data of the default mappings between the KNIME and JDBC types.
     */
    public static final DataTypeMappingConfigurationData KNIME_TO_EXTERNAL_MAPPING_DATA =
        DataTypeMappingConfigurationData.from(KNIME_TO_EXTERNAL_MAPPING);

    /**
     * The default mappings between the JDBC and KNIME types.
     */
    public static final DataTypeMappingConfiguration<SQLType> EXTERNAL_TO_KNIME_MAPPING = DBTypeMappingRegistry
        .getInstance().getDBTypeMappingService(TEST_DB_TYPE).newDefaultExternalToKnimeMappingConfiguration();

    /**
     * The default mappings between the JDBC and KNIME types.
     */
    public static final DataTypeMappingConfigurationData EXTERNAL_TO_KNIME_MAPPING_DATA =
        DataTypeMappingConfigurationData.from(EXTERNAL_TO_KNIME_MAPPING);

    /**
     * A {@link VariableContext} implementation with empty credentials and flow variables.
     */
    public static final VariableContext EMPTY_VARIABLE_CONTEXT = new VariableContext() {

        @Override
        public ICredentials getCredentials(final String id) {
            throw new IllegalArgumentException("No credentials. Requested ID: " + id);
        }

        @Override
        public Collection<String> getCredentialsIds() {
            return Collections.emptyList();
        }

        @Override
        public Map<String, FlowVariable> getInputFlowVariables() {
            return Collections.emptyMap();
        }

    };

    private TestConstants() {
        throw new UnsupportedOperationException();
    }

}
