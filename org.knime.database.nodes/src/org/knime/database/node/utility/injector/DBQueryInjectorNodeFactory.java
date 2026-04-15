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
 *   Jan 29, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.utility.injector;

import org.knime.core.node.port.flowvariable.FlowVariablePortObject;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeConfiguration;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeFactory;
import org.knime.database.port.DBDataPortObject;

/**
 * WebUI node factory for the "DB Query Injector" node.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
public class DBQueryInjectorNodeFactory extends WebUINodeFactory<DBQueryInjectorNodeModel> {

    /**
     *
     */
    public DBQueryInjectorNodeFactory() {
        super(CONFIGURATION);
    }

    @Override
    public DBQueryInjectorNodeModel createNodeModel() {
        return new DBQueryInjectorNodeModel();
    }

    private static final WebUINodeConfiguration CONFIGURATION = WebUINodeConfiguration.builder() //
        .name("DB Query Injector") //
        .icon("sqlinject.png") //
        .shortDescription("""
                Creates a DB Data port from the input DB Connection and a string variable with the SQL query \
                to use.
                """) //
        .fullDescription("""
                This node injects an SQL query into a DB Connection port. The result is a DB Data port with the \
                input DB Connection and the SQL query from the selected string flow variable.
                """) //
        .modelSettingsClass(DBQueryInjectorNodeSettings.class) //
        .nodeType(NodeType.Source)
        .addInputPort("DB Connection", DBDataPortObject.TYPE, "DB Connection to the database.") //
        .addInputPort("SQL query", FlowVariablePortObject.TYPE, "Flow variable port with the SQL query.")
        .addOutputPort("DB Data", DBDataPortObject.TYPE, "DB Data with the query from the flow variable.") //
        .keywords("database", "query", "run", "inject", "SQL", "execute") //
        .build();
}
