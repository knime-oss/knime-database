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
 *   Mar 5, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.connector.generic;

import static org.mockito.ArgumentMatchers.any;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.parallel.Isolated;
import org.knime.core.data.DataType;
import org.knime.core.data.DataTypeRegistry;
import org.knime.core.data.def.BooleanCell;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.webui.node.dialog.SettingsType;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.dialect.DBSQLDialectFactory;
import org.knime.database.dialect.DBSQLDialectRegistry;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.mysql.MySQL;
import org.knime.database.extension.sqlite.SQLite;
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
@Isolated
public final class DBConnectorNodeSettingsTest extends DefaultNodeSettingsSnapshotTest {

    DBConnectorNodeSettingsTest() {
        super(getConfig());
    }

    private static SnapshotTestConfiguration getConfig() {
        return SnapshotTestConfiguration.builder() //
            .testJsonFormsForModel(DBConnectorNodeSettings.class) //
            .testJsonFormsWithInstance(SettingsType.MODEL, () -> readSettings()) //
            .testNodeSettingsStructure(() -> readSettings()) //
            .build();
    }

    private MockedStatic<DBTypeRegistry> m_mockedDBTypeRegistry;

    private MockedStatic<DBSQLDialectRegistry> m_mockedDBDialectRegistry;

    private MockedStatic<DBDriverRegistry> m_mockedDBDriverRegistry;

    private MockedStatic<DBTypeMappingRegistry> m_mockedDBTypeMappingRegistry;

    private MockedStatic<DataTypeRegistry> m_mockedDataTypeRegistry;

    private static final Collection<DBType> DB_TYPES =
        List.of(DBType.DEFAULT, SQLite.DB_TYPE, MySQL.DB_TYPE, H2.DB_TYPE);

    private static final Collection<DataType> DATATYPES =
        List.of(StringCell.TYPE, IntCell.TYPE, DoubleCell.TYPE, BooleanCell.TYPE, LongCell.TYPE);

    @SuppressWarnings("unchecked")
    @BeforeEach
    public void setMocks() {
        this.m_mockedDBTypeRegistry = Mockito.mockStatic(DBTypeRegistry.class);
        final var dbTypeRegistry = Mockito.mock(DBTypeRegistry.class);
        Mockito.when(dbTypeRegistry.getRegisteredDBTypes()).thenReturn(DB_TYPES);
        Mockito.when(dbTypeRegistry.getRegisteredDBType(any())).thenReturn(Optional.of(DBType.DEFAULT));
        this.m_mockedDBTypeRegistry.when(DBTypeRegistry::getInstance).thenReturn(dbTypeRegistry);

        this.m_mockedDBDialectRegistry = Mockito.mockStatic(DBSQLDialectRegistry.class);
        final var dbDialectRegistry = Mockito.mock(DBSQLDialectRegistry.class);
        final var dbDialect = Mockito.mock(DBSQLDialectFactory.class);
        Mockito.when(dbDialect.getId()).thenReturn("TestDialectId");
        Mockito.when(dbDialect.getName()).thenReturn("Test dialect name");
        Mockito.when(dbDialectRegistry.getFactoriesFor(any())).thenReturn(Collections.singleton(dbDialect));
        Mockito.when(dbDialectRegistry.getDefaultFactoryFor(any())).thenReturn(dbDialect);
        this.m_mockedDBDialectRegistry.when(DBSQLDialectRegistry::getInstance).thenReturn(dbDialectRegistry);

        this.m_mockedDBDriverRegistry = Mockito.mockStatic(DBDriverRegistry.class);
        final var dbDriverRegistry = Mockito.mock(DBDriverRegistry.class);
        final var dbDriverWrapper = Mockito.mock(DBDriverWrapper.class);
        final var dbDriverDefinition = Mockito.mock(DBDriverDefinition.class);
        Mockito.when(dbDriverDefinition.getId()).thenReturn("TestDriverId");
        Mockito.when(dbDriverDefinition.getName()).thenReturn("Test driver name");
        Mockito.when(dbDriverWrapper.getDriverDefinition()).thenReturn(dbDriverDefinition);
        Mockito.when(dbDriverRegistry.getDrivers(any())).thenReturn(List.of(dbDriverWrapper));
        this.m_mockedDBDriverRegistry.when(DBDriverRegistry::getInstance).thenReturn(dbDriverRegistry);

        this.m_mockedDBTypeMappingRegistry = Mockito.mockStatic(DBTypeMappingRegistry.class);
        final var dbTypeMappingRegistry = Mockito.mock(DBTypeMappingRegistry.class);
        final var dbTypeMappingService = Mockito.mock(DBTypeMappingService.class);
        final var dbTypeMapping = Mockito.mock(DataTypeMappingConfiguration.class);

        Mockito.when(dbTypeMapping.getTypeRules()).thenReturn(List.of());
        Mockito.when(dbTypeMappingService.createDefaultMappingConfiguration(any())).thenReturn(dbTypeMapping);
        Mockito.when(dbTypeMappingRegistry.getDBTypeMappingService(any())).thenReturn(dbTypeMappingService);
        this.m_mockedDBTypeMappingRegistry.when(DBTypeMappingRegistry::getInstance).thenReturn(dbTypeMappingRegistry);

        m_mockedDataTypeRegistry = Mockito.mockStatic(DataTypeRegistry.class, Mockito.CALLS_REAL_METHODS);
        final var mockedRegistry = Mockito.mock(DataTypeRegistry.class);
        Mockito.when(mockedRegistry.availableDataTypes()).thenReturn(DATATYPES);
        Mockito.when(mockedRegistry.getCellClass(any())).thenReturn(Optional.of(StringCell.class));
        m_mockedDataTypeRegistry.when(DataTypeRegistry::getInstance).thenReturn(mockedRegistry);
    }

    @AfterEach
    public void resetMocks() {
        this.m_mockedDBTypeRegistry.close();
        this.m_mockedDBDialectRegistry.close();
        this.m_mockedDBDriverRegistry.close();
        this.m_mockedDBTypeMappingRegistry.close();
        m_mockedDataTypeRegistry.close();
    }

    private static DBConnectorNodeSettings readSettings() {
        try {
            var path = getSnapshotPath(DBConnectorNodeSettings.class).getParent().resolve("node_settings")
                .resolve("DBConnectorNodeSettings.xml");
            try (var fis = new FileInputStream(path.toFile())) {
                var nodeSettings = NodeSettings.loadFromXML(fis);
                return DefaultNodeSettings.loadSettings(nodeSettings.getNodeSettings(SettingsType.MODEL.getConfigKey()),
                    DBConnectorNodeSettings.class);
            }
        } catch (IOException | InvalidSettingsException e) {
            throw new IllegalStateException(e);
        }
    }
}
