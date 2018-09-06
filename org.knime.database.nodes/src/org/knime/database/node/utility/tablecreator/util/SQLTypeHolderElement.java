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
 *   Aug 14, 2018 (Mor Kalla): created
 */
package org.knime.database.node.utility.tablecreator.util;

import java.sql.JDBCType;
import java.sql.SQLType;
import java.util.Optional;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;

/**
 * Column row element that holds a selected SQL type.
 *
 * @author Mor Kalla
 */
public abstract class SQLTypeHolderElement extends RowElement {

    private static final String CFG_SQL_TYPE = "sqlType";

    private static final String CFG_SQL_TYPE_STRING = "sqlTypeString";

    private SQLTypeUI m_sqlType;

    /**
     * Constructs a {@link SQLTypeHolderElement}.
     *
     * @param prefix the prefix for the element
     * @param sqlType the {@link SQLTypeUI} to store
     */
    protected SQLTypeHolderElement(final String prefix, final SQLTypeUI sqlType) {
        super(prefix);
        m_sqlType = sqlType;
    }

    /**
     * Constructs a {@link SQLTypeHolderElement}.
     *
     * @param prefix the prefix for the element
     * @param settings the {@link NodeSettingsRO} object
     */
    public SQLTypeHolderElement(final String prefix, final NodeSettingsRO settings) {
        super(prefix, settings);
    }

    /**
     * Returns the SQL data type.
     *
     * @return the sqlType
     */
    public SQLTypeUI getSqlType() {
        return m_sqlType;
    }

    /**
     * Sets the SQL data type.
     *
     * @param sqlType the sqlType to set
     */
    public void setSqlType(final SQLTypeUI sqlType) {
        m_sqlType = sqlType;
    }

    /**
     * Saves the SQL type specific settings.
     *
     * @param settings the {@link NodeSettingsWO} to save into
     */
    protected void saveSqlType(final NodeSettingsWO settings) {
        final SQLTypeUI sqlTypeUI = getSqlType();
        final Optional<SQLType> sqlType = sqlTypeUI.getSqlType();
        final String sqlTypeString = sqlTypeUI.toString();

        sqlType.ifPresent(sqlType1 -> settings.addString(CFG_SQL_TYPE, sqlType1.getName()));

        settings.addString(CFG_SQL_TYPE_STRING, sqlTypeString);
    }

    /**
     * Loads the SQL type specific settings.
     *
     * @param settings the {@link NodeSettingsRO} to load from
     * @throws InvalidSettingsException if settings are invalid
     */
    protected void loadSqlType(final NodeSettingsRO settings) throws InvalidSettingsException {
        final String sqlTypeString = settings.getString(CFG_SQL_TYPE_STRING);

        if (settings.containsKey(CFG_SQL_TYPE)) {
            final SQLType type = JDBCType.valueOf(settings.getString(CFG_SQL_TYPE));
            m_sqlType = new SQLTypeUI(type, sqlTypeString);
        } else {
            m_sqlType = new SQLTypeUI(sqlTypeString);
        }
    }

}
