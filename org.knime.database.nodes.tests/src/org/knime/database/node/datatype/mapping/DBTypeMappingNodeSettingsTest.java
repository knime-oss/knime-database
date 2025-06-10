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
 *   Jan 28, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.datatype.mapping;

import static org.mockito.ArgumentMatchers.any;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.JDBCType;
import java.sql.SQLException;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.knime.core.data.def.StringCell.StringCellFactory;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.dialog.SettingsType;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings;
import org.knime.database.DBDataObject;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.TestConstants;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.testing.node.dialog.DefaultNodeSettingsSnapshotTest;
import org.knime.testing.node.dialog.SnapshotTestConfiguration;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
final class DBTypeMappingNodeSettingsTest extends DefaultNodeSettingsSnapshotTest {

    private static final DBDataObject TEST_DATA_OBJECT =
        DataHelper.dbDataObjectBuilder("").with("test_col", StringCellFactory.TYPE, JDBCType.VARCHAR).build();

    private static final DBDataPortObjectSpec TEST_DATA_SPEC;
    static {
        try {
            DBHelper.registerDefaultDBSession();
            TEST_DATA_SPEC = DBDataPortObjectSpec.create(null, TestConstants.TEST_SESSION_ID,
                TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA, TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA,
                () -> TEST_DATA_OBJECT);
        } catch (InvalidSettingsException | SQLException | CanceledExecutionException ex) {
            throw new IllegalStateException("Failed to initialise test DB spec", ex);
        }
    }

    DBTypeMappingNodeSettingsTest() {
        super(getConfig());
    }

    private MockedStatic<DBTypeMappingRegistry> m_mockedDBTypeMappingRegistry;

    @SuppressWarnings("unchecked")
    @BeforeEach
    public void setMocks() {
        this.m_mockedDBTypeMappingRegistry = Mockito.mockStatic(DBTypeMappingRegistry.class);
        final var dbTypeMappingRegistry = Mockito.mock(DBTypeMappingRegistry.class);
        final var dbTypeMappingService = Mockito.mock(DBTypeMappingService.class);
        final var dbTypeMapping = Mockito.mock(DataTypeMappingConfiguration.class);

        Mockito.when(dbTypeMapping.getTypeRules()).thenReturn(List.of());
        Mockito.when(dbTypeMappingService.createDefaultMappingConfiguration(any())).thenReturn(dbTypeMapping);
        Mockito.when(dbTypeMappingRegistry.getDBTypeMappingService(any())).thenReturn(dbTypeMappingService);
        this.m_mockedDBTypeMappingRegistry.when(DBTypeMappingRegistry::getInstance).thenReturn(dbTypeMappingRegistry);

    }

    @AfterEach
    public void resetMocks() {
        this.m_mockedDBTypeMappingRegistry.close();
    }

    private static final PortObjectSpec[] INPUT_PORT_SPECS = new PortObjectSpec[]{TEST_DATA_SPEC, TEST_DATA_SPEC};

    private static SnapshotTestConfiguration getConfig() {
        return SnapshotTestConfiguration.builder() //
            .withInputPortObjectSpecs(INPUT_PORT_SPECS) //
            .testJsonFormsForModel(DBTypeMappingNodeSettings.class) //
            .testJsonFormsWithInstance(SettingsType.MODEL, () -> readSettings()) //
            .testNodeSettingsStructure(() -> readSettings()) //
            .build();
    }

    private static DBTypeMappingNodeSettings readSettings() {
        try {
            var path = getSnapshotPath(DBTypeMappingNodeSettings.class).getParent().resolve("node_settings")
                .resolve("DBTypeMappingNodeSettings.xml");
            try (var fis = new FileInputStream(path.toFile())) {
                var nodeSettings = NodeSettings.loadFromXML(fis);
                return DefaultNodeSettings.loadSettings(nodeSettings.getNodeSettings(SettingsType.MODEL.getConfigKey()),
                    DBTypeMappingNodeSettings.class);
            }
        } catch (IOException | InvalidSettingsException e) {
            throw new IllegalStateException(e);
        }
    }
}
