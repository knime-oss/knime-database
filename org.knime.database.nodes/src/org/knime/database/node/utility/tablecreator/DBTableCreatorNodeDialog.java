package org.knime.database.node.utility.tablecreator;

import java.awt.BorderLayout;
import java.awt.Dimension;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponentBoolean;
import org.knime.core.node.defaultnodesettings.DialogComponentString;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.agent.ddl.DBCreateTableTypeMapping;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.node.utility.tablecreator.util.AdditionalSQLStatementPanel;
import org.knime.database.node.utility.tablecreator.util.ColumnsPanel;
import org.knime.database.node.utility.tablecreator.util.DBTableCreatorConfiguration;
import org.knime.database.node.utility.tablecreator.util.KNIMEBasedMappingPanel;
import org.knime.database.node.utility.tablecreator.util.KeysPanel;
import org.knime.database.node.utility.tablecreator.util.NameBasedKeysPanel;
import org.knime.database.node.utility.tablecreator.util.NameBasedMappingPanel;
import org.knime.database.node.utility.tablecreator.util.SQLTypeEditorContainer;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;

/**
 * This is the dialog for the database table creator node.
 *
 * @author Mor Kalla
 */
public class DBTableCreatorNodeDialog extends NodeDialogPane {

    private static final int PANEL_DEFAULT_WIDTH = 720;

    private static final int PANEL_DEFAULT_HEIGHT = 380;

    private final DBTableCreatorConfiguration m_config = new DBTableCreatorConfiguration();

    private final ColumnsPanel m_columnsPanel;

    private final KeysPanel m_keysPanel;

    private final AdditionalSQLStatementPanel m_additionalSQLStatementPanel;

    private final NameBasedMappingPanel m_nameBasedMappingPanel;

    private final KNIMEBasedMappingPanel m_knimeTypeBasedMappingPanel;

    private final NameBasedKeysPanel m_nameBasedKeysPanel;

    private final JPanel m_dynamicTypePanel;

    private final JPanel m_panel;

    /**
     * Constructor for DBTableCreatorNodeDialog.
     */
    public DBTableCreatorNodeDialog() {
        m_panel = new JPanel();
        m_panel.setLayout(new BorderLayout());
        m_panel.setPreferredSize(new Dimension(PANEL_DEFAULT_WIDTH, PANEL_DEFAULT_HEIGHT));

        final SQLTypeEditorContainer sqlTypeEditorContainer = new SQLTypeEditorContainer();
        m_config.updateSQLTypeEditorContainer(sqlTypeEditorContainer);

        m_columnsPanel = new ColumnsPanel(DBTableCreatorConfiguration.CFG_COLUMNS_SETTINGS, m_config);
        m_keysPanel = new KeysPanel(DBTableCreatorConfiguration.CFG_KEYS_SETTINGS, m_config);
        m_additionalSQLStatementPanel = new AdditionalSQLStatementPanel(m_config);
        m_nameBasedMappingPanel =
            new NameBasedMappingPanel(DBTableCreatorConfiguration.CFG_NAME_BASED_TYPE_MAPPING, m_config);
        m_knimeTypeBasedMappingPanel =
            new KNIMEBasedMappingPanel(DBTableCreatorConfiguration.CFG_KNIME_BASED_TYPE_MAPPING, m_config);
        m_dynamicTypePanel = createDynamicPanel();
        m_nameBasedKeysPanel = new NameBasedKeysPanel(DBTableCreatorConfiguration.CFG_NAME_BASED_KEYS, m_config);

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
                        m_config.loadColumnSettingsFromTableSpec(spec);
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
        final JPanel panel = new JPanel(new BorderLayout());

        final JPanel tablePanel = new JPanel();
        tablePanel.setLayout(new BoxLayout(tablePanel, BoxLayout.Y_AXIS));
        tablePanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(), "Table Settings"));
        final Box box = new Box(BoxLayout.Y_AXIS);
        final DialogComponentString schemaComp =
            new DialogComponentString(m_config.getSchemaSettingsModel(), "Schema: ");
        box.add(schemaComp.getComponentPanel());
        box.add(Box.createVerticalGlue());

        final DialogComponentString tableNameComp =
            new DialogComponentString(m_config.getTableNameSettingsModel(), "Table name: ");
        box.add(tableNameComp.getComponentPanel());
        box.add(Box.createVerticalGlue());

        final DialogComponentBoolean tempTableComp =
            new DialogComponentBoolean(m_config.getTempTableSettingsModel(), "Create temporary table");
        box.add(tempTableComp.getComponentPanel());
        box.add(Box.createVerticalGlue());

        final DialogComponentBoolean failIfNotExistsComp =
            new DialogComponentBoolean(m_config.getFailIfTableExistsSettingsModel(), "Fail if table exists");
        box.add(failIfNotExistsComp.getComponentPanel());
        box.add(Box.createVerticalGlue());
        tablePanel.add(box);

        final JPanel dynamicPanel = new JPanel(new BorderLayout());
        dynamicPanel
            .setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(), "Dynamic Settings"));
        final DialogComponentBoolean useDynamicSettingsComp =
            new DialogComponentBoolean(m_config.getUseDynamicSettingsModel(), "Use dynamic settings");
        dynamicPanel.add(useDynamicSettingsComp.getComponentPanel());

        panel.add(tablePanel, BorderLayout.CENTER);
        panel.add(dynamicPanel, BorderLayout.SOUTH);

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
        m_config.saveSettingsForDialog(settings);
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {

        validateInputSpec(specs[0]);

        final DBSessionPortObjectSpec spec = (DBSessionPortObjectSpec)specs[0];
        final DBSession session = spec.getDBSession();
        final String dbType = session.getDBType().getId();
        final DBStructureManipulator structureManipulator = session.getAgent(DBStructureManipulator.class);
        final DBCreateTableTypeMapping createTableTypeMapping = structureManipulator.getDBCreateTableTypeMapping();

        m_config.setDBCreateTableTypeMapping(structureManipulator.getDBCreateTableTypeMapping());

        m_config.loadSettingsForDialog(settings, specs);
        m_config.updateSQLTypes();
        m_additionalSQLStatementPanel.onLoad();
        m_columnsPanel.onLoadAndSetDBCreateTableTypeMapping(createTableTypeMapping, dbType);
        m_keysPanel.onLoad();
        m_nameBasedMappingPanel.onLoadAndSetDBCreateTableTypeMapping(createTableTypeMapping, dbType);
        m_knimeTypeBasedMappingPanel.onLoadAndSetDBCreateTableTypeMapping(createTableTypeMapping, dbType);
        m_nameBasedKeysPanel.onLoad();
    }

    private static void validateInputSpec(final PortObjectSpec specs) throws NotConfigurableException {
        if (specs == null) {
            throw new NotConfigurableException(
                "Cannot open database table creator without a valid database connection");
        }
    }

}
