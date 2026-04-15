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
 *   Jun 25, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.io.write2;

import org.knime.node.parameters.legacy.nodeimpl.WebUINodeConfiguration;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeFactory;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBSessionPortObject;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings({"restriction", "deprecation"})
public class DBWrite2NodeFactory extends WebUINodeFactory<DBWrite2NodeModel> {

    @SuppressWarnings("javadoc")
    public DBWrite2NodeFactory() {
        super(CONFIGURATION);
    }

    private static final WebUINodeConfiguration CONFIGURATION = WebUINodeConfiguration.builder() //
        .name("DB Writer") //
        .icon("db_writer.png") //
        .shortDescription("""
                Inserts the selected rows in the database based on the selected columns from the input table.
                Creates a new table if the table does not exist.
                        """) //
        .fullDescription("""
                <a href="https://en.wikipedia.org/wiki/Insert_(SQL)">Inserts</a> data rows into the database \
                based on the selected columns from the input table. <br/>
                If the database table does not exist it will be created by the node prior inserting the \
                values. The new table will have a column for each input KNIME column. The database column \
                name will be the same as the name of the input KNIME column. The database type is derived \
                from the given KNIME type based on the output type mapping rules specified in the "Output \
                Type Mapping" tab. All database columns will allow missing values (NULL). Please use the \
                <i>DB Table Creator</i> node if you want to control the properties of the created database \
                table. <br/>
                If the table already exists in the database all selected column names need to exactly match \
                the column names within the database table.
                """) //
        .modelSettingsClass(DBWrite2NodeSettings.class) //
        .nodeType(NodeType.Sink) //
        .addInputTable("Data to write into the database",
            "KNIME data table with the data rows to write into the database.")
        .addInputPort("DB Connection", DBSessionPortObject.TYPE, "DB Connection to the database.")
        .addOutputTable("Input Data with Write Status", """
                Input KNIME data table with additional columns providing the number of affected rows in the database \
                and warnings, if checked in the dialog.
                    """)
        .addOutputPort("DB Data", DBDataPortObject.TYPE, "DB Data referencing the selected database table.") //
        .keywords("database", "db", "write", "insert", "drop", "append") //
        .build();

    @Override
    public DBWrite2NodeModel createNodeModel() {
        return new DBWrite2NodeModel(CONFIGURATION);
    }
}
