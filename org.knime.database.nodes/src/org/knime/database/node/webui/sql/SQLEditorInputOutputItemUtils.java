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
 *   Sep 16, 2025 (benjaminwilhelm): created
 */
package org.knime.database.node.webui.sql;

import java.util.Collection;

import org.knime.core.data.DataType;
import org.knime.core.node.port.DataTableSpecProvider;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.webui.node.dialog.scripting.InputOutputModel;

/**
 * Utility methods for handling {@link InputOutputModel}s in the context of SQL editors.
 *
 * @author Benjamin Wilhelm, KNIME GmbH, Berlin, Germany
 */
public final class SQLEditorInputOutputItemUtils {

    private SQLEditorInputOutputItemUtils() {
    }

    private static final String FLOW_VARIABLES_SUB_ITEM_TEMPLATE = """
            {{#when subItems.[0].type.id 'eq' 'INTEGER'~}}
              $${I {{~{ subItems.[0].name }~}} }$$
            {{~/when~}}
            {{~#when subItems.[0].type.id 'eq' 'DOUBLE'~}}
              $${D {{~{subItems.[0].name}~}} }$$
            {{~/when~}}
            {{~#when subItems.[0].type.id 'eq' 'STRING'~}}
              $${S {{~{subItems.[0].name}~}} }$$
            {{~/when}}""";

    /**
     * Creates an {@link InputOutputModel} for a table input with the given name and input spec. If the input spec is a
     * {@link DataTableSpecProvider}, the sub-items of the model will be populated with the columns of the input table.
     *
     * @param name The name of the input
     * @param inputSpec The input spec, can be <code>null</code>
     * @return The created {@link InputOutputModel}
     */
    public static InputOutputModel createInputModel(final String name, final PortObjectSpec inputSpec) {
        var builder = InputOutputModel.table().name(name);
        if (inputSpec instanceof DataTableSpecProvider inputSpecProvider) {
            builder //
                .subItemCodeAliasTemplate("{{~{subItems.[0].name}~}}") //
                .subItems(inputSpecProvider.getDataTableSpec(), DataType::getName);
        }
        return builder.build();
    }

    /**
     * Creates an {@link InputOutputModel} for the flow variables.
     *
     * @param flowVariables all available flow variables (also unsupported ones)
     * @return The created {@link InputOutputModel}
     */
    public static InputOutputModel createFlowVarInputModel(final Collection<FlowVariable> flowVariables) {
        return InputOutputModel.flowVariables() //
            .subItemCodeAliasTemplate(FLOW_VARIABLES_SUB_ITEM_TEMPLATE) //
            .subItems(flowVariables, SQLEditorScriptingServiceUtils.FLOW_VARIBALE_FILTER) //
            .build();
    }
}
