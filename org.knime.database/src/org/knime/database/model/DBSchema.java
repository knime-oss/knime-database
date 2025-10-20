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

package org.knime.database.model;

import java.sql.SQLException;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;

/**
 * Interface of DBSchema
 *
 * @author Andisa Dewi, KNIME.com, Berlin, Germany
 */
public interface DBSchema extends DBObject, LazyLoading {

    /**
     * @since 5.9
     */
    @FunctionalInterface
    public interface ContainerProvider {
        /**
         * @param exec {@link ExecutionMonitor}
         * @return an {@link Iterable} of {@link DBSchema} objects
         * @throws CanceledExecutionException if the execution was canceled by the user
         * @throws SQLException if a database throws exception
         */
        Iterable<DBColumnContainer> getContainer(ExecutionMonitor exec)
                throws CanceledExecutionException, SQLException;
    }
    /**
     * Get all column containers (Table, View, etc) ordered by catalog name, schema name, type and item name.
     *
     * @return an ordered Iterable of DBColumnContainer
     */
    Iterable<DBColumnContainer> getColumnContainers();

    /**
     * Get all tables in this schema or <code>null</code> until they are fetched.
     *
     * @return the tables or <code>null</code> until fetched
     * @see #fetchChildren(ExecutionMonitor)
     */
    default Iterable<DBTable> getTables() {
        return StreamSupport.stream(getColumnContainers().spliterator(), false).filter(c -> c instanceof DBTable)
            .map(c -> (DBTable)c).collect(Collectors.toList());
    }

    /**
     * Get all views in this schema or <code>null</code> until they are fetched.
     *
     * @return the views or <code>null</code> until fetched
     * @see #fetchChildren(ExecutionMonitor)
     */
    default Iterable<DBView> getViews() {
        return StreamSupport.stream(getColumnContainers().spliterator(), false).filter(c -> c instanceof DBView)
            .map(c -> (DBView)c).collect(Collectors.toList());
    }

    /**
     * Fetch and get containers.
     *
     * @param executionMonitor the {@link ExecutionMonitor}
     * @return an {@link Iterable} of {@link DBColumnContainer} objects
     * @throws CanceledExecutionException if the operation was canceled by the user
     * @throws SQLException if a database throws exception
     * @since 5.9
     */
    Iterable<DBColumnContainer> fetchChildren(ExecutionMonitor executionMonitor)
        throws CanceledExecutionException, SQLException;

}
