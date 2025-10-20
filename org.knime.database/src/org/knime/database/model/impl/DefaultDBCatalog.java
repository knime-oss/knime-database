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

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.model.DBCatalog;
import org.knime.database.model.DBSchema;

/**
 * Default DBCatalog implementation.
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 * @since 4.4
 */
public class DefaultDBCatalog implements DBCatalog {

    /**
     * @since 5.9
     */
    @FunctionalInterface
    public interface SchemaProvider {
        /**
         * @param exec {@link ExecutionMonitor}
         * @return an {@link Iterable} of {@link DBSchema} objects
         * @throws CanceledExecutionException if the execution was canceled by the user
         * @throws SQLException if a database throws exception
         */
        Iterable<DBSchema> getSchemas(ExecutionMonitor exec)
                throws CanceledExecutionException, SQLException;
    }

    private static final String DEFAULT_CATALOG = "root";

    private String m_name;
    private Iterable<DBSchema> m_schemas;
    private SchemaProvider m_schemaProvider;
    private Instant m_fetchTime = Instant.ofEpochMilli(0);

    /**
     * Constructor.
     * @param schemas the schemas in this catalog
     * @deprecated since 5.7, use {@link #DefaultDBCatalog(SchemaProvider)} instead
     */
    @Deprecated(since = "5.7")
    public DefaultDBCatalog(final Iterable<DBSchema> schemas) {
        this(DEFAULT_CATALOG, schemas);
    }

    /**
     * Constructor.
     * @param schemaProvider function to provide schemas for this catalog
     * @since 5.9
     */
    public DefaultDBCatalog(final SchemaProvider schemaProvider) {
        this(DEFAULT_CATALOG, schemaProvider);
    }

    /**
     * Constructor.
     * @param name the catalog name
     * @param schemas the schemas in this catalog
     * @deprecated since 5.7, use {@link #DefaultDBCatalog(String, SchemaProvider)} instead
     */
    @Deprecated(since = "5.7")
    public DefaultDBCatalog(final String name, final Iterable<DBSchema> schemas) {
        m_name = name;
        m_schemas = schemas;
        m_schemaProvider = (e) -> schemas;
    }


    /**
     * Constructor.
     * @param name the catalog name
     * @param schemaProvider function to provide schemas for this catalog
     * @since 5.9
     */
    public DefaultDBCatalog(final String name, final SchemaProvider schemaProvider) {
        m_name = name;
        m_schemaProvider = schemaProvider;
    }

    @Override
    public String getName() {
        return m_name;
    }

    @Override
    public Iterable<DBSchema> getSchemas() {
        return m_schemas;
    }

    @Override
    public boolean childrenFetchedAlready() {
        return m_schemas != null;
    }

    @Override
    public Iterable<DBSchema> fetchChildren(final ExecutionMonitor exec)
        throws CanceledExecutionException, SQLException {
        m_schemas = m_schemaProvider.getSchemas(exec);
        m_fetchTime = Instant.now();
        return m_schemas;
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
