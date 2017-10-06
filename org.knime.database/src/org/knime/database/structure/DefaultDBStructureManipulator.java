/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   Sep 27, 2017 (Viktor_Buria): created
 */
package org.knime.database.structure;

import static java.util.Objects.requireNonNull;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.api.SQLQuery;
import org.knime.database.api.TransactionHandler;
import org.knime.database.core.AutoRollback;
import org.knime.database.core.AutoSetAutoCommit;
import org.knime.database.metadata.model.DBSchemaObject;

/**
 *
 * @author Viktor Buria, KNIME
 */
public class DefaultDBStructureManipulator implements DBStructureManipulator {

    private Connection m_connection;

    private TransactionHandler m_transactionHandler;

    private KNIMEDBProperties m_knimedbProperties;

    public DefaultDBStructureManipulator(final Connection connection, final TransactionHandler transactionHandler,
        final KNIMEDBProperties knimedbProperties) {
        requireNonNull(connection);
        requireNonNull(transactionHandler);
        requireNonNull(knimedbProperties);

        m_connection = connection;
        m_transactionHandler = transactionHandler;
        m_knimedbProperties = knimedbProperties;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void dropTable(final ExecutionMonitor executionMonitor, final DBSchemaObject schemaObject)
        throws CanceledExecutionException {
        executionMonitor.checkCanceled();

        try (final Statement statement = m_connection.createStatement();
                final AutoSetAutoCommit setAutoCommit = new AutoSetAutoCommit(m_connection, false);
                final AutoRollback autoRollback = new AutoRollback(m_connection)) {

            final String query =
                String.format("DROP TABLE %s.%s", schemaObject.getSchemaName(), schemaObject.getName());
            statement.execute(query);
            autoRollback.commit();

        } catch (SQLException ex) {
            throw new CanceledExecutionException(ex.getMessage());
        }

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void createTable(final ExecutionMonitor executionMonitor, final DBTableStatmentCreator statmentCreator)
        throws CanceledExecutionException {
        executionMonitor.checkCanceled();
        try (final Statement statement = m_connection.createStatement();
                final AutoSetAutoCommit setAutoCommit = new AutoSetAutoCommit(m_connection, false);
                final AutoRollback autoRollback = new AutoRollback(m_connection)) {
            final SQLQuery query = statmentCreator.getCreateTableStatment();
            statement.execute(query.getQuery());
            m_connection.commit();
        } catch (SQLException ex) {
            throw new CanceledExecutionException(ex.getMessage());
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void createTableAsSelect(final ExecutionMonitor executionMonitor, final DBSchemaObject schemaObject,
        final SQLQuery query) throws CanceledExecutionException {
        // TODO Auto-generated method stub
    }

}
