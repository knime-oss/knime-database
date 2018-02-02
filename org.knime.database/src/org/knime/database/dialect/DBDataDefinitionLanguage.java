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
 *   Jan 15, 2018 (Noemi_Balassa): created
 */
package org.knime.database.dialect;

import org.knime.database.SQLQuery;
import org.knime.database.model.DBSchemaObject;

/**
 * Methods for creating DDL (Data Definition Language) statements.
 *
 * @author Noemi_Balassa
 */
public interface DBDataDefinitionLanguage {
    /**
     * @param parameters the parameters controlling the {@code CREATE TABLE} statement creation.
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return the {@link SQLQuery} that creates a new table
     */
    SQLQuery getCreateTableStatment(CreateTableParameters parameters, DBDialectParameters dialectParameters);

    /**
     * @param schemaObject the {@link DBSchemaObject} with the name of the table to create.
     * @param sql the {@link SQLQuery} that should be used to create the table
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return the array of {@link SQLQuery} statements that creates a table with the given name from the given sql
     *         query
     */
    SQLQuery[] getCreateTableAsSelectStatement(DBSchemaObject schemaObject, SQLQuery sql,
        DBDialectParameters dialectParameters);

    /**
     * @param schemaObject the {@link DBSchemaObject} that describes the table that should be deleted.
     * @param cascade <code>true</code> if the cascade option should be used
     * @param dialectParameters the dialect-specific parameters controlling statement creation.
     * @return the {@link SQLQuery} statement to drop the given table
     */
    SQLQuery getDropTableStatement(DBSchemaObject schemaObject, boolean cascade, DBDialectParameters dialectParameters);
}
