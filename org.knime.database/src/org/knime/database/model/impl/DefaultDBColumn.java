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

import static java.util.Objects.requireNonNull;

import java.sql.SQLType;
import java.util.Optional;

import org.knime.database.model.DBColumn;

/**
 *
 * @author Tobias Koetter, KNIME
 */
public class DefaultDBColumn implements DBColumn {

    private String m_name;

    private Optional<String> m_alias;

    private SQLType m_columnType;

    private String m_columnTypeName;

    /**
     * @param name column name
     * @param columnType column {@link SQLType}
     * @param columnTypeName column type name
     *
     */
    public DefaultDBColumn(final String name, final SQLType columnType, final String columnTypeName) {
        this(name, null, columnType, columnTypeName);
    }

    /**
     * @param name column name
     * @param alias the alias of the column that should be used instead of the name (optional)
     * @param columnType column {@link SQLType}
     * @param columnTypeName column type name
     * @since 5.2
     *
     */
    public DefaultDBColumn(final String name, final String alias, final SQLType columnType,
        final String columnTypeName) {
        m_name = requireNonNull(name, "name");
        m_alias = Optional.ofNullable(alias);
        m_columnType = requireNonNull(columnType, "columnType");
        m_columnTypeName = requireNonNull(columnTypeName, "columnTypeName");
    }

    @Override
    public String getName() {
        return m_name;
    }

    @Override
    public Optional<String> getAlias() {
        return m_alias;
    }

    @Override
    public String getColumnTypeName() {
        return m_columnTypeName;
    }

    @Override
    public SQLType getColumnType() {
        return m_columnType;
    }

    @Override
    public String toString() {
        return getName();
    }

}
