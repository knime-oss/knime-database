/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.node.utility.tablecreator;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.sql.SQLType;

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
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponentBoolean;
import org.knime.core.node.defaultnodesettings.DialogComponentString;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.node.utility.tablecreator.util.AdditionalSQLStatementPanel2;
import org.knime.database.node.utility.tablecreator.util.ColumnsPanel2;
import org.knime.database.node.utility.tablecreator.util.DBTableCreatorConfiguration;
import org.knime.database.node.utility.tablecreator.util.KNIMEBasedMappingPanel2;
import org.knime.database.node.utility.tablecreator.util.KeysPanel2;
import org.knime.database.node.utility.tablecreator.util.NameBasedKeysPanel2;
import org.knime.database.node.utility.tablecreator.util.NameBasedMappingPanel2;
import org.knime.database.node.utility.tablecreator.util.SQLTypeEditorContainer;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * This is the dialog for the database table creator node.
 *
 * @author Mor Kalla
 */
@Deprecated
public class DBTableCreateNodeDialog extends NodeDialogPane {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBTableCreateNodeDialog.class);

    private static final int PANEL_DEFAULT_WIDTH = 720;

    private static final int PANEL_DEFAULT_HEIGHT = 380;

    private final DBTableCreatorConfiguration m_config = new DBTableCreatorConfiguration();

    private final ColumnsPanel2 m_columnsPanel;

    private final KeysPanel2 m_keysPanel;

    private final AdditionalSQLStatementPanel2 m_additionalSQLStatementPanel;

    private final NameBasedMappingPanel2 m_nameBasedMappingPanel;

    private final KNIMEBasedMappingPanel2 m_knimeTypeBasedMappingPanel;

    private final NameBasedKeysPanel2 m_nameBasedKeysPanel;

    private final JPanel m_dynamicTypePanel;

    private final JPanel m_panel;

    /**
     * Constructor for DBTableCreateNodeDialog.
     */
    public DBTableCreateNodeDialog() {
        m_panel = new JPanel();
        m_panel.setLayout(new BorderLayout());
        m_panel.setPreferredSize(new Dimension(PANEL_DEFAULT_WIDTH, PANEL_DEFAULT_HEIGHT));

        final SQLTypeEditorContainer sqlTypeEditorContainer = new SQLTypeEditorContainer();
        m_config.updateSQLTypeEditorContainer(sqlTypeEditorContainer);

        m_columnsPanel = new ColumnsPanel2(DBTableCreatorConfiguration.CFG_COLUMNS_SETTINGS, m_config);
        m_keysPanel = new KeysPanel2(DBTableCreatorConfiguration.CFG_KEYS_SETTINGS, m_config);
        m_additionalSQLStatementPanel = new AdditionalSQLStatementPanel2(m_config);
        m_nameBasedMappingPanel =
            new NameBasedMappingPanel2(DBTableCreatorConfiguration.CFG_NAME_BASED_TYPE_MAPPING, m_config);
        m_knimeTypeBasedMappingPanel =
            new KNIMEBasedMappingPanel2(DBTableCreatorConfiguration.CFG_KNIME_BASED_TYPE_MAPPING, m_config);
        m_dynamicTypePanel = createDynamicPanel();
        m_nameBasedKeysPanel = new NameBasedKeysPanel2(DBTableCreatorConfiguration.CFG_NAME_BASED_KEYS, m_config);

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

        final DBSessionPortObjectSpec sessionSpec = DBNodeDialogHelper.asDBSessionPortObjectSpec(specs[0]);

        final DBSession session = DBNodeDialogHelper.getDBSession(sessionSpec, true);
        final String dbType = session.getDBType().getId();

        final DBTypeMappingService<?, ?> dbTypeMappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        try {
            final DataTypeMappingConfiguration<SQLType> knimeToExternal =
                    sessionSpec.getKnimeToExternalTypeMapping().resolve(dbTypeMappingService,
                DataTypeMappingDirection.KNIME_TO_EXTERNAL);
            m_config.setDBTypeMappingInfo(dbTypeMappingService, knimeToExternal);
            m_config.loadSettingsForDialog(settings, specs);
            m_config.updateSQLTypes();
        } catch (final InvalidSettingsException e) {
            throw new NotConfigurableException(
                "Type mapping exception while updating column specification for input table.", e);
        }

        m_additionalSQLStatementPanel.onLoad();
        m_columnsPanel.onLoadAndSetDBTypeMappingService(dbTypeMappingService, dbType);
        m_keysPanel.onLoad();
        m_nameBasedMappingPanel.onLoadAndSetDBTypeMappingService(dbTypeMappingService, dbType);
        m_knimeTypeBasedMappingPanel.onLoadAndSetDBTypeMappingService(dbTypeMappingService, dbType);
        m_nameBasedKeysPanel.onLoad();
    }

}
