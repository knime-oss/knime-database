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
package org.knime.database.api;

import org.knime.database.metadata.model.DBSchemaObject;

/**
 * Interface that provides basic methods to create an SQL statement e.g. identifier quoting
 * @author Tobias Koetter, KNIME
 */
public interface DBStatementManipulator {

    //constructor with KNIMEDBProperties e.g. to get the quote identifier

    /**
     * @param identifier the identifier to quote
     * @return the quoted identifier
     */
    String quoteIdentifier(String identifier);


    /**
     * @param schema the optional schema of the table
     * @param table the table to select
     * @return the table representation for a query including schema if present and with quoting if necessary
     */
    String getSQLTableName(String schema, String table);

    /**
     * @param table {@link DBSchemaObject}
     * @return the full name of the table that can be used in SQL statements
     */
    String getSQLTableName(DBSchemaObject table);


    //TK_TODO: We might want to introduce a table name container that contains schema and table


    /**
     * Modifies the query so that it does not return any rows. This is usually used for just getting the result's
     * metadata from the database.
     *
     * @param sql any valid SQL query
     * @return an SQL query
     */
    public SQLQuery forMetadataOnly(final SQLQuery sql);


    //TK_TODO: We might want to introduce a table name container that contains schema and table

    /**
     * Returns a random name for a temporary table.
     *
     * @return a random table name
     */
    public String getTempTableName();

    /**
     *
     * @return terminal character
     */
    String terminalCharacter();

    /**
     * Enrich a name of temporary table if it is needed. For example the # symbol will be added to the name for the MSSQLServre database.
     *
     * @param tempTable temporary table name
     * @return the enriched name of temporary table that can be used in SQL statements
     */
    String enrichTempTableName(String tempTable);

    /**
     *
     * @return representation of TEMPORARY SQL keyword
     */
    String temporary();

    /**
    *
    * @return representation of IF NOT EXISTS SQL keywords
    */
    String ifNotExists();

    /**
     *
     * @return is database support IF NOT EXISTS statement
     */
    boolean supportsIfNotExists();

}
