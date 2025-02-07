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

package org.knime.database.node.component.dbrowser;

import java.awt.Container;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLType;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.AncestorEvent;
import javax.swing.event.AncestorListener;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import org.apache.commons.lang3.tuple.ImmutableTriple;
import org.apache.commons.lang3.tuple.Triple;
import org.knime.core.node.FlowVariableModel;
import org.knime.core.node.FlowVariableModelButton;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.util.ViewUtils;
import org.knime.core.node.workflow.NodeContext;
import org.knime.core.util.Pair;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.DBAgentRegistry;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.metadata.impl.DefaultDBMetadataReader;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.DBObject;
import org.knime.database.model.DBSchemaObject;
import org.knime.database.model.impl.DefaultDBColumnContainer;
import org.knime.database.node.component.dbrowser.filter.selected.SelectedColumnContainerFilter;
import org.knime.database.node.component.dbrowser.filter.selection.SelectionFilter;
import org.knime.database.node.component.sqleditor.DBDataTypeMappingConfigurationSupplier;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.port.DBPortObject;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionSummary;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Panel for the DB table selector.
 *
 * @author Andisa Dewi, KNIME.com, Berlin, Germany
 */
public class DBTableSelectorPanel extends JPanel {

    private static final long serialVersionUID = 1;

    private final JLabel m_databaseLabel = new JLabel("Database:");

    //user facing it is database internal it is called catalog
    private final JTextField m_databaseField;
    private final FlowVariableModelButton m_databaseButton;

    private final JTextField m_schemaField;

    private final JTextField m_tableField;

    private final JButton m_showButton;

    private DBMetadataReader m_dbMetadataReader;

    private DBMetadataTreeBrowserDialog m_dialog = null;

    private boolean m_metadataProviderUpdated = false;

    private DBDataTypeMappingConfigurationSupplier m_externalToKnimeSupplier;

    private final CopyOnWriteArrayList<ChangeListener> m_listeners = new CopyOnWriteArrayList<>();

    private DBSessionSummary m_sessionSummary;

    /**
     * Constructor for the table selector panel
     *
     * @param metadataReader the metadata reader
     * @param borderLabel the label for this panel
     * @param buttonText text for dialog opening button
     * @param dialogTitle the title for dialog window
     * @param selectionFilter the selection filter
     * @param selectedElementFilter the selected element filter
     * @param fvms {@link Pair} with the schema {@link FlowVariableModel} as first element and the
     * table {@link FlowVariableModel} as second element
     */
    @Deprecated
    public DBTableSelectorPanel(final DBMetadataReader metadataReader, final String borderLabel,
        final String buttonText, final String dialogTitle, final SelectionFilter selectionFilter,
        final SelectedColumnContainerFilter selectedElementFilter,
        final Pair<FlowVariableModel, FlowVariableModel> fvms) {
        this(metadataReader, borderLabel, buttonText, dialogTitle, selectionFilter, selectedElementFilter, false,
            fvms);
    }

    /**
     * Constructor for the table selector panel
     *
     * @param metadataReader the metadata reader
     * @param borderLabel the label for this panel
     * @param buttonText text for dialog opening button
     * @param dialogTitle the title for dialog window
     * @param selectionFilter the selection filter
     * @param selectedElementFilter the selected element filter
     * @param vertical <code>true</code> if input boxes should be vertically arranged
     * @param fvms {@link Pair} with the schema {@link FlowVariableModel} as first element and the
     * table {@link FlowVariableModel} as second element
     */
    @Deprecated
    public DBTableSelectorPanel(final DBMetadataReader metadataReader, final String borderLabel,
        final String buttonText, final String dialogTitle, final SelectionFilter selectionFilter,
        final SelectedColumnContainerFilter selectedElementFilter, final boolean vertical,
        final Pair<FlowVariableModel, FlowVariableModel> fvms) {
        this(metadataReader, borderLabel, buttonText, dialogTitle, selectionFilter, selectedElementFilter, vertical,
            new ImmutableTriple<>(null, fvms.getFirst(), fvms.getSecond()));
    }

    /**
     * Constructor for the table selector panel
     *
     * @param metadataReader the metadata reader
     * @param borderLabel the label for this panel
     * @param buttonText text for dialog opening button
     * @param dialogTitle the title for dialog window
     * @param selectionFilter the selection filter
     * @param selectedElementFilter the selected element filter
     * @param fvms {@link Triple} with the catalog {@link FlowVariableModel} as left, the schema
     * {@link FlowVariableModel} as middle and the table {@link FlowVariableModel} as right element
     * @since 4.4
     */
    public DBTableSelectorPanel(final DBMetadataReader metadataReader, final String borderLabel,
        final String buttonText, final String dialogTitle, final SelectionFilter selectionFilter,
        final SelectedColumnContainerFilter selectedElementFilter,
        final Triple<FlowVariableModel, FlowVariableModel, FlowVariableModel> fvms) {
        this(metadataReader, borderLabel, buttonText, dialogTitle, selectionFilter, selectedElementFilter, false,
            fvms);
    }

    /**
     * Constructor for the table selector panel
     *
     * @param metadataReader the metadata reader
     * @param borderLabel the label for this panel
     * @param buttonText text for dialog opening button
     * @param dialogTitle the title for dialog window
     * @param selectionFilter the selection filter
     * @param selectedElementFilter the selected element filter
     * @param vertical <code>true</code> if input boxes should be vertically arranged
     * @param fvms {@link Triple} with the catalog {@link FlowVariableModel} as left, the schema
     * {@link FlowVariableModel} as middle and the table {@link FlowVariableModel} as right element
     * @since 4.4
     */
    public DBTableSelectorPanel(final DBMetadataReader metadataReader, final String borderLabel,
        final String buttonText, final String dialogTitle, final SelectionFilter selectionFilter,
        final SelectedColumnContainerFilter selectedElementFilter, final boolean vertical,
        final Triple<FlowVariableModel, FlowVariableModel, FlowVariableModel> fvms) {

        if (borderLabel != null && !borderLabel.isEmpty()) {
            setBorder(BorderFactory.createTitledBorder(borderLabel));
        }

        m_dbMetadataReader = metadataReader;
        final boolean showCatalog = m_dbMetadataReader == null || m_dbMetadataReader.supportsCatalogs();
        m_databaseField = new JTextField(25);
        m_databaseField.setToolTipText("Optional. Leave empty to use default database.");
        m_databaseLabel.setVisible(showCatalog);
        m_databaseField.setVisible(showCatalog);
        m_schemaField = new JTextField(25);
        m_schemaField.setToolTipText("Optional. Leave empty to use default schema.");
        m_tableField = new JTextField(25);
        m_showButton = new JButton(buttonText);
        m_showButton.addActionListener(e -> showButtonAction(dialogTitle, selectionFilter, selectedElementFilter));

        setLayout(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        add(m_databaseLabel, gbc);
        gbc.gridx++;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        add(m_databaseField, gbc);
        if (fvms != null && fvms.getLeft() != null) {
            gbc.gridx++;
            gbc.fill = GridBagConstraints.NONE;
            gbc.weightx = 0;
            m_databaseButton = new FlowVariableModelButton(fvms.getLeft());
            m_databaseButton.setVisible(showCatalog);
            add(m_databaseButton, gbc);
        } else {
            m_databaseButton = null;
        }
        if (vertical) {
            gbc.gridx = 0;
            gbc.gridy++;
        } else {
            gbc.gridx++;
        }
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        add(new JLabel("Schema:"), gbc);
        gbc.gridx++;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        add(m_schemaField, gbc);
        if (fvms != null) {
            gbc.gridx++;
            gbc.fill = GridBagConstraints.NONE;
            gbc.weightx = 0;
            add(new FlowVariableModelButton(fvms.getMiddle()), gbc);
        }
        if (vertical) {
            gbc.gridx = 0;
            gbc.gridy++;
        } else {
            gbc.gridx++;
        }
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        add(new JLabel("Table:"), gbc);
        gbc.gridx++;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        add(m_tableField, gbc);
        if (fvms != null) {
            gbc.gridx++;
            gbc.fill = GridBagConstraints.NONE;
            gbc.weightx = 0;
            add(new FlowVariableModelButton(fvms.getRight()), gbc);
        }
        gbc.gridx++;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        add(m_showButton, gbc);

        //add the flow variable listener that shows the variable value if it is selected
        if (fvms != null) {
            if (fvms.getLeft() != null) {
                addFlowVariableModelListener(fvms.getLeft(), m_databaseField);
            }
            addFlowVariableModelListener(fvms.getMiddle(), m_schemaField);
            addFlowVariableModelListener(fvms.getRight(), m_tableField);
        }
    }

    /**
     * Add listener that listen for changes in the given {@link FlowVariableModel} and adapt the value of the
     * given {@link JTextField} accordingly and also take care of en/disabling the input field.
     * @param fvm {@link FlowVariableModel} to listen to
     * @param valueField {@link JTextField} to change
     */
    private void addFlowVariableModelListener(final FlowVariableModel fvm, final JTextField valueField) {
        //store node context for use when updating the button state
        final NodeContext nodeContext = NodeContext.getContext();
        fvm.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(final ChangeEvent evt) {
                final FlowVariableModel wvm = (FlowVariableModel)(evt.getSource());
                final boolean variableReplacementEnabled = wvm.isVariableReplacementEnabled();
                valueField.setEnabled(!variableReplacementEnabled);
                if (variableReplacementEnabled) {
                    // if the value is overwritten by a variable show its value
                    wvm.getVariableValue().ifPresent(fv -> {
                        final String newVal = fv.getStringValue();
                        if (!valueField.getText().equals(newVal)) {
                            valueField.setText(newVal);
                            notifyChangeListeners();
                        }
                    });
                }
                //NodeContext required to know if the dialog is opened in RemoteJob view or not
                NodeContext.pushContext(nodeContext);
                try {
                    updateShowButtonState();
                } finally {
                    //remove the previously set NodeContext
                    NodeContext.removeLastContext();
                }
            }
        });
        this.addAncestorListener(new AncestorListener() {

            @Override
            public void ancestorRemoved(final AncestorEvent event) {
                //nothing to do
            }

            @Override
            public void ancestorMoved(final AncestorEvent event) {
                //nothing to do
            }

            @Override
            public void ancestorAdded(final AncestorEvent event) {
                if (fvm.isVariableReplacementEnabled() && fvm.getVariableValue().isPresent()) {
                    final String newVal = fvm.getVariableValue().get().getStringValue();
                    if (!valueField.getText().equals(newVal)) {
                        ViewUtils.invokeLaterInEDT(() -> {
                            valueField.setText(newVal);
                            notifyChangeListeners();
                        });
                    }
                }
            }
        });
    }

    private void showButtonAction(final String dialogTitle, final SelectionFilter selectionFilter,
        final SelectedColumnContainerFilter selectedElementFilter) {
        final Container container = getParentFrame();

        selectedElementFilter.setCatalog(m_databaseField.getText());
        selectedElementFilter.setSchema(m_schemaField.getText());
        selectedElementFilter.setTable(m_tableField.getText());

        if (m_dialog == null || m_metadataProviderUpdated || !m_dbMetadataReader.getMetadata().isPresent()) {
            m_dialog = new DBMetadataTreeBrowserDialog((Frame)container, m_dbMetadataReader, dialogTitle,
                selectionFilter, selectedElementFilter);
            m_dialog.setDataTypeMapping(m_externalToKnimeSupplier);
            m_metadataProviderUpdated = false;
        } else {
            m_dialog.reinitDialog();
            m_dialog.switchToTreeUI();
        }

        m_dialog.open(selectedElementFilter);

        final DBObject selectedObject = m_dialog.getSelectedObject();
        if (selectedObject != null && selectionFilter.filter(selectedObject)) {
            final DBSchemaObject selObject = (DBSchemaObject)selectedObject;
            setValues(selObject.getCatalogName(), selObject.getSchemaName(), selObject.getName());
        }
    }

    private Container getParentFrame() {
        Container container = getParent();
        while (container != null) {
            if (container instanceof Frame) {
                break;
            }
            container = container.getParent();
        }
        return container;
    }

    private void updateShowButtonState() {
        final boolean enable = m_dbMetadataReader != null && m_databaseField.isEnabled()
                && m_schemaField.isEnabled() && m_tableField.isEnabled();
        if (enable) {
            m_showButton.setEnabled(true);
            m_showButton.setToolTipText("Open database metadata browser");
        } else {
            m_showButton.setEnabled(false);
            final String toolTip;
            if (m_dbMetadataReader == null) {
                toolTip = DBNodeDialogHelper.getNoSessionMsg();
            } else {
                toolTip = "Not available when using flow variables";
            }
            m_showButton.setToolTipText(toolTip);
        }
    }

    private void updateDatabaseState() {
        final boolean showDatabase;
        if (m_sessionSummary != null) {
            showDatabase = getSupportMultiDBsAttribute(m_sessionSummary);
        } else {
            //since only few databases support this feature we disable the field by default
            showDatabase = false;
        }
        m_databaseLabel.setVisible(showDatabase);
        m_databaseField.setVisible(showDatabase);
        m_databaseButton.setVisible(showDatabase);
    }

    private static boolean getSupportMultiDBsAttribute(final DBSessionSummary sessionSummary) {
        final boolean showDatabase;
        final AttributeValueRepository.Builder attributeValueRepositoryBuilder =
                AttributeValueRepository.builder().withAttributeCollection(DefaultDBMetadataReader.ATTRIBUTES)
                .withMappings(sessionSummary.getAttributeValues());
        final DBAgentFactory agentFactory = DBAgentRegistry.getInstance().getFactory(sessionSummary.getDBType(),
            DBMetadataReader.class);
        attributeValueRepositoryBuilder.withAttributeCollection(
            agentFactory.getAttributes(DBMetadataReader.class));
        showDatabase = attributeValueRepositoryBuilder.build().get(
            DefaultDBMetadataReader.ATTRIBUTE_CAPABILITY_MULTI_DBS).booleanValue();
        return showDatabase;
    }

    /**
     * Updates the component state with the information from the provided {@link DBPortObject}.
     * @param po connected {@link DBPortObject}
     * @throws InvalidSettingsException if the resolving of the type mapping fails
     * @since 4.4
     */
    public void update(final DBPortObject po) throws InvalidSettingsException {
        final Optional<DBSessionSummary> sessionSummary = po != null ? po.getSessionSummary() : Optional.empty();
        final DBSession session = DBNodeDialogHelper.getDBSession(po).orElse(null);
        final Optional<DBMetadataReader> dbMetadataReader;
        final Optional<DBDataTypeMappingConfigurationSupplier> externalToKnimeSupplier;
        if (session != null) {
            dbMetadataReader = Optional.of(session.getAgent(DBMetadataReader.class));

            final DBTypeMappingService<?, ?> mappingService =
                DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
            @SuppressWarnings("null") //po cannot be null as long as the session is not null
            final DataTypeMappingConfiguration<SQLType> externalToKnime =
                    po.getExternalToKnimeTypeMapping().resolve(mappingService,
                    DataTypeMappingDirection.EXTERNAL_TO_KNIME);
            externalToKnimeSupplier = Optional.of(() -> externalToKnime);
        } else {
            dbMetadataReader = Optional.empty();
            externalToKnimeSupplier = Optional.empty();
        }
        update(sessionSummary, dbMetadataReader, externalToKnimeSupplier);
    }
    /**
     * Updates the panel with the provided information.
     *
     * @param sessionSummary {@link DBSessionSummary} with information about the connected session which are available
     * even if the session is not valid or available e.g. remote job view
     * @param dbMetadataReader {@link DBMetadataReader} to use from now on
     * @param externalToKnimeSupplier the configuration supplier that contains the data type mapping rules
     * available
     * @since 4.4
     */
    public void update(final Optional<DBSessionSummary> sessionSummary,
        final Optional<DBMetadataReader> dbMetadataReader,
        final Optional<DBDataTypeMappingConfigurationSupplier> externalToKnimeSupplier) {
        m_sessionSummary = sessionSummary.orElse(null);
        dbMetadataReader.ifPresent(this::setMetadataReader);
        externalToKnimeSupplier.ifPresent(this::setTypeMapping);

        updateDatabaseState();
        //call this only once the database field has been updated
        updateShowButtonState();
    }

    /**
     * Sets the external to KNIME mapping configuration supplier.
     *
     * @param externalToKnimeSupplier the configuration supplier that contains the data type mapping rules
     * @deprecated use {@link #update(Optional, Optional, Optional)} or {@link #update(DBPortObject)} instead
     */
    @Deprecated
    public void setDataTypeMapping(final DBDataTypeMappingConfigurationSupplier externalToKnimeSupplier) {
        setTypeMapping(externalToKnimeSupplier);
    }

    private void setTypeMapping(final DBDataTypeMappingConfigurationSupplier externalToKnimeSupplier) {
        m_externalToKnimeSupplier = externalToKnimeSupplier;
        if (m_dialog != null) {
            m_dialog.setDataTypeMapping(externalToKnimeSupplier);
        }
    }

    /**
     * Update the metadata reader
     *
     * @param dbMetadataReader {@link DBMetadataReader} to use from now on
     * @deprecated use {@link #update(Optional, Optional, Optional)} or {@link #update(DBPortObject)} instead
     */
    @Deprecated
    public void updateMetadataReader(final DBMetadataReader dbMetadataReader) {
        setMetadataReader(dbMetadataReader);
        updateDatabaseState();
        //call this only once the database field has been updated
        updateShowButtonState();
    }

    private void setMetadataReader(final DBMetadataReader dbMetadataReader) {
        m_dbMetadataReader = dbMetadataReader;
        if (m_dbMetadataReader != null) {
            m_metadataProviderUpdated = true;
        }
    }

    /**
     * Gets the {@link DBColumnContainer} representation of this metadata.
     *
     * @return a {@link DBColumnContainer} that represents the selected table or view.
     * @since 4.4
     */
    public DBColumnContainer toDBColumnContainer() {
        return new DefaultDBColumnContainer(getTable(), getSchema(), getDatabase());
    }

    /**
     * Get the database (internal catalog) name from the text field.
     *
     * @return the database name
     * @since 4.4
     * @see #toDBColumnContainer()
     */
    public String getDatabase() {
        //return database field only if the field is visible
        return m_databaseField.isVisible() ? m_databaseField.getText() : "";
    }

    /**
     * Get the schema name from the text field.
     *
     * @return the schema name
     * @see #toDBColumnContainer()
     */
    public String getSchema() {
        return m_schemaField.getText();
    }

    /**
     * Get the table name from the text field.
     *
     * @return the table name
     * @see #toDBColumnContainer()
     */
    public String getTable() {
        return m_tableField.getText();
    }

    /**
     * Sets the database, schema and table name.
     * @param container {@link DBColumnContainer} with all information
     * @since 4.4
     */
    public void setValues(final DBColumnContainer container) {
        setValues(container.getCatalogName(), container.getSchemaName(), container.getName());
    }

    /**
     * Sets the schema and table name.
     * @param databaseName the database name
     * @param schemaName the schema name
     * @param tableName the table name
     */
    private void setValues(final String databaseName, final String schemaName, final String tableName) {
        boolean changed = false;
        if (!m_databaseField.getText().equals(databaseName)) {
            changed = true;
            m_databaseField.setText(databaseName);
        }
        if (!m_schemaField.getText().equals(schemaName)) {
            changed = true;
            m_schemaField.setText(schemaName);
        }
        if (!m_tableField.getText().equals(tableName)) {
            changed = true;
            m_tableField.setText(tableName);
        }
        if (changed) {
            notifyChangeListeners();
        }
    }

    /**
     * Sets the schema and table name.
     * @param schemaName the schema name
     * @param tableName the table name
     * @deprecated use {@link #setValues(DBColumnContainer)} instead
     */
    @Deprecated
    public void setSchemaAndTable(final String schemaName, final String tableName) {
        boolean changed = false;
        if (!m_schemaField.getText().equals(schemaName)) {
            changed = true;
            m_schemaField.setText(schemaName);
        }
        if (!m_tableField.getText().equals(tableName)) {
            changed = true;
            m_tableField.setText(tableName);
        }
        if (changed) {
            notifyChangeListeners();
        }
    }

    /**
     * Adds a listener which is notified whenever schema or table name have changed. Does nothing if the listener
     * is already registered.
     *
     * @param l listener to add.
     */
    public void addChangeListener(final ChangeListener l) {
        if (!m_listeners.contains(l)) {
            m_listeners.add(l);
        }
    }

    /**
     * Remove a specific listener.
     *
     * @param l listener to remove.
     */
    public void removeChangeListener(final ChangeListener l) {
        m_listeners.remove(l);
    }

    /**
     * Notifies all registered listeners about the change of the schema and/or table name
     */
    protected void notifyChangeListeners() {
        for (ChangeListener l : m_listeners) {
            l.stateChanged(new ChangeEvent(this));
        }
    }
}
