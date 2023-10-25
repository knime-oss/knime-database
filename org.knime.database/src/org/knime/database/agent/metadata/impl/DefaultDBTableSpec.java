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
 * ------------------------------------------------------------------------
 */

package org.knime.database.agent.metadata.impl;

import java.sql.JDBCType;
import java.sql.SQLType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.config.Config;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;
import org.knime.database.DBTableSpec;
import org.knime.database.model.DBColumn;
import org.knime.database.model.impl.DefaultDBColumn;
import org.knime.datatype.mapping.ExternalDataColumnSpec;
import org.knime.datatype.mapping.ExternalDataTableSpec;

/**
 * Default implementation of the {@link DBTableSpec} interface.
 *
 * @author Tobias Koetter, KNIME
 */
public class DefaultDBTableSpec implements DBTableSpec {

    private static final String CFG_COL = "dbCol_";

    private static final String CFG_TYPE = "colType";

    private static final String CFG_TYPE_NAME = "colTypeName";

    private static final String CFG_NAME = "colName";

    private static final String CFG_ALIAS = "colAlias";

    private DBColumn[] m_columns;

    /**
     * Constructs a {@link DefaultDBTableSpec} object.
     *
     * @param columns the database column specification
     */
    public DefaultDBTableSpec(final DBColumn[] columns) {
        m_columns = Objects.requireNonNull(columns, "columns");
    }

    @Override
    public DBColumn[] getColumns() {
        return m_columns;
    }

    @Override
    public Iterator<DBColumn> iterator() {
        return Arrays.stream(m_columns).iterator();
    }

    @Override
    public int getColumnCount() {
        return m_columns.length;
    }

    /**
     * Load state from an external configuration.
     *
     * @param config {@link Config} to read from
     * @return new {@link DBTableSpec} based on the input {@link Config}
     * @throws InvalidSettingsException if the {@link Config} is invalid
     */
    public static DBTableSpec load(final ConfigRO config) throws InvalidSettingsException {
        final int length = config.getChildCount();
        final DBColumn[] cols = new DBColumn[length];
        for (int i = 0; i < length; i++) {
            final Config colConf = config.getConfig(CFG_COL + i);
            cols[i] = new DefaultDBColumn(colConf.getString(CFG_NAME), colConf.getString(CFG_ALIAS, null),
                JDBCType.valueOf(colConf.getString(CFG_TYPE)), colConf.getString(CFG_TYPE_NAME));
        }
        return new DefaultDBTableSpec(cols);
    }

    /**
     * Save current state to an external configuration.
     *
     * @param config {@link Config} to write to
     */
    public void save(final ConfigWO config) {
        for (int i = 0, length = m_columns.length; i < length; i++) {
            final DBColumn col = m_columns[i];
            final Config colConf = config.addConfig(CFG_COL + i);
            colConf.addString(CFG_NAME, col.getName());
            colConf.addString(CFG_ALIAS, col.getAlias().orElse(null));
            colConf.addString(CFG_TYPE_NAME, col.getColumnTypeName());
            colConf.addString(CFG_TYPE, col.getColumnType().getName());
        }
    }

    @Override
    public ExternalDataTableSpec<SQLType> toExternalDataTableSpec() {
        final List<ExternalDataColumnSpec<SQLType>> columns = new ArrayList<>(m_columns.length);
        for (final DBColumn column : m_columns) {
            columns.add(new ExternalDataColumnSpec<SQLType>(column.getAlias().orElse(column.getName()),
                    column.getColumnType()));
        }
        return new ExternalDataTableSpec<>(columns);
    }

}
