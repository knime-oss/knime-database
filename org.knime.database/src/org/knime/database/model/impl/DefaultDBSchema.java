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

package org.knime.database.model.impl;

import java.sql.SQLException;
import java.time.Instant;
import java.util.Collection;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBSchema;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBSchema implements DBSchema {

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
     * Unknown schema name used in {@link #DefaultDBSchema(Collection)} constructor.
     * @since 4.4
     */
    public static final String DEFAULT_SCHEMA = "DEFAULT";

    private final String m_name;

    private Iterable<DBColumnContainer> m_columnContainers;

    private final ContainerProvider m_containerProvider;

    private Instant m_fetchTime = Instant.ofEpochMilli(0);


    /**
     * Constructor for class DefaultDBSchema.
     *
     * @param columnContainers e.g. tables or views ordered by catalog name, schema name, type and item name.
     * @since 4.4
     * @deprecated since 5.7, use {@link #DefaultDBSchema(ContainerProvider)} instead
     */
    @Deprecated(since = "5.7")
    public DefaultDBSchema(final Collection<DBColumnContainer> columnContainers) {
        this(DEFAULT_SCHEMA, columnContainers);
    }

    /**
     * Constructor for class DefaultDBSchema.
     *
     * @param containerProvider function to provide column containers for this schema
     * @since 5.9
     */
    public DefaultDBSchema(final ContainerProvider containerProvider) {
        this(DEFAULT_SCHEMA, containerProvider);
    }
    /**
     * Constructor for class DefaultDBSchema.
     *
     * @param name schema name
     * @param columnContainers e.g. tables or views ordered by catalog name, schema name, type and item name.
     * @deprecated since 5.7, use {@link #DefaultDBSchema(String, ContainerProvider)} instead
     */
    @Deprecated(since = "5.7")
    public DefaultDBSchema(final String name, final Collection<DBColumnContainer> columnContainers) {
        m_name = name;
        m_columnContainers = columnContainers;
        m_containerProvider = (e) -> columnContainers;
    }

    /**
     * Constructor for class DefaultDBSchema.
     *
     * @param name schema name
     * @param containerProvider function to provide column containers for this schema
     * @since 5.9
     */
    public DefaultDBSchema(final String name, final ContainerProvider containerProvider) {
        m_name = name;
        m_containerProvider = containerProvider;
    }
    @Override
    public String getName() {
        return m_name;
    }

    @Override
    public Iterable<DBColumnContainer> getColumnContainers() {
        return m_columnContainers;
    }

    @Override
    public boolean childrenFetchedAlready() {
        return m_columnContainers != null;
    }

    @Override
    public Iterable<DBColumnContainer> fetchChildren(final ExecutionMonitor executionMonitor)
        throws CanceledExecutionException, SQLException {
        m_columnContainers = m_containerProvider.getContainer(executionMonitor);
        m_fetchTime = Instant.now();
        return m_columnContainers;
    }

    /**
     * @since 5.7
     */
    @Override
    public Instant getFetchTime() {
        return m_fetchTime;
    }


    @Override
    public String toString() {
        return getName();
    }

}
