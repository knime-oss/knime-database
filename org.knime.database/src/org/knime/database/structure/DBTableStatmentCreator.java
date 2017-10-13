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
 *   Sep 21, 2017 (Tobias): created
 */
package org.knime.database.structure;

import java.util.Optional;

import org.knime.database.api.DBStatementManipulator;
import org.knime.database.api.SQLDialect;
import org.knime.database.api.SQLQuery;
import org.knime.database.metadata.model.DBSchemaObject;

/**
 * Interface that provides methods to create a new DB table.
 * @author Tobias Koetter, KNIME
 */
public interface DBTableStatmentCreator {


    /**
     * Returns the {@link SQLQuery} to check if a table exists if no query is returned the DB provides means to deal
     * with existing tables in the create table statement e.g. CREAT TABLE IF NOT EXISTS.
     * @return the optional {@link SQLQuery} to check if a table exists
     */
    Optional<SQLQuery> getTableExistsStatment();

    /**
     * @return the {@link SQLQuery} that creates a new table
     */
    SQLQuery getCreateTableStatment();


    /**
     * Builder interface to produce the {@link DBTableStatmentCreator} object.
     *
     * @author Viktor Buria, KNIME
     */
    interface Builder {

        Builder build(SQLDialect sqlDialect, DBStatementManipulator statementManipulator);

        Builder withTable(DBSchemaObject schemaObject);

        Builder withColumns(DBColumn[] columns);

        Builder withKeys(DBKey[] keys);

        Builder withTemporary();

        Builder withNotExists();

        Builder withAdditionalSQLStatement(String additionalStatement);

    }
}
