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
 *   Feb 25, 2026 (benjaminwilhelm): created
 */
package org.knime.database.node.webui.sql;

import static org.knime.database.node.webui.sql.SQLEditorAutoCompletion.DBMetadataSuggestion.DBObjectType.CATALOG;
import static org.knime.database.node.webui.sql.SQLEditorAutoCompletion.DBMetadataSuggestion.DBObjectType.COLUMN;
import static org.knime.database.node.webui.sql.SQLEditorAutoCompletion.DBMetadataSuggestion.DBObjectType.SCHEMA;
import static org.knime.database.node.webui.sql.SQLEditorAutoCompletion.DBMetadataSuggestion.DBObjectType.TABLE;
import static org.knime.database.node.webui.sql.SQLEditorAutoCompletion.DBMetadataSuggestion.DBObjectType.VIEW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.stream.StreamSupport;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.webui.node.dialog.scripting.AbstractDefaultScriptingNodeDialog.StaticCompletionItem;
import org.knime.core.webui.node.dialog.scripting.WorkflowControl;
import org.knime.database.agent.metadata.impl.SQLKeywords;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.DBCatalog;
import org.knime.database.model.DBColumn;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBMetadata;
import org.knime.database.model.DBSchema;
import org.knime.database.node.webui.sql.SQLEditorAutoCompletion.DBMetadataSuggestion.DBObjectType;
import org.knime.database.port.DBPortObject;

/**
 * Utilities for resolving auto-completion items for the SQL nodes.
 *
 * @author Benjamin Wilhelm, KNIME GmbH, Berlin, Germany
 */
final class SQLEditorAutoCompletion {

    private SQLEditorAutoCompletion() {
    }

    // ======================================  STATIC SUGGESTIONS (inputs, keywords, functions)========================

    /**
     * A record to hold the static completion items for the SQL editor. Must match the structure expected by the
     * frontend type {@code CompletionItem}.
     *
     * @param inputs the input completion items (flow variables and columns)
     * @param keywords the SQL keywords
     * @param functions the SQL functions
     */
    record CompletionItems(List<StaticCompletionItem> inputs, List<String> keywords, List<String> functions) {
    }

    /**
     * Generates completion items to be used in SQL script autocompletion. The completion items include
     * <ul>
     * <li>supported flow variables available in the workflow (with type prefixes for supported types)</li>
     * <li>columns from the data input table at port 0</li>
     * <li>SQL keywords from the connected DB session metadata (if available) or standard SQL keywords otherwise</li>
     * <li>SQL functions from the connected DB session metadata (if available) or standard SQL functions otherwise</li>
     * </ul>
     *
     * @param workflowControl the workflow control providing access to available flow variables and input specifications
     * @return object containing the generated completion items for inputs, keywords, and functions
     */
    public static CompletionItems getCompletionItems(final WorkflowControl workflowControl) {
        var inputs = new ArrayList<StaticCompletionItem>();

        // Add flow variables to `inputs`
        Optional.ofNullable(workflowControl.getFlowObjectStack()) //
            .map(stack -> stack.getAllAvailableFlowVariables().values()) //
            .orElseGet(List::of) //
            .stream() //
            .filter(fv -> SQLEditorDialogUtils.SUPPORTED_VARIABLE_TYPES.contains(fv.getVariableType())) //
            .map(SQLEditorAutoCompletion::flowVariableCompletionItem) //
            .forEach(inputs::add);

        // Add columns to `inputs`
        Optional.ofNullable(workflowControl.getInputSpec()) //
            .filter(specs -> specs.length > 0) //
            .map(specs -> specs[0]) //
            .filter(DataTableSpec.class::isInstance) //
            .map(DataTableSpec.class::cast) //
            .stream() //
            .flatMap(tableSpec -> StreamSupport.stream(tableSpec.spliterator(), false)) //
            .map(SQLEditorAutoCompletion::tableColumnCompletionItem) //
            .forEach(inputs::add);

        // Get the session for keywords and functions, if available
        var session = SQLEditorDialogUtils.findDBPortObject(workflowControl.getInputSpec()) //
            .filter(DBPortObject::isSessionExists) //
            .map(DBPortObject::getDBSession); //

        // SQL keywords
        var keywords = new HashSet<>(List.of(SQLKeywords.getSQLKeywords("DUMMY"))); // start with standard keywords
        session.map(s -> s.getMetadata().getSQLKeywords()) //
            .stream() //
            .flatMap(Arrays::stream) //
            .forEach(keywords::add); // add keywords from the session metadata, if available

        // SQL functions
        var functions = new HashSet<>(List.of(SQLKeywords.getFunctions("DUMMY"))); // start with standard functions
        session.map(s -> s.getMetadata().getSQLFunctions()) //
            .stream() //
            .flatMap(Arrays::stream) //
            .forEach(functions::add); // add functions from the session metadata, if available

        return new CompletionItems(inputs, List.copyOf(keywords), List.copyOf(functions));
    }

    /** Create a static completion item for the given flow variable. */
    private static StaticCompletionItem flowVariableCompletionItem(final FlowVariable fv) {
        return new StaticCompletionItem(//
            "$${" + getFlowVariableTypePrefix(fv) + fv.getName() + "}$$", //
            null, //
            "Input flow variable '" + fv.getName() + "'", //
            fv.getVariableType().getSimpleType().getSimpleName());
    }

    /** Create a static completion item for the given table column. */
    private static StaticCompletionItem tableColumnCompletionItem(final DataColumnSpec columnSpec) {
        return new StaticCompletionItem(//
            "$" + columnSpec.getName() + "$", //
            null, //
            "Input column '" + columnSpec.getName() + "'", //
            columnSpec.getType().getName());
    }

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

    // ====================================== METADATA SUGGESTIONS ======================================

    /**
     * Get auto-completion suggestions for the database metadata (catalogs, schemas, tables, views, columns) based on
     * the given database metadata and SQL dialect. Only already fetched metadata is considered for the suggestions.
     *
     * @param dialect the SQL dialect to be used for properly delimiting the identifiers in the insert text of the
     *            suggestions
     * @param dbMetadata the database metadata to be used for generating the suggestions
     * @return a list of auto-completion suggestions for the database metadata
     */
    public static List<DBMetadataSuggestion> getMetadataSuggestions(final DBSQLDialect dialect,
            final DBMetadata dbMetadata) {
        var suggestions = new ArrayList<DBMetadataSuggestion>();

        if (dbMetadata.supportsCatalogs()) {
            addCatalogSuggestions(dialect, suggestions, dbMetadata.getCatalogs());
        } else {
            addSchemaSuggestions(dialect, suggestions, dbMetadata.getSchemas(), "");
        }

        return suggestions;
    }

    /** Add suggestions for the given catalogs and their children to the list of suggestions. */
    private static void addCatalogSuggestions(final DBSQLDialect dialect, final List<DBMetadataSuggestion> suggestions,
        final Iterable<DBCatalog> catalogs) {
        for (var catalog : catalogs) {
            var name = catalog.getName();
            suggestions.add(new DBMetadataSuggestion(name, CATALOG, dialect.delimit(name), name, null));

            if (catalog.childrenFetchedAlready()) {
                addSchemaSuggestions(dialect, suggestions, catalog.getSchemas(), name + ".");
            }
        }
    }

    /** Add suggestions for the given schemas and their children to the list of suggestions. */
    private static void addSchemaSuggestions(final DBSQLDialect dialect, final List<DBMetadataSuggestion> suggestions,
        final Iterable<DBSchema> schemas, final String parentFullyQualifiedName) {
        for (var schema : schemas) {
            var name = schema.getName();
            suggestions.add(
                new DBMetadataSuggestion(name, SCHEMA, dialect.delimit(name), parentFullyQualifiedName + name, null));

            if (schema.childrenFetchedAlready()) {
                addColumnContainerSuggestions(dialect, suggestions, schema.getTables(),
                    parentFullyQualifiedName + name + ".", TABLE);
                addColumnContainerSuggestions(dialect, suggestions, schema.getViews(),
                    parentFullyQualifiedName + name + ".", VIEW);
            }
        }
    }

    /**
     * Add suggestions for the given column containers (tables or views) and their columns to the list of suggestions.
     */
    private static void addColumnContainerSuggestions(final DBSQLDialect dialect,
        final List<DBMetadataSuggestion> suggestions, final Iterable<? extends DBColumnContainer> columnContainers,
        final String parentFullyQualifiedName, final DBObjectType objectType) {
        for (var columnContainer : columnContainers) {
            var name = columnContainer.getName();
            suggestions.add(new DBMetadataSuggestion(name, objectType, dialect.createFullName(columnContainer),
                parentFullyQualifiedName + name, null));

            if (columnContainer.childrenFetchedAlready()) {
                addColumnSuggestions(dialect, suggestions, columnContainer.getStoredColumns(),
                    parentFullyQualifiedName + name + ".");
            }
        }
    }

    /** Add suggestions for the given columns to the list of suggestions. */
    private static void addColumnSuggestions(final DBSQLDialect dialect, final List<DBMetadataSuggestion> suggestions,
        final Iterable<DBColumn> columns, final String parentFullyQualifiedName) {
        for (var column : columns) {
            var name = column.getName();
            suggestions.add(new DBMetadataSuggestion(name, COLUMN, dialect.delimit(name),
                parentFullyQualifiedName + name, column.getColumnType().getName()));
        }
    }

    /**
     * A suggestion for auto-completion in the SQL editor, containing all relevant information to be displayed in the UI
     * and to be inserted into the editor when selected.
     * <p>
     * NOTE: This record must be equal to the type {@code DBMetadataSuggestion} defined in the JavaScript code of the
     * SQL editor component, as it is used for JSON serialization/deserialization between Java and JavaScript.
     *
     * @param label the label to be displayed in the auto-completion popup
     * @param objectType the type of the database object for which this suggestion is provided
     * @param insertText the text to be inserted into the editor when this suggestion is selected
     * @param fullyQualifiedName the fully qualified name of the database object
     * @param sqlType the SQL type of the column if the suggestion is for a column, otherwise null
     */
    record DBMetadataSuggestion(String label, DBObjectType objectType, String insertText, String fullyQualifiedName,
        String sqlType) {

        /** Types of database objects for which auto-completion suggestions can be provided. */
        enum DBObjectType {
                CATALOG, SCHEMA, TABLE, VIEW, COLUMN;
        };
    }
}
