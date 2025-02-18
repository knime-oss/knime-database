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

package org.knime.database.node.manipulation.concatenate;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.knime.database.node.TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA;
import static org.knime.database.node.TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA;
import static org.knime.database.node.TestConstants.TEST_SESSION_ID_OTHER;

import java.sql.JDBCType;

import org.hamcrest.CoreMatchers;
import org.junit.jupiter.api.Test;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBDataObject;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBMetadata;
import org.mockito.Mockito;

@SuppressWarnings("javadoc")
public class DBConcatenateNodeModelTest extends DBNodeModelTest<DBConcatenateNodeModel> {

    @Override
    protected NodeFactory<DBConcatenateNodeModel> createNodeFactory() {

        final DBConcatenateNodeFactory factory = new DBConcatenateNodeFactory();
        final DBConcatenateNodeModel model = factory.createNodeModel(factory.createNodeCreationConfig());

        final DBConcatenateNodeFactory spyFactory = Mockito.spy(factory);
        Mockito.doReturn(model).when(spyFactory).createNodeModel();

        return spyFactory;
    }

    @Test
    public void throwException_withValidSettings_withDifferentDatabases() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.registerNonDefaultDBSession();

        final DBDataPortObjectSpec otherPortSpec = DBDataPortObjectSpec.create(null, TEST_SESSION_ID_OTHER,
            KNIME_TO_EXTERNAL_MAPPING_DATA, EXTERNAL_TO_KNIME_MAPPING_DATA, () -> getDBDataObject());

        // when
        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> connectToInPorts(new PortObjectSpec[]{createDBDataPortObjectSpec(getDBDataObject()), otherPortSpec}));

        // then
        assertEquals("Different database connections not supported", exception.getMessage(),
            "Should have the correct exception message");
    }

    private static DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USER_ID", IntCell.TYPE, JDBCType.INTEGER).with("USER_NAME", StringCell.TYPE, JDBCType.VARCHAR)
            .build();
    }

    @Test
    public void throwException_withValidSettings_whenNoIntersectionOfTables() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        DBHelper.execute("CREATE TABLE USER_TABLE (USER_ID INTEGER, USER_NAME varchar(20))");
        DBHelper.execute("CREATE TABLE CUSTOMER_TABLE (CUSTOMER_ID INTEGER, CUSTOMER_NAME varchar(20))");

        final DBDataObject userDataObject = DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.USER_TABLE")
            .with("USER_ID", IntCell.TYPE, JDBCType.INTEGER).with("USER_NAME", StringCell.TYPE, JDBCType.VARCHAR)
            .build();

        final DBDataObject customerDataObject = DataHelper.dbDataObjectBuilder("SELECT * FROM PUBLIC.CUSTOMER_TABLE")
            .with("CUSTOMER_ID", IntCell.TYPE, JDBCType.INTEGER)
            .with("CUSTOMER_NAME", StringCell.TYPE, JDBCType.VARCHAR).build();

        final NodeSettings settings = new NodeSettings("node_settings");
        settings.addBoolean("intersectionOfColumns", true);
        settings.addBoolean("unionOfRows", false);
        settings.addBoolean("supportsUnion", true);
        settings.addBoolean("supportsUnionAll", true);

        // when
        InvalidSettingsException exception =
            assertThrows(InvalidSettingsException.class, () -> closeConfigureDialog(settings, new PortObjectSpec[]{
                createDBDataPortObjectSpec(userDataObject), createDBDataPortObjectSpec(customerDataObject)}));

        // then
        assertEquals("Tables do not have columns with same name for intersection", exception.getMessage(),
            "Should have the correct exception message");
    }

    @Test
    public void throwException_whenNoSupportOfUnionAndUnionAll() throws Throwable {
        final DBConcatenateNodeModel model = new DBConcatenateNodeModel();

        final DBMetadata metaData = Mockito.mock(DBMetadata.class);
        Mockito.when(metaData.isSupportsUnion()).thenReturn(false);
        Mockito.when(metaData.isSupportsUnionAll()).thenReturn(false);

        // when
        InvalidSettingsException exception =
            assertThrows(InvalidSettingsException.class, () -> model.setSupportOfUnionAndUnionAll(metaData));

        // then
        assertEquals("Union and Union All not supported by the database", exception.getMessage(),
            "Should have the correct exception message");
    }

    @Test
    public void canSupportOnlyUnion() throws Throwable {
        final DBConcatenateNodeModel model = new DBConcatenateNodeModel();

        final DBMetadata metaData = Mockito.mock(DBMetadata.class);
        Mockito.when(metaData.isSupportsUnion()).thenReturn(true);
        Mockito.when(metaData.isSupportsUnionAll()).thenReturn(false);

        model.setSupportOfUnionAndUnionAll(metaData);
        final DBConcatenateConfig config = model.getConfig();

        assertThat(config.getUnionOfRows().isEnabled(), CoreMatchers.is(false));
        assertThat(config.getUnionOfRows().getBooleanValue(), CoreMatchers.is(true));
    }

    @Test
    public void canSupportOnlyUnionAll() throws Throwable {
        final DBConcatenateNodeModel model = new DBConcatenateNodeModel();

        final DBMetadata metaData = Mockito.mock(DBMetadata.class);
        Mockito.when(metaData.isSupportsUnion()).thenReturn(false);
        Mockito.when(metaData.isSupportsUnionAll()).thenReturn(true);

        model.setSupportOfUnionAndUnionAll(metaData);
        final DBConcatenateConfig config = model.getConfig();

        assertThat(config.getUnionOfRows().isEnabled(), CoreMatchers.is(false));
        assertThat(config.getUnionOfRows().getBooleanValue(), CoreMatchers.is(false));
    }
}
