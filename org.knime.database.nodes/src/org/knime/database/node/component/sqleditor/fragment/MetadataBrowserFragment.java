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
 */

package org.knime.database.node.component.sqleditor.fragment;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import javax.swing.JLabel;
import javax.swing.JPanel;

import org.fife.ui.autocomplete.Completion;
import org.fife.ui.autocomplete.CompletionProvider;
import org.fife.ui.autocomplete.ShorthandCompletion;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.model.DBCatalog;
import org.knime.database.model.DBColumn;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBMetadata;
import org.knime.database.model.DBObject;
import org.knime.database.model.DBSchema;
import org.knime.database.model.DBSchemaObject;
import org.knime.database.model.DBTable;
import org.knime.database.model.DBView;
import org.knime.database.node.component.dbrowser.DBMetadataBrowser;
import org.knime.database.node.component.dbrowser.DBMetadataTreeBrowserPanel;
import org.knime.database.node.component.dbrowser.DBSearchFilterPanel;
import org.knime.database.node.component.dbrowser.filter.selected.SelectedColumnContainerFilter;
import org.knime.database.node.component.dbrowser.filter.selection.SelectionTableAndColumnFilter;
import org.knime.database.node.component.sqleditor.DBDataTypeMappingConfigurationSupplier;
import org.knime.database.node.component.sqleditor.completion.AutoCompletable;
import org.knime.database.node.component.sqleditor.completion.CompletionType;

/**
 * The fragment of tool-frame window to show a database metadata information like schemas, tables, views, and columns.
 *
 * @author Viktor Buria
 */
public class MetadataBrowserFragment extends AbstractEditorFragment implements AutoCompletable {

    private static final boolean VIEW_ENABLED = true;

    private static final String NO_SEARCH_LABEL = null;

    private final Runnable m_onMetadataRefresh;

    private DBSQLDialect m_dialect;

    private DBMetadataBrowser m_metadataBrowser;

    private DBSearchFilterPanel m_searchFilter;

    /**
     * Constructs the {@link MetadataBrowserFragment}.
     *
     * @param onValueSelection the function to be called on selecting value and triggered by double-click
     * @param onMetadataRefresh the function to be called on the metadata browser's <em>Refresh</em> button click.
     */
    public MetadataBrowserFragment(final Consumer<String> onValueSelection, final Runnable onMetadataRefresh) {
        super(onValueSelection);
        m_onMetadataRefresh = onMetadataRefresh;
    }

    /**
     * Cancels all operations currently being executed in this metadata browser fragment.
     */
    public void cancelExecutingOperations() {
        m_metadataBrowser.cancelExecutingOperations();
    }

    /**
     * Sets the {@code DBSQLDialect} and the {@code DBSQLDialectParameters} objects.
     *
     * @param dialect the {@link DBSQLDialect}
     */
    public void setSQLDialect(final DBSQLDialect dialect) {
        m_dialect = dialect;
    }

    /**
     * Sets the {@code DBMetadataReader} object.
     *
     * @param metadataReader the latest {@link DBMetadataReader}
     */
    public void setMetadataReader(final DBMetadataReader metadataReader) {
        m_metadataBrowser.setMetadataReader(metadataReader);
        m_metadataBrowser.updateFetchTimeInformation();
        m_metadataBrowser.updateTreeFilter(m_searchFilter.getSearchFilter());
    }

    /**
     * Sets the external to KNIME mapping configuration supplier.
     *
     * @param externalToKnimeSupplier the configuration supplier that contains the data type mapping rules
     */
    public void setDataTypeMapping(final DBDataTypeMappingConfigurationSupplier externalToKnimeSupplier) {
        m_metadataBrowser.setDataTypeMapping(externalToKnimeSupplier);
    }

    @Override
    public JPanel createPanel(final Dimension preferredSize) {
        final JPanel metadataBrowserPanel = new JPanel(new BorderLayout());
        metadataBrowserPanel.setPreferredSize(preferredSize);

        final JLabel dbMetadataBrowserLabel = new JLabel("Database Metadata Browser");
        dbMetadataBrowserLabel.setBorder(EMPTY_BORDER);
        metadataBrowserPanel.add(dbMetadataBrowserLabel, BorderLayout.NORTH);

        final DBMetadataTreeBrowserPanel metadataBrowser =
            new DBMetadataTreeBrowserPanel(null, new SelectionTableAndColumnFilter(VIEW_ENABLED),
                new SelectedColumnContainerFilter(), this::onDatabaseObjectSelection);

        m_metadataBrowser = metadataBrowser;
        m_metadataBrowser.registerRefreshListener(m_onMetadataRefresh);

        m_searchFilter = new DBSearchFilterPanel(metadataBrowser, NO_SEARCH_LABEL);
        m_metadataBrowser.registerTreeRefreshListener(m_searchFilter::doSearch);

        final JPanel searchAndBrowserPanel = new JPanel(new BorderLayout());
        searchAndBrowserPanel.add(m_searchFilter, BorderLayout.NORTH);
        searchAndBrowserPanel.add(metadataBrowser, BorderLayout.CENTER);
        metadataBrowserPanel.add(searchAndBrowserPanel, BorderLayout.CENTER);

        return metadataBrowserPanel;
    }

    private void onDatabaseObjectSelection(final DBObject selected) {
        if (selected != null) {
            final String name = getNameToInsert(selected);
            m_metadataBrowser.clearSelection();
            getOnValueSelection().accept(name);
        }
    }

    private String getNameToInsert(final DBObject selected) {
        if (m_dialect == null) {
            return selected.getName();
        }
        if (selected instanceof DBColumn && ((DBColumn)selected).getAlias().isPresent()) {
            return m_dialect.asColumn(m_dialect.delimit(selected.getName()), ((DBColumn)selected).getAlias().get());
        }
        if (selected instanceof DBSchemaObject) {
            return m_dialect.createFullName((DBSchemaObject)selected);
        }
        return m_dialect.delimit(selected.getName());

    }

    @Override
    public Map<CompletionType, Set<Completion>> createAutoCompletions(final CompletionProvider completionProvider) {
        final Map<CompletionType, Set<Completion>> completionsMap = new EnumMap<>(CompletionType.class);

        final Set<Completion> completions = completionsMap.computeIfAbsent(CompletionType.SCHEMA, k -> new HashSet<>());

        final DBMetadataReader metadataReader = m_metadataBrowser.getMetadataReader();

        final Optional<DBMetadata> metadataOptional = metadataReader.getMetadata();
        if (metadataOptional.isPresent()) {
            final DBMetadata metadata = metadataOptional.get();
            if (metadata.supportsCatalogs()) {
                for (DBCatalog catalog :  metadata.getCatalogs()) {
                    final String catalogName = catalog.getName();

                    final String replacement = m_dialect.delimit(catalogName);
                    final ShorthandCompletion completion =
                        new ShorthandCompletion(completionProvider, catalogName, replacement, null);
                    completion.setIcon(CompletionType.CATALOG.getIcon());
                    completions.add(completion);
                    if (catalog.childrenFetchedAlready()) {
                        addSchema(completionProvider, completionsMap, completions, catalog.getSchemas());
                    }
                }
            } else {
                addSchema(completionProvider, completionsMap, completions, metadata.getSchemas());
            }
        }

        return completionsMap;

    }

    private void addSchema(final CompletionProvider completionProvider,
        final Map<CompletionType, Set<Completion>> completionsMap, final Set<Completion> completions,
        final Iterable<DBSchema> schemas) {
        if (schemas == null) {
            return;
        }
        for (DBSchema schema : schemas) {
            final String schemaName = schema.getName();

            final String replacement = m_dialect.delimit(schemaName);
            final ShorthandCompletion completion =
                new ShorthandCompletion(completionProvider, schemaName, replacement, null);
            completion.setIcon(CompletionType.SCHEMA.getIcon());
            completions.add(completion);

            if (schema.childrenFetchedAlready()) {
                addTables(completionsMap, completionProvider, schemaName, schema.getTables());
                addViews(completionsMap, completionProvider, schemaName, schema.getViews());
            }
        }
    }

    private void addTables(final Map<CompletionType, Set<Completion>> completionsMap,
        final CompletionProvider completionProvider, final String schemaName, final Iterable<DBTable> tables) {
        if (tables == null) {
            return;
        }
        addObjects(completionsMap, completionProvider, schemaName, tables, CompletionType.TABLE);
    }

    private void addViews(final Map<CompletionType, Set<Completion>> completionsMap,
        final CompletionProvider completionProvider, final String schemaName, final Iterable<DBView> views) {
        if (views == null) {
            return;
        }
        addObjects(completionsMap, completionProvider, schemaName, views, CompletionType.VIEW);
    }

    private void addObjects(final Map<CompletionType, Set<Completion>> completionsMap,
        final CompletionProvider completionProvider, final String schemaName,
        final Iterable<? extends DBColumnContainer> objects, final CompletionType type) {
        if (objects == null) {
            return;
        }

        final Set<Completion> completions = completionsMap.computeIfAbsent(type, k -> new HashSet<>());
        for (DBColumnContainer object : objects) {
            final String objectName = object.getName();
            final String replacement = m_dialect.createFullName(object);
            final ShorthandCompletion completion =
                new ShorthandCompletion(completionProvider, objectName, replacement, "( " + schemaName + " )");
            completion.setIcon(type.getIcon());
            completions.add(completion);
            if (object.childrenFetchedAlready()) {
                addColumns(completionsMap, completionProvider, object.getStoredColumns(), objectName);
            }
        }
    }

    private void addColumns(final Map<CompletionType, Set<Completion>> completionsMap,
        final CompletionProvider completionProvider, final Iterable<DBColumn> columns, final String parentName) {
        if (columns == null) {
            return;
        }
        final Set<Completion> completions =
            completionsMap.computeIfAbsent(CompletionType.MDB_COLUMN, k -> new HashSet<>());
        for (DBColumn column : columns) {
            final String replacement = m_dialect.delimit(column.getName());
            final ShorthandCompletion completion = new ShorthandCompletion(completionProvider, column.getName(),
                replacement, "( " + parentName + " )");
            completion.setIcon(CompletionType.MDB_COLUMN.getIcon());
            completions.add(completion);
        }
    }

}
