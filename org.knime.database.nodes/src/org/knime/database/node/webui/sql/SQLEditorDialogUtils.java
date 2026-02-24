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
 *   22 Dec 2025 (chaubold): created
 */
package org.knime.database.node.webui.sql;

import java.sql.SQLType;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.workflow.FlowObjectStack;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.node.workflow.VariableType;
import org.knime.core.webui.node.dialog.scripting.AbstractDefaultScriptingNodeDialog.StaticCompletionItem;
import org.knime.core.webui.node.dialog.scripting.InputOutputModel;
import org.knime.core.webui.node.dialog.scripting.InputOutputModel.InputOutputModelSubItem;
import org.knime.core.webui.node.dialog.scripting.InputOutputModel.InputOutputModelSubItemType;
import org.knime.core.webui.node.dialog.scripting.WorkflowControl;
import org.knime.core.webui.node.dialog.scripting.WorkflowControl.InputPortInfo;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.model.DBColumn;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBPortObject;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Utility class providing helper methods and templates for database scripting nodes.
 *
 * @author Carsten Haubold, KNIME GmbH, Konstanz, Germany
 */
public final class SQLEditorDialogUtils {

    private SQLEditorDialogUtils() {
    }

    /**
     * Handlebars template for table column name insertion in SQL scripts: "$column-name$".
     */
    private static final String TABLE_COLUMN_ALIAS_TEMPLATE = "${{~{ subItems.[0].name }~}}$";

    /**
     * Handlebars template for DB column name insertion in SQL scripts: Always use the insertion text because we set it
     * to the correctly delimited column name.
     */
    private static final String DB_COLUMN_ALIAS_TEMPLATE = "{{{ subItems.[0].insertionText }}}";

    /**
     * Handlebars template for flow variable insertion in SQL scripts with type prefixes (I, D, S).
     */
    public static final String FLOWVAR_ALIAS_TEMPLATE = """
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
     * Set of flow variable types supported in database scripting nodes (String, Integer, Double).
     */
    public static final Set<VariableType<?>> SUPPORTED_VARIABLE_TYPES =
        Set.of(VariableType.StringType.INSTANCE, VariableType.IntType.INSTANCE, VariableType.DoubleType.INSTANCE);

    private static char getFlowVariableTypePrefix(final FlowVariable variable) {
        if (variable.getVariableType().getSimpleType() == Double.class) {
            return 'D';
        } else if (variable.getVariableType().getSimpleType() == String.class) {
            return 'S';
        } else if (variable.getVariableType().getSimpleType() == Integer.class) {
            return 'I';
        }
        throw new IllegalArgumentException(
            "Flow Variable is of unsupported type: " + variable.getVariableType().getIdentifier());
    }

    /**
     * Creates input models for the given input specifications of a DB scripting node.
     *
     * @param inputInfo the input port information array (see {@link WorkflowControl#getInputInfo()})
     * @return list of input models based on the provided specifications
     */
    public static List<InputOutputModel> createInputModels(final InputPortInfo[] inputInfo) {
        var models = new ArrayList<InputOutputModel>();
        for (InputPortInfo info : inputInfo) {

            // Table port
            if (BufferedDataTable.TYPE.equals(info.portType())) {
                var builder = InputOutputModel.table().name("Input table");
                if (info.portSpec() instanceof DataTableSpec tableSpec) {
                    builder //
                        .subItemCodeAliasTemplate(TABLE_COLUMN_ALIAS_TEMPLATE) //
                        .subItems(tableSpec, DataType::getName);
                }
                models.add(builder.build());
            } else if (DBDataPortObject.TYPE.equals(info.portType())) {
                // DB data port
                var builder = InputOutputModel.portObject(DBDataPortObject.TYPE).name("DB data");
                if (info.portSpec() instanceof DBDataPortObjectSpec dbSpec) {
                    builder //
                        .subItemCodeAliasTemplate(DB_COLUMN_ALIAS_TEMPLATE) //
                        .subItems(createDBInputSubItems(dbSpec));
                }
                models.add(builder.build());
            }

            // else: other ports should not be shown in the input panel
        }

        return models;
    }

    private static List<InputOutputModelSubItem> createDBInputSubItems(final DBDataPortObjectSpec dbSpec) {
        // Prepare a map from name to the SQL type name so we can show the DB type for the column
        var sqlTypes = StreamSupport.stream(dbSpec.getData().getDBTableSpec().spliterator(), false) //
            .collect(Collectors.toMap( //
                DBColumn::getName, //
                col -> col.getColumnType().getName(), //
                (existing, replacement) -> existing //
            ));

        // Get the dialect for delimiting the column name
        var dialect = dbSpec.isSessionExists() ? dbSpec.getDBSession().getDialect() : null;

        // Construct the sub items
        return StreamSupport.stream(dbSpec.getDataTableSpec().spliterator(), false) //
            .map(col -> {
                var name = col.getName();
                var type = InputOutputModelSubItemType.fromColSpec(col, sqlTypes.getOrDefault(name, ""));
                var insertionText = dialect == null ? name : dialect.delimit(name);
                return new InputOutputModelSubItem(name, type, true, insertionText);
            }) //
            .toList();
    }

    /**
     * Creates an {@link InputOutputModel} for the flow variables available in the given flow object stack.
     *
     * @param flowObjectStack the flow object stack to retrieve the flow variables from or <code>null</code> if none are
     *            available
     * @return The created {@link InputOutputModel} for the flow variables
     */
    public static InputOutputModel createFlowVarInputModel(final FlowObjectStack flowObjectStack) {
        var flowVariables = Optional.ofNullable(flowObjectStack) //
            .map(stack -> stack.getAllAvailableFlowVariables().values()) //
            .orElseGet(List::of);
        return InputOutputModel.flowVariables() //
            .subItemCodeAliasTemplate(FLOWVAR_ALIAS_TEMPLATE) //
            .subItems(flowVariables, SUPPORTED_VARIABLE_TYPES::contains) //
            .build();
    }

    /**
     * Generates completion items for flow variables to be used in SQL script autocompletion.
     *
     * @param workflowControl the workflow control providing access to available flow variables
     * @return array of completion items for supported flow variables
     */
    public static StaticCompletionItem[] getCompletionItems(final WorkflowControl workflowControl) {
        Set<StaticCompletionItem> items = new HashSet<>();

        // Add flow variables
        Optional.ofNullable(workflowControl.getFlowObjectStack()) //
            .map(stack -> stack.getAllAvailableFlowVariables().values()) //
            .orElseGet(List::of) //
            .forEach(fv -> {
                if (SUPPORTED_VARIABLE_TYPES.contains(fv.getVariableType())) {
                    items.add(new StaticCompletionItem(//
                        "$${" + getFlowVariableTypePrefix(fv) + fv.getName() + "}$$", //
                        null, //
                        "Input flow variable '" + fv.getName() + "'", //
                        fv.getVariableType().getSimpleType().getSimpleName()));
                }
            });

        // Add columns
        var inputSpecs = Optional.ofNullable(workflowControl.getInputSpec()) //
            .orElse(new PortObjectSpec[0]);

        if (inputSpecs.length > 0 && inputSpecs[0] instanceof DataTableSpec tableSpec) {
            tableSpec.forEach(dcs -> items.add( //
                new StaticCompletionItem( //
                    "$" + dcs.getName() + "$", //
                    null, //
                    "Input column '" + dcs.getName() + "'", //
                    dcs.getType().getName())));
        }

        return items.toArray(StaticCompletionItem[]::new);
    }

    /**
     * Helper to find the first DBPortObject in the given array of PortObjects.
     *
     * @param portObjects the array of PortObjects or <code>null</code>
     * @return an Optional containing the first DBPortObject if found, otherwise an empty Optional
     */
    public static Optional<DBPortObject> findDBPortObject(final PortObject[] portObjects) {
        if (portObjects == null) {
            return Optional.empty();
        }

        return Stream.of(portObjects) //
            .filter(DBPortObject.class::isInstance) // false for null
            .map(DBPortObject.class::cast) //
            .findFirst();
    }

    /**
     * Checks if there is an active DB session in the given port object specifications.
     *
     * @param portObjectSpecs the array of port object specifications or <code>null</code>
     * @return <code>true</code> if a DB session exists and is active, <code>false</code> otherwise
     */
    public static boolean isSessionActive(final PortObjectSpec[] portObjectSpecs) {
        if (portObjectSpecs == null) {
            return false;
        }

        return Stream.of(portObjectSpecs) //
            .filter(DBPortObject.class::isInstance) // false if null
            .map(DBPortObject.class::cast) //
            .findFirst() //
            .filter(DBPortObject::isSessionExists) //
            .isPresent();
    }

    /**
     * Get the external to KNIME type mapping configuration.
     *
     * @param dbPort the connected input DBPortObject
     * @return the external to KNIME type mapping configuration
     * @throws IllegalStateException if the type mapping configuration is invalid (this should be prevented by disabling
     *             the preview evaluation in this case)
     */
    public static DataTypeMappingConfiguration<SQLType> getExternalToKnimeMapping(final DBPortObject dbPort) {
        try {
            return dbPort.getExternalToKnimeTypeMapping().resolve(
                DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbPort.getDBSession().getDBType()),
                DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        } catch (InvalidSettingsException e) {
            throw new IllegalStateException("The type mapping configuration is invalid.", e);
        }
    }
}
