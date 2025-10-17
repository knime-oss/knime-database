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
import java.sql.SQLType;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.util.Pair;
import org.knime.database.DBDataObject;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.model.DBColumn;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBSchemaObject;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBColumnContainer implements DBColumnContainer {

    private Iterable<DBColumn> m_columns;

    private DBMetadataReader m_metadataReader;

    private final String m_tableName;

    private final Optional<String> m_schema;

    private final Optional<String> m_catalog;

    private final Optional<String> m_typeName;

    private Instant m_fetchTime = Instant.ofEpochMilli(0);

    /**
     * Constructs a {@link DefaultDBColumnContainer} object.
     *
     * @param tableName a database table name
     */
    public DefaultDBColumnContainer(final String tableName) {
        this(tableName, null);
    }

    /**
     * Constructs a {@link DefaultDBColumnContainer} object with database schema.
     *
     * @param tableName a name of database table
     * @param schemaName a database schema name
     */
    public DefaultDBColumnContainer(final String tableName, final String schemaName) {
        this(tableName, schemaName, null);
    }

    /**
     * Constructs a {@link DefaultDBColumnContainer} object.
     *
     * @param schemaObject {@link DBSchemaObject} to wrap into a {@link DBColumnContainer}
     * @since 4.4
     */
    public DefaultDBColumnContainer(final DBSchemaObject schemaObject) {
        this(schemaObject, null);
    }

    /**
     * Constructs a {@link DefaultDBColumnContainer} object.
     *
     * @param schemaObject {@link DBSchemaObject} to wrap into a {@link DBColumnContainer}
     * @param typeName the name of the type or <code>null</code> if unknown
     * @since 4.7
     */
    public DefaultDBColumnContainer(final DBSchemaObject schemaObject, final String typeName) {
        m_tableName = schemaObject.getName();
        m_schema = schemaObject.getSchema();
        m_catalog = schemaObject.getCatalog();
        m_typeName = StringUtils.isBlank(typeName) ? Optional.empty() : Optional.of(typeName);
    }

    /**
     * Constructs a {@link DefaultDBColumnContainer} object with database schema.
     *
     * @param tableName a name of database table
     * @param schemaName a database schema name
     * @param catalogName a database catalog name
     * @since 4.4
     */
    public DefaultDBColumnContainer(final String tableName, final String schemaName, final String catalogName) {
        this(tableName, schemaName, catalogName, null);
    }

    /**
     * Constructs a {@link DefaultDBColumnContainer} object with database schema.
     *
     * @param tableName a name of database table
     * @param schemaName a database schema name
     * @param catalogName a database catalog name
     * @param typeName the name of the type or <code>null</code> if unknown
     * @since 4.7
     */
    public DefaultDBColumnContainer(final String tableName, final String schemaName, final String catalogName,
        final String typeName) {
        m_tableName = tableName;
        m_schema = StringUtils.isBlank(schemaName) ? Optional.empty() : Optional.of(schemaName);
        m_catalog = StringUtils.isBlank(catalogName) ? Optional.empty() : Optional.of(catalogName);
        m_typeName = StringUtils.isBlank(typeName) ? Optional.empty() : Optional.of(typeName);
    }

    /**
     * @param metadataReader the metadataReader to set
     */
    public void setMetadataReader(final DBMetadataReader metadataReader) {
        m_metadataReader = metadataReader;
    }

    @Override
    public String getName() {
        return m_tableName;
    }

    /**
     * @since 4.7
     */
    @Override
    public Optional<String> getTypeName() {
        return m_typeName;
    }

    @Override
    public String getSchemaName() {
        return m_schema.orElse("");
    }

    @Override
    public Optional<String> getSchema() {
        return m_schema;
    }

    @Override
    public Optional<String> getCatalog() {
        return m_catalog;
    }

    @Override
    public String toString() {
        return getName();
    }

    @Override
    public boolean isColumnsFetchedAlready() {
        return m_columns != null;
    }

    @Override
    public Iterable<DBColumn> getStoredColumns() {
        return m_columns;
    }

    @Override
    public Iterable<Pair<DBColumn, DataType>> fetchColumns(final ExecutionMonitor executionMonitor,
        final DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {
        final DBDataObject dbDataObject =
            m_metadataReader.getDBDataObject(executionMonitor, this, externalToKnime);

        final List<DBColumn> dbColumns = Arrays.asList(dbDataObject.getDBTableSpec().getColumns());
        m_columns = dbColumns;
        m_fetchTime = Instant.now();

        final DataTableSpec knimeTableSpec = dbDataObject.getKNIMETableSpec();
        return dbColumns.stream().map(
            column -> new Pair<>(column, knimeTableSpec.getColumnSpec(column.getName()).getType()))
            .collect(Collectors.toList());
    }

    @Override
    public Instant getFetchTime() {
        return m_fetchTime;
    }

}
