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
 */
package org.knime.database.node.manipulation.sorter;

import java.sql.SQLException;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.DBAgent;
import org.knime.database.agent.node.manipulation.sorter.DBSorterAgent;
import org.knime.database.agent.node.manipulation.sorter.SortOrder;
import org.knime.database.agent.node.manipulation.sorter.impl.DefaultDBSorterAgent;
import org.knime.database.node.DBDataNodeModel;
import org.knime.database.session.DBSession;

/**
 * The node model for Database Sorter node.
 *
 * @author Mor Kalla
 */
final class DBSorterNodeModel extends DBDataNodeModel {

    /**
     * Settings key for sort columns.
     */
    static final String CFG_COLUMNS = "columns";

    /**
     * Settings key for ascending sort.
     */
    static final String CFG_SORT_ORDERS = "sortOrders";

    private String[] m_columns = new String[0];

    private SortOrder[] m_sortOrders = new SortOrder[0];

    @Override
    protected DBDataObject configure(final DBSession session, final DBDataObject dbDataObject)
        throws InvalidSettingsException {
        final DataTableSpec spec = dbDataObject.getKNIMETableSpec();
        for (String columnName : m_columns) {
            if (!spec.containsName(columnName)) {
                throw new InvalidSettingsException("Can't filter according to selected column \"" + columnName + "\".");
            }
        }

        final DBAgent agent = session.getAgent();
        final DBSorterAgent sorterAgent = new DefaultDBSorterAgent(agent.getDialect(), agent.getDialectParameters());

        final SQLQuery newQuery = sorterAgent.createSorterQuery(dbDataObject.getQuery(), m_columns, m_sortOrders);

        try {
            return agent.getDBMetaDataReader().getDBDataObject(new ExecutionMonitor(), newQuery);
        } catch (CanceledExecutionException | SQLException e) {
            throw new InvalidSettingsException(e);
        }
    }

    @Override
    protected DBDataObject execute(final ExecutionContext exec, final DBSession session, final DBDataObject data)
        throws Exception {
        exec.setMessage("Retrieving metadata from database");
        final DBAgent agent = session.getAgent();
        final DBSorterAgent sorterAgent = new DefaultDBSorterAgent(agent.getDialect(), agent.getDialectParameters());

        final SQLQuery newQuery = sorterAgent.createSorterQuery(data.getQuery(), m_columns, m_sortOrders);
        return session.getAgent().getDBMetaDataReader().getDBDataObject(exec, newQuery);
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        settings.addStringArray(CFG_COLUMNS, m_columns);

        final boolean[] ascValues = new boolean[m_sortOrders.length];
        for (int i = 0; i < m_sortOrders.length; i++) {
            ascValues[i] = m_sortOrders[i] == SortOrder.ASCENDING;
        }
        settings.addBooleanArray(CFG_SORT_ORDERS, ascValues);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        settings.getStringArray(CFG_COLUMNS);
        settings.getBooleanArray(CFG_SORT_ORDERS);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_columns = settings.getStringArray(CFG_COLUMNS);

        final boolean[] ascValues = settings.getBooleanArray(CFG_SORT_ORDERS);
        m_sortOrders = new SortOrder[ascValues.length];
        for (int i = 0; i < ascValues.length; i++) {
            m_sortOrders[i] = ascValues[i] ? SortOrder.ASCENDING : SortOrder.DESCENDING;
        }
    }
}
