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

import org.apache.commons.lang3.StringUtils;
import org.knime.database.model.DBSchemaObject;
import org.knime.database.model.DBTable;

/**
 *
 * @author Mor_Kalla
 */
public class DefaultDBTable extends DefaultDBColumnContainer implements DBTable {

    /**
     * Constructor for class DefaultDBTable.
     *
     * @param tableName name of the table
     */
    public DefaultDBTable(final String tableName) {
        super(tableName);
    }

    /**
     * Constructor for class DefaultDBTable.
     *
     * @param tableName name of the table
     * @param schemaName name of the schema the table belongs to
     */
    public DefaultDBTable(final String tableName, final String schemaName) {
        super(tableName, schemaName);
    }

    /**
     * Constructor for class DefaultDBTable.
     *
     * @param tableName name of the table
     * @param schemaName name of the schema the table belongs to
     * @param catalogName a database catalog name
     * @since 4.4
     */
    public DefaultDBTable(final String tableName, final String schemaName, final String catalogName) {
        super(tableName, schemaName, catalogName, "TABLE");
    }

    /**
     * Constructor for class DefaultDBTable.
     *
     * @param viewName name of the view
     * @param schemaName name of the schema the view belongs to
     * @param catalogName a database catalog name
     * @param typeName the name of the type or <code>null</code> if unknown
     * @since 4.7
     */
    public DefaultDBTable(final String viewName, final String schemaName, final String catalogName,
        final String typeName) {
        super(viewName, schemaName, catalogName, StringUtils.isBlank(typeName) ? "TABLE" : typeName);
    }

    /**
     * Constructor for class DefaultDBTable.
     *
     * @param schemaObject {@link DBSchemaObject} to get all required information from
     * @since 4.4
     */
    public DefaultDBTable(final DBSchemaObject schemaObject) {
        super(schemaObject);
    }
}
