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
 *   Jan 28, 2025 (david): created
 */
package org.knime.database.node.utility.extractor;

import org.knime.core.node.port.flowvariable.FlowVariablePortObject;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeConfiguration;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeFactory;
import org.knime.database.port.DBDataPortObject;

/**
 * The factory for the DB Query Extractor node.
 *
 * @author David Hickey, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
public class DBQueryExtractorNodeFactory extends WebUINodeFactory<DBQueryExtractorNodeModel> {

    /**
     * Constructor for the DB Query Extractor node factory.
     */
    public DBQueryExtractorNodeFactory() {
        super(CONFIGURATION);
    }

    @Override
    public DBQueryExtractorNodeModel createNodeModel() {
        return new DBQueryExtractorNodeModel();
    }

    private static final WebUINodeConfiguration CONFIGURATION = WebUINodeConfiguration.builder() //
        .name("DB Query Extractor") //
        .icon("sqlextract.png") //
        .shortDescription("Extracts the SQL query from the input DB Data port.") //
        .fullDescription("""
                This node extracts the SQL query from the input DB Data port \
                and creates a flow variable and a KNIME data table containing \
                the query.
                """) //
        .modelSettingsClass(DBQueryExtractorNodeSettings.class) //
        .addInputPort( //
            "Input DB table", //
            DBDataPortObject.TYPE, //
            "DB Data with the database query to extract." //
        ) //
        .addOutputPort( //
            "SQL query flow variable", //
            FlowVariablePortObject.TYPE, //
            "The database query as a flow variable." //
        ) //
        .addOutputPort( //
            "SQL query table", //
            DBDataPortObject.TYPE, //
            "The database query as a string cell in a table with 1 row and 1 column." //
        ) //
        .keywords("database", "filter", "column", "exclude", "include", "table", "sql") //
        .build();
}
