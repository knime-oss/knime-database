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
 *   11 Mar 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.node.manipulation.filter.row2;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.JDBCType;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.knime.core.data.def.StringCell.StringCellFactory;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.dialog.SettingsType;
import org.knime.core.webui.node.dialog.defaultdialog.NodeParametersUtil;
import org.knime.database.DBDataObject;
import org.knime.database.node.TestConstants;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.testing.node.dialog.DefaultNodeSettingsSnapshotTest;
import org.knime.testing.node.dialog.SnapshotTestConfiguration;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * Snapshot test for {@link DBFilterRow2NodeParameters}.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("restriction")
final class DBFilterRow2NodeParametersTest extends DefaultNodeSettingsSnapshotTest {

    private static final LocalDate FIXED_DATE = LocalDate.of(2025, 1, 1);

    private static final LocalTime FIXED_TIME = LocalTime.of(0, 0, 0);

    private static final LocalDateTime FIXED_DATE_TIME = LocalDateTime.of(FIXED_DATE, FIXED_TIME);

    private MockedStatic<LocalDate> m_mockedLocalDate;

    private MockedStatic<LocalTime> m_mockedLocalTime;

    private MockedStatic<LocalDateTime> m_mockedLocalDateTime;

    @BeforeEach
    void mockDateTimeDefaults() {
        m_mockedLocalDate = Mockito.mockStatic(LocalDate.class, Mockito.CALLS_REAL_METHODS);
        m_mockedLocalDate.when(LocalDate::now).thenReturn(FIXED_DATE);
        m_mockedLocalTime = Mockito.mockStatic(LocalTime.class, Mockito.CALLS_REAL_METHODS);
        m_mockedLocalTime.when(LocalTime::now).thenReturn(FIXED_TIME);
        m_mockedLocalDateTime = Mockito.mockStatic(LocalDateTime.class, Mockito.CALLS_REAL_METHODS);
        m_mockedLocalDateTime.when(LocalDateTime::now).thenReturn(FIXED_DATE_TIME);
    }

    @AfterEach
    void closeDateTimeMocks() {
        m_mockedLocalDate.close();
        m_mockedLocalTime.close();
        m_mockedLocalDateTime.close();
    }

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

    private static final PortObjectSpec[] INPUT_PORT_SPECS = new PortObjectSpec[]{TEST_DATA_SPEC};

    DBFilterRow2NodeParametersTest() {
        super(getConfig());
    }

    private static SnapshotTestConfiguration getConfig() {
        return SnapshotTestConfiguration.builder() //
            .withInputPortObjectSpecs(INPUT_PORT_SPECS) //
            .testJsonFormsForModel(DBFilterRow2NodeParameters.class) //
            .testJsonFormsWithInstance(SettingsType.MODEL, () -> readSettings()) //
            .testNodeSettingsStructure(() -> readSettings()) //
            .build();
    }

    private static DBFilterRow2NodeParameters readSettings() {
        try {
            final var path = getSnapshotPath(DBFilterRow2NodeParameters.class).getParent().resolve("node_settings")
                .resolve("DBFilterRow2NodeParameters.xml");
            try (var fis = new FileInputStream(path.toFile())) {
                final var nodeSettings = NodeSettings.loadFromXML(fis);
                return NodeParametersUtil.loadSettings(nodeSettings.getNodeSettings(SettingsType.MODEL.getConfigKey()),
                    DBFilterRow2NodeParameters.class);
            }
        } catch (IOException | InvalidSettingsException e) {
            throw new IllegalStateException(e);
        }
    }

}
