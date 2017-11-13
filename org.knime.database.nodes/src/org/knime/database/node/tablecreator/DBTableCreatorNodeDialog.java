package org.knime.database.node.tablecreator;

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
import org.knime.core.node.defaultnodesettings.DefaultNodeSettingsPane;
import org.knime.core.node.defaultnodesettings.DialogComponentBoolean;
import org.knime.core.node.defaultnodesettings.DialogComponentString;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.api.DBSession;
import org.knime.database.node.tablecreator.util.AdditionalSQLStatementPanel;
import org.knime.database.node.tablecreator.util.ColumnsPanel;
import org.knime.database.node.tablecreator.util.DBTableCreatorConfiguration;
import org.knime.database.node.tablecreator.util.KNIMEBasedMappingPanel;
import org.knime.database.node.tablecreator.util.KeysPanel;
import org.knime.database.node.tablecreator.util.NameBasedKeysPanel;
import org.knime.database.node.tablecreator.util.NameBasedMappingPanel;
import org.knime.database.node.tablecreator.util.SQLTypeEditorContainer;
import org.knime.database.node.tablecreator.util.TypeConverterUtil;
import org.knime.database.port.DBSessionPortObjectSpec;

/**
 * <code>NodeDialog</code> for the "DBTableCreator" Node.
 *
 *
 * This node dialog derives from {@link DefaultNodeSettingsPane} which allows creation of a simple dialog with standard
 * components. If you need a more complex dialog please derive directly from {@link org.knime.core.node.NodeDialogPane}.
 *
 * @author Budi Yanto, KNIME.com
 */
public class DBTableCreatorNodeDialog extends NodeDialogPane {

    private static final int PANEL_DEFAULT_WIDTH = 720;

    private static final int PANEL_DEFAULT_HEIGHT = 380;

    private final DBTableCreatorConfiguration m_config = new DBTableCreatorConfiguration();

    private ColumnsPanel m_columnsPanel;

    private KeysPanel m_keysPanel;

    private AdditionalSQLStatementPanel m_additionalSQLStatementPanel;

    private NameBasedMappingPanel m_nameBasedMappingPanel;

    private KNIMEBasedMappingPanel m_knimeTypeBasedMappingPanel;

    private NameBasedKeysPanel m_nameBasedKeysPanel;

    private JPanel m_dynamicTypePanel;

    private DBSession m_dbSession;

    private JPanel m_panel;


    /**
     *
     */
    public DBTableCreatorNodeDialog() {
        System.out.println("const");
    }

    /**
     * {@inheritDoc}
     */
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

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {

        throwExceptionIfTehereIsNoDatabaseConnectionSpecification(specs[0]);

        final DBSessionPortObjectSpec dbSpec = (DBSessionPortObjectSpec)specs[0];
        m_dbSession = dbSpec.getDBSession();

        TypeConverterUtil typeConverterUtil =
                new TypeConverterUtil(m_dbSession.getTypeConverterRegistry(), m_dbSession.getKNIMEDBProperties());

        SQLTypeEditorContainer sqlTypeEditorContainer = new SQLTypeEditorContainer();
        m_config.updateTypeConverter(typeConverterUtil);
        m_config.updateSQLTypeEditorContainer(sqlTypeEditorContainer);

        createLayoutIfNotExists(typeConverterUtil);

        m_config.loadSettingsForDialog(settings, specs);
        m_additionalSQLStatementPanel.onLoad();
        m_columnsPanel.onLoad();
        m_keysPanel.onLoad();
        m_nameBasedMappingPanel.onLoad();
        m_knimeTypeBasedMappingPanel.onLoad();
        m_nameBasedKeysPanel.onLoad();
    }

    private void createLayoutIfNotExists(final TypeConverterUtil typeConverterUtil) {
        if (m_panel == null) {
            m_panel = new JPanel();
            m_panel.setLayout(new BorderLayout());
            m_panel.setPreferredSize(new Dimension(PANEL_DEFAULT_WIDTH, PANEL_DEFAULT_HEIGHT));
            instantiatePanels(typeConverterUtil);
            JTabbedPane tabs = createTabbedPane(m_panel);
            m_panel.add(tabs);
            super.addTab("Table Creator Settings", m_panel);
            super.setSelected("Table Creator Settings");
        } else {
            updateTypeConverterInPanels(typeConverterUtil);
        }
    }

    private void instantiatePanels(final TypeConverterUtil typeConverterUtil) {
        m_columnsPanel =
            new ColumnsPanel(DBTableCreatorConfiguration.CFG_COLUMNS_SETTINGS, m_config, typeConverterUtil);
        m_keysPanel = new KeysPanel(DBTableCreatorConfiguration.CFG_KEYS_SETTINGS, m_config);
        m_additionalSQLStatementPanel = new AdditionalSQLStatementPanel(m_config);
        m_nameBasedMappingPanel = new NameBasedMappingPanel(DBTableCreatorConfiguration.CFG_NAME_BASED_TYPE_MAPPING,
            m_config, typeConverterUtil);
        m_knimeTypeBasedMappingPanel = new KNIMEBasedMappingPanel(
            DBTableCreatorConfiguration.CFG_KNIME_BASED_TYPE_MAPPING, m_config, typeConverterUtil);
        m_dynamicTypePanel = createDynamicPanel();
        m_nameBasedKeysPanel = new NameBasedKeysPanel(DBTableCreatorConfiguration.CFG_NAME_BASED_KEYS, m_config);
    }

    private JTabbedPane createTabbedPane(final JPanel panel) {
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
        dynamicSettingsModel.addChangeListener(new ChangeListener() {

            @Override
            public void stateChanged(final ChangeEvent e) {
                if (dynamicSettingsModel.getBooleanValue()) {
                    addDynamicTabs(tabs);
                    activateStaticPanel(false);
                } else {
                    removeDynamicTabs(tabs);
                    activateStaticPanel(true);
                }
            }
        });

        return tabs;
    }

    /**
     * Activates or deactivates the static panel
     *
     * @param activate <code>true</code> if the static panel should be activated, otherwise <code>false</code>
     */
    private void activateStaticPanel(final boolean activate) {
        m_columnsPanel.setEnabledAddButton(activate);
        m_columnsPanel.setEnabledRemoveButton(activate);
        m_keysPanel.setEnabledAddButton(activate);
        m_keysPanel.setEnabledRemoveButton(activate);

    }

    /**
     * @return a newly created dynamic panel
     */
    private JPanel createDynamicPanel() {
        final JPanel panel = new JPanel(new BorderLayout());
        final JTabbedPane tabs = new JTabbedPane();
        tabs.add(m_nameBasedMappingPanel.getTitle(), m_nameBasedMappingPanel);
        tabs.add(m_knimeTypeBasedMappingPanel.getTitle(), m_knimeTypeBasedMappingPanel);
        panel.add(tabs, BorderLayout.CENTER);
        return panel;
    }

    /**
     * @return a newly created table settings panel
     */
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

        final DialogComponentBoolean ifNotExistsComp =
            new DialogComponentBoolean(m_config.getIfNotExistsSettingsModel(), "Create table if it does not exist");
        box.add(ifNotExistsComp.getComponentPanel());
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

    /**
     * Adds the dynamic tab to the tabbedPane
     *
     * @param tabbedPane the tabbedPane where the dynamic tab should be added
     */
    private void addDynamicTabs(final JTabbedPane tabbedPane) {
        addTabIfNotExists(tabbedPane, m_dynamicTypePanel, "Dynamic Type Settings");
        addTabIfNotExists(tabbedPane, m_nameBasedKeysPanel, m_nameBasedKeysPanel.getTitle());
    }

    private void addTabIfNotExists(final JTabbedPane tabbedPane, final JPanel panel, final String tabTitle) {
        int idx = tabbedPane.indexOfComponent(panel);
        if (idx < 0) {
            tabbedPane.add(tabTitle, panel);
        }
    }

    /**
     * Removes the dynamic tab from the tabbedPane
     *
     * @param tabbedPane the tabbedPane from where the dynamic tabs should be removed
     */
    private void removeDynamicTabs(final JTabbedPane tabbedPane) {
        removeTabIfExists(tabbedPane, m_dynamicTypePanel);
        removeTabIfExists(tabbedPane, m_nameBasedKeysPanel);
    }

    private void removeTabIfExists(final JTabbedPane tabbedPane, final JPanel panel) {
        int idx;
        idx = tabbedPane.indexOfComponent(panel);
        if (idx > -1) {
            tabbedPane.remove(panel);
        }
    }

    private void updateTypeConverterInPanels(final TypeConverterUtil typeConverterUtil) {
        m_columnsPanel.updateTypeConverterUtil(typeConverterUtil);
        m_nameBasedMappingPanel.updateTypeConverterUtil(typeConverterUtil);
        m_knimeTypeBasedMappingPanel.updateTypeConverterUtil(typeConverterUtil);
    }

    private void throwExceptionIfTehereIsNoDatabaseConnectionSpecification(final PortObjectSpec specs)
        throws NotConfigurableException {
        if (specs == null) {
            throw new NotConfigurableException(
                "Cannot open database table creator without a valid database connection");
        }
    }

}
