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
 *   May 19, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.extension.sqlite.node.connector;

import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_DRIVER_URL_IS_BLANK;
import static org.knime.database.node.connector.ConnectorMessages.DATABASE_IN_THE_IN_MEMORY_MODE;

import java.util.Set;

import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeConfiguration;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.connection.UrlDBConnectionController;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.node.connector.file.FileDBConnectorHelper.LocationType;
import org.knime.database.node.connector.file.FileDBConnectorNodeModel2;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.6
 */
@SuppressWarnings("restriction")
public class SQLiteDBConnectorNodeModel2 extends FileDBConnectorNodeModel2<SQLiteDBConnectorNodeSettings> {

    SQLiteDBConnectorNodeModel2(final WebUINodeConfiguration configuration) {
        super(SQLite.DB_TYPE, configuration, SQLiteDBConnectorNodeSettings.class);
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs,
        final SQLiteDBConnectorNodeSettings modelSettings) throws InvalidSettingsException {
        if (isBlank(getDBUrl(modelSettings, modelSettings.m_locationType, SQLite.DB_TYPE, modelSettings.m_inMemoryName,
            modelSettings.m_dbPath, Set.of()))) {
            throw new InvalidSettingsException(DATABASE_DRIVER_URL_IS_BLANK);
        }
        return super.configure(inSpecs, modelSettings);
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec,
        final SQLiteDBConnectorNodeSettings modelSettings) throws Exception {
        if (modelSettings.m_locationType == LocationType.IN_MEMORY) {
            setWarningMessage(DATABASE_IN_THE_IN_MEMORY_MODE);
        }
        return super.execute(inObjects, exec, modelSettings);
    }

    @Override
    protected DBConnectionController createConnectionController(final SQLiteDBConnectorNodeSettings modelSettings)
        throws InvalidSettingsException {
        return new UrlDBConnectionController(getDBUrl(modelSettings, modelSettings.m_locationType, SQLite.DB_TYPE,
            modelSettings.m_inMemoryName, modelSettings.m_dbPath, Set.of()));
    }

    @Override
    protected void validateSessionInfoSettings(final SQLiteDBConnectorNodeSettings modelSettings)
        throws InvalidSettingsException {
    }
}
