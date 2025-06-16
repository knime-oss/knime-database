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
 *   Jun 16, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.io.merge2;

import org.knime.core.webui.node.impl.WebUINodeConfiguration;
import org.knime.core.webui.node.impl.WebUINodeFactory;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBSessionPortObject;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings({"restriction", "deprecation"})
public final class DBMerge2NodeFactory extends WebUINodeFactory<DBMerge2NodeModel> {

    @SuppressWarnings("javadoc")
    public DBMerge2NodeFactory() {
        super(CONFIGURATION);
    }

    private static final WebUINodeConfiguration CONFIGURATION = WebUINodeConfiguration.builder() //
        .name("DB Merger") //
        .icon("db_merge.png") //
        .shortDescription("""
                Merges (insert or updates) rows in the database based on the values of the selected columns from \
                the KNIME input table.
                        """) //
        .fullDescription("""
                <a href="https://en.wikipedia.org/wiki/Merge_(SQL)">Merges</a> (insert/updates) all data rows from \
                the selected database table that match the values of a row from the selected KNIME input table \
                columns. All selected column names of the KNIME table need to exactly match the column names from the \
                database. The <i>WHERE</i> column values of the input KNIME data row need to match the values of the \
                database row to update; whereas the <i>SET</i> database column values are replaced by the input KNIME \
                column values. Only the rows matching all values of the selected column of any given input row will \
                be updated. If no matching rows are found, the node inserts new row into the selected database table. \
                The column order of the KNIME table and the database table do not need to match.
                """) //
        .modelSettingsClass(DBMerge2NodeSettings.class) //
        .addExternalResource("https://en.wikipedia.org/wiki/Merge_(SQL)", "Merge") //
        .nodeType(NodeType.Sink) //
        .addInputTable("Data to be merged into the database",
            "KNIME data Table with the data rows to be merged into the database.")
        .addInputPort("DB Connection", DBSessionPortObject.TYPE, "DB Connection to the database.")
        .addOutputTable("Input Data with Merge Status", """
                Input KNIME data table with additional columns providing the number of affected rows in the database \
                and warnings, if checked in the dialog.
                """)//
        .addOutputPort("DB Data", DBDataPortObject.TYPE, "DB Data referencing the selected database table.") //
        .keywords("database", "db", "merge", "DB Merge") //
        .build();

    @Override
    public DBMerge2NodeModel createNodeModel() {
        return new DBMerge2NodeModel(CONFIGURATION);
    }
}
