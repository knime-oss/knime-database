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
 */

package org.knime.database.node;

import java.sql.SQLType;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;

import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.node.workflow.ICredentials;
import org.knime.core.node.workflow.VariableType;
import org.knime.database.DBType;
import org.knime.database.VariableContext;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.driver.DBDriverRegistry;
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
    public static final String TEST_DRIVER =
        DBDriverRegistry.getInstance().getLatestDriver(TEST_DB_TYPE).getDriverDefinition().getId();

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
        @Deprecated
        public Map<String, FlowVariable> getInputFlowVariables() {
            return Collections.emptyMap();
        }

        @Override
        public Map<String, FlowVariable> getInputFlowVariables(final VariableType<?>[] types) {
            return Collections.emptyMap();
        }

    };

    private TestConstants() {
        throw new UnsupportedOperationException();
    }

}
