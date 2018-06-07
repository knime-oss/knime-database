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
 * -------------------------------------------------------------------
 *
 * History
 *   May 14, 2018 (Gal Rubinstein): created
 *
 */
package org.knime.database.node.manipulation.filter.column;

import java.sql.SQLException;
import java.util.Arrays;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.util.filter.column.DataColumnSpecFilterConfiguration;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.columnfilter.DBColumnFilter;
import org.knime.database.agent.columnfilter.DBColumnFilterParameters;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.node.DBDataNodeModel;
import org.knime.database.session.DBSession;

/**
 * Database column filter node model.
 *
 * @author Gal Rubinstein
 */
final class DBColumnFilterNodeModel extends DBDataNodeModel {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBColumnFilterNodeModel.class);

    /**
     * Stored filtered columns in node.
     */
    private DataColumnSpecFilterConfiguration m_includedColumnSpec = DBColumnFilterConfig.createColumnDataSpec();

    @Override
    protected DBDataObject configure(final DBSession session, final DBDataObject data) throws InvalidSettingsException {
        try {
            return createDBDataObject(new ExecutionMonitor(), session, data,
                m_includedColumnSpec.applyTo(data.getKNIMETableSpec()).getIncludes());
        } catch (CanceledExecutionException | SQLException e) {
            throw new InvalidSettingsException(e);
        }
    }

    @Override
    protected DBDataObject execute(final ExecutionContext exec, final DBSession session, final DBDataObject data)
        throws Exception {

        return createDBDataObject(exec, session, data,
            m_includedColumnSpec.applyTo(data.getKNIMETableSpec()).getIncludes());
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_includedColumnSpec.saveConfiguration(settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_includedColumnSpec.loadConfigurationInModel(settings);
    }

    private static DBDataObject createDBDataObject(final ExecutionMonitor exec, final DBSession session,
        final DBDataObject data, final String[] includeColumns) throws CanceledExecutionException, SQLException {
        if (includeColumns == null || includeColumns.length == 0) {
            throw new IllegalArgumentException("column include list cannot be empty.");
        }
        SQLQuery newQuery = null;
        if (includeColumns.length == data.getDBTableSpec().getColumns().length) {
            LOGGER.warn("All columns included return input query.");
            newQuery = data.getQuery();
        } else {
            final DBColumnFilterParameters params =
                new DBColumnFilterParameters(Arrays.asList(includeColumns), data.getQuery());
            newQuery = session.getAgent(DBColumnFilter.class).createColumnFilteringQuery(params);
        }
        return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, newQuery);
    }
}
