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

package org.knime.database.node.utility.tablecreator;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLType;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.context.NodeCreationConfiguration;
import org.knime.core.node.defaultnodesettings.DialogComponentBoolean;
import org.knime.core.node.defaultnodesettings.DialogComponentButtonGroup;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.DBType;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.component.dbrowser.DBTableSelectorDialogComponent;
import org.knime.database.node.component.dbrowser.VariableModelCreator;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.node.utility.tablecreator.util.AdditionalSQLStatementPanel2;
import org.knime.database.node.utility.tablecreator.util.ColumnsPanel2;
import org.knime.database.node.utility.tablecreator.util.DBTableCreatorConfiguration2;
import org.knime.database.node.utility.tablecreator.util.DBTableCreatorExistingTableOption;
import org.knime.database.node.utility.tablecreator.util.KNIMEBasedMappingPanel2;
import org.knime.database.node.utility.tablecreator.util.KeysPanel2;
import org.knime.database.node.utility.tablecreator.util.NameBasedKeysPanel2;
import org.knime.database.node.utility.tablecreator.util.NameBasedMappingPanel2;
import org.knime.database.node.utility.tablecreator.util.SQLTypeEditorContainer;
import org.knime.database.port.DBPortObject;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * This is the dialog for the database table creator node.
 *
 * @author Mor Kalla
 */
@Deprecated
class DBTableCreateNodeDialog2 extends NodeDialogPane {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBTableCreateNodeDialog2.class);

    private static final int PANEL_DEFAULT_WIDTH = 500;

    private static final int PANEL_DEFAULT_HEIGHT = 350;

    private final DBTableCreatorConfiguration2 m_config = new DBTableCreatorConfiguration2();

    private final ColumnsPanel2 m_columnsPanel;

    private final KeysPanel2 m_keysPanel;

    private final AdditionalSQLStatementPanel2 m_additionalSQLStatementPanel;

    private final NameBasedMappingPanel2 m_nameBasedMappingPanel;

    private final KNIMEBasedMappingPanel2 m_knimeTypeBasedMappingPanel;

    private final NameBasedKeysPanel2 m_nameBasedKeysPanel;

    private final JPanel m_dynamicTypePanel;

    private final JPanel m_panel;

    private DialogComponentBoolean m_useDynamicSettingsComp;

    private final DBTableSelectorDialogComponent m_tableComp;

    /**
     * Constructor for DBTableCreateNodeDialog.
     * @param creationConfig the {@link NodeCreationConfiguration}
     */
    DBTableCreateNodeDialog2(final NodeCreationConfiguration creationConfig) {
        final PortType[] inputPortTypes =
                creationConfig.getPortConfig().orElseThrow(IllegalStateException::new).getInputPorts();
        final int dbPortIdx = inputPortTypes.length == 2 ? 1 : 0;

        m_tableComp = new DBTableSelectorDialogComponent(
            m_config.getTableSelectorModel(), dbPortIdx, false,
            null, "Select a table", "Database Metadata Browser", true, // Forced line break.
            (VariableModelCreator<String>)(keys, type) -> createFlowVariableModel(keys, type));

        m_panel = new JPanel();
        m_panel.setPreferredSize(new Dimension(PANEL_DEFAULT_WIDTH, PANEL_DEFAULT_HEIGHT));
        m_panel.setLayout(new BorderLayout());

        final SQLTypeEditorContainer sqlTypeEditorContainer = new SQLTypeEditorContainer();
        m_config.updateSQLTypeEditorContainer(sqlTypeEditorContainer);

        m_columnsPanel = new ColumnsPanel2(DBTableCreatorConfiguration2.CFG_COLUMNS_SETTINGS, m_config);
        m_keysPanel = new KeysPanel2(DBTableCreatorConfiguration2.CFG_KEYS_SETTINGS, m_config);
        m_additionalSQLStatementPanel = new AdditionalSQLStatementPanel2(m_config);
        m_nameBasedMappingPanel =
            new NameBasedMappingPanel2(DBTableCreatorConfiguration2.CFG_NAME_BASED_TYPE_MAPPING, m_config);
        m_knimeTypeBasedMappingPanel =
            new KNIMEBasedMappingPanel2(DBTableCreatorConfiguration2.CFG_KNIME_BASED_TYPE_MAPPING, m_config);
        m_dynamicTypePanel = createDynamicPanel();
        m_nameBasedKeysPanel = new NameBasedKeysPanel2(DBTableCreatorConfiguration2.CFG_NAME_BASED_KEYS, m_config);

        final JTabbedPane tabs = createTabbedPane();
        m_panel.add(tabs);
        super.addTab("Table Creator Settings", m_panel);
    }

    private JTabbedPane createTabbedPane() {
        final JTabbedPane tabs = new JTabbedPane();

        tabs.add("Settings", createTableSettingsPanel());
        tabs.add(m_columnsPanel.getTitle(), m_columnsPanel);
        tabs.add(m_keysPanel.getTitle(), m_keysPanel);
        tabs.add("Additional Options", m_additionalSQLStatementPanel);
        if (m_config.useDynamicSettings()) {
            addDynamicTabs(tabs);
        }

        tabs.addChangeListener(new ChangeListener() {

            @Override
            public void stateChanged(final ChangeEvent ev) {
                if (m_config.useDynamicSettings() && isColumnsOrKeysTabFocused()) {

                    m_config.updateKeysWithDynamicSettings();
                    m_keysPanel.revalidateTable();

                    final DataTableSpec spec = m_config.getTableSpec();
                    if (spec != null) {
                        try {
                            m_config.loadColumnSettingsFromTableSpec(spec);
                        } catch (final InvalidSettingsException e) {
                            LOGGER.warn("Type mapping exception while updating column specification for input table.",
                                e);
                        }
                        m_columnsPanel.revalidateTable();
                    }
                }
            }

            private boolean isColumnsOrKeysTabFocused() {
                return isSelectedTabTitleEqualsToGivenValue(m_columnsPanel.getTitle())
                    || isSelectedTabTitleEqualsToGivenValue(m_keysPanel.getTitle());
            }

            private boolean isSelectedTabTitleEqualsToGivenValue(final String title) {
                return tabs.getTitleAt(tabs.getSelectedIndex()).equals(title);
            }
        });

        final SettingsModelBoolean dynamicSettingsModel = m_config.getUseDynamicSettingsModel();
        dynamicSettingsModel.addChangeListener(e -> {
            if (dynamicSettingsModel.getBooleanValue()) {
                addDynamicTabs(tabs);
                activateStaticPanel(false);
            } else {
                removeDynamicTabs(tabs);
                activateStaticPanel(true);
            }
        });

        return tabs;
    }

    private void activateStaticPanel(final boolean activate) {
        m_columnsPanel.setEnabledAddButton(activate);
        m_columnsPanel.setEnabledRemoveButton(activate);
        m_keysPanel.setEnabledAddButton(activate);
        m_keysPanel.setEnabledRemoveButton(activate);

        if (activate) {
            removesTooltipFromButtons();
        } else {
            setTooltipForButtons();
        }

    }

    private void setTooltipForButtons() {
        m_columnsPanel.addTooltipForButtons("Disabled for dynamic settings");
        m_keysPanel.addTooltipForButtons("Disabled for dynamic settings");
    }

    private void removesTooltipFromButtons() {
        m_columnsPanel.removeTooltipFromButtons();
        m_keysPanel.removeTooltipFromButtons();
    }

    private JPanel createDynamicPanel() {
        final JPanel panel = new JPanel(new BorderLayout());
        final JTabbedPane tabs = new JTabbedPane();
        tabs.add(m_nameBasedMappingPanel.getTitle(), m_nameBasedMappingPanel);
        tabs.add(m_knimeTypeBasedMappingPanel.getTitle(), m_knimeTypeBasedMappingPanel);
        panel.add(tabs, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createTableSettingsPanel() {
        final JPanel panel = new JPanel(new GridBagLayout());
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        panel.add(createTableComponent(), gbc);
        gbc.gridy++;

        final JComponent ifExistsComponent = createIfExistsPanel();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        panel.add(ifExistsComponent, gbc);
        gbc.gridy++;

        panel.add(createDynamicSettingsPanel(), gbc);

        gbc.gridy++;
        gbc.fill = GridBagConstraints.VERTICAL;
        gbc.weighty = 1;
        //add empty panel to push the rest to the top of the panel
        panel.add(new JLabel(), gbc);

        return panel;
    }

    private Component createDynamicSettingsPanel() {
        m_useDynamicSettingsComp =
                new DialogComponentBoolean(m_config.getUseDynamicSettingsModel(),
                    "Use dynamic settings to create the database table based on the input table structure");
        final JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(), "Dynamic Settings"));
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.gridy = 0;
        panel.add(m_useDynamicSettingsComp.getComponentPanel(), gbc);

        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.gridx++;
        panel.add(new JLabel(), gbc);

        return panel;
    }

    private JComponent createTableComponent() {
        final JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(), "Table Settings"));
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.gridy = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        panel.add(m_tableComp.getComponentPanel(), gbc);

        gbc.gridy++;
        gbc.fill = GridBagConstraints.NONE;
        gbc.weightx = 0;
        final DialogComponentBoolean tempTableComp =
                new DialogComponentBoolean(m_config.getTempTableSettingsModel(), "Create temporary table");
        panel.add(tempTableComp.getComponentPanel(), gbc);
        return panel;
    }

    private JPanel createIfExistsPanel() {
        final DBTableCreatorExistingTableOption[] optionValues = DBTableCreatorExistingTableOption.values();
        final DialogComponentButtonGroup existsComponent = new DialogComponentButtonGroup(
            m_config.getFailIfTableExistsSettingsModel(), null, false,
            optionValues);
        final JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createEtchedBorder(), "Existing Table Handling"));
        final GridBagConstraints gbc = new GridBagConstraints();
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 5, 0, 0);
        for (DBTableCreatorExistingTableOption optionValue : optionValues) {
            gbc.gridx = 0;
            final AbstractButton button = existsComponent.getButton(optionValue.getActionCommand());
            panel.add(button, gbc);
            gbc.gridx++;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 1;
            panel.add(new JLabel(), gbc);
            gbc.gridy++;
        }
        return panel;
    }

    private void addDynamicTabs(final JTabbedPane tabbedPane) {
        addTabIfNotExists(tabbedPane, m_dynamicTypePanel, "Dynamic Type Settings");
        addTabIfNotExists(tabbedPane, m_nameBasedKeysPanel, m_nameBasedKeysPanel.getTitle());
    }

    private static void addTabIfNotExists(final JTabbedPane tabbedPane, final JPanel panel, final String tabTitle) {
        final int idx = tabbedPane.indexOfComponent(panel);
        if (idx < 0) {
            tabbedPane.add(tabTitle, panel);
        }
    }

    private void removeDynamicTabs(final JTabbedPane tabbedPane) {
        removeTabIfExists(tabbedPane, m_dynamicTypePanel);
        removeTabIfExists(tabbedPane, m_nameBasedKeysPanel);
    }

    private static void removeTabIfExists(final JTabbedPane tabbedPane, final JPanel panel) {
        final int idx;
        idx = tabbedPane.indexOfComponent(panel);
        if (idx > -1) {
            tabbedPane.remove(panel);
        }
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        m_additionalSQLStatementPanel.onSave();
        m_columnsPanel.onSave();
        m_keysPanel.onSave();
        m_nameBasedMappingPanel.onSave();
        m_knimeTypeBasedMappingPanel.onSave();
        m_nameBasedKeysPanel.onSave();
        m_tableComp.saveSettingsTo(settings);
        m_config.saveSettingsForDialog(settings);
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        final boolean hasInputTable = specs.length == 2;
        final int dbPortIdx = hasInputTable ? 1 : 0;
        final DBPortObject sessionSpec = DBNodeDialogHelper.asDBPortObject(specs[dbPortIdx], true, false);
        final DBType dbType = DBNodeDialogHelper.getDBSessionSummary(sessionSpec, true).getDBType();

        final DBTypeMappingService<?, ?> dbTypeMappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType);

        try {
            final DataTypeMappingConfiguration<SQLType> knimeToExternal =
                    sessionSpec.getKnimeToExternalTypeMapping().resolve(dbTypeMappingService,
                DataTypeMappingDirection.KNIME_TO_EXTERNAL);
            m_config.setDBTypeMappingInfo(dbTypeMappingService, knimeToExternal);
            m_useDynamicSettingsComp.loadSettingsFrom(settings, specs);
            m_config.loadSettingsForDialog(settings, specs);
            m_config.updateSQLTypes();
        } catch (final InvalidSettingsException e) {
            throw new NotConfigurableException(
                "Type mapping exception while updating column specification for input table.", e);
        }
        if (!hasInputTable) {
            m_useDynamicSettingsComp.setToolTipText(
                "To use dynamic settings connect an input table via the dynamic port menu.");
        }
        //load the component to also get the session information for the metadata browsing
        m_tableComp.loadSettingsFrom(settings, specs);

        m_additionalSQLStatementPanel.onLoad();
        m_columnsPanel.onLoadAndSetDBTypeMappingService(dbTypeMappingService, dbType.getId());
        m_keysPanel.onLoad();
        m_nameBasedMappingPanel.onLoadAndSetDBTypeMappingService(dbTypeMappingService, dbType.getId());
        m_knimeTypeBasedMappingPanel.onLoadAndSetDBTypeMappingService(dbTypeMappingService, dbType.getId());
        m_nameBasedKeysPanel.onLoad();
    }

}
