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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 * -------------------------------------------------------------------
 *
 */
package org.knime.database.node.manipulation.groupby;

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.sql.SQLType;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import org.knime.base.data.aggregation.dialogutil.column.AggregationColumnPanel;
import org.knime.base.data.aggregation.dialogutil.pattern.PatternAggregationPanel;
import org.knime.base.data.aggregation.dialogutil.type.DataTypeAggregationPanel;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataValue;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponentBoolean;
import org.knime.core.node.defaultnodesettings.DialogComponentColumnFilter;
import org.knime.core.node.defaultnodesettings.DialogComponentString;
import org.knime.core.node.defaultnodesettings.DialogComponentStringSelection;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.defaultnodesettings.SettingsModelFilterString;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBTableSpec;
import org.knime.database.node.datatype.mapping.SettingsModelDatabaseDataTypeMapping;
import org.knime.database.node.manipulation.ColumnNamePolicy;
import org.knime.database.node.manipulation.groupby.dialog.DBAggregationFunctionProvider;
import org.knime.database.node.manipulation.groupby.dialog.ValueClassFilter;
import org.knime.database.node.manipulation.groupby.dialog.column.DBColumnAggregationFunctionPanel;
import org.knime.database.node.manipulation.groupby.dialog.pattern.DBPatternAggregationFunctionPanel;
import org.knime.database.node.manipulation.groupby.dialog.type.DBDataTypeAggregationFunctionPanel;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DialogComponentDataTypeMapping;

/**
 * Dialog class for database group by node.
 *
 * @author Mor Kalla
 */
final class DBGroupByNodeDialog extends NodeDialogPane {

    private final DBGroupByConfig m_config = new DBGroupByConfig();

    private static final int DEFAULT_WIDTH = 680;

    private static final int DEFAULT_HEIGHT = 350;

    private final JTabbedPane m_tabs;

    private final DialogComponentColumnFilter m_groupCol;

    private final DBColumnAggregationFunctionPanel m_aggregationPanel =
        new DBColumnAggregationFunctionPanel(DBGroupByConfig.CFG_AGGREGATION_FUNCTIONS);

    private final DBPatternAggregationFunctionPanel m_patternPanel =
        new DBPatternAggregationFunctionPanel(DBGroupByConfig.CFG_PATTERN_AGGREGATION_FUNCTIONS);

    private final DBDataTypeAggregationFunctionPanel m_typePanel =
        new DBDataTypeAggregationFunctionPanel(DBGroupByConfig.CFG_TYPE_AGGREGATION_FUNCTIONS);

    private final JPanel m_descriptionTab = new JPanel(new GridBagLayout());

    private final DialogComponentDataTypeMapping<SQLType> m_outputTypeMappingComponent;

    /**
     * Constructor for class DBGroupByNodeDialog.
     */
    DBGroupByNodeDialog() {

        final SettingsModelFilterString groupByCols = m_config.getGroupByCols();
        final SettingsModelBoolean addCountStar = m_config.getAddCountStar();
        final SettingsModelString countStarColName = m_config.getCountStarColName();

        addCountStar.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(final ChangeEvent e) {
                countStarColName.setEnabled(addCountStar.getBooleanValue());
            }
        });
        countStarColName.setEnabled(addCountStar.getBooleanValue());

        //create the root tab
        m_tabs = new JTabbedPane();
        m_tabs.setBorder(BorderFactory.createTitledBorder(""));
        m_tabs.setOpaque(true);

        m_groupCol =
            new DialogComponentColumnFilter(groupByCols, 0, false, new ValueClassFilter(DataValue.class), false);
        final JPanel groupColPanel = createGroupByColumnsPanel(groupByCols);
        m_tabs.addTab("Groups", groupColPanel);

        final JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        //The aggregation column box
        m_tabs.addTab(AggregationColumnPanel.DEFAULT_TITLE, m_aggregationPanel.getComponentPanel());
        m_tabs.addTab(PatternAggregationPanel.DEFAULT_TITLE, m_patternPanel.getComponentPanel());
        m_tabs.addTab(DataTypeAggregationPanel.DEFAULT_TITLE, m_typePanel.getComponentPanel());

        calculateAndSetSizeForTabs();

        final JPanel topBottomPanel = new JPanel(new GridBagLayout());
        final GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.CENTER;
        c.gridx = 0;
        c.gridy = 0;
        c.fill = GridBagConstraints.BOTH;
        c.weightx = 1;
        c.weighty = 1;
        topBottomPanel.add(m_tabs, c);
        c.gridy++;
        c.anchor = GridBagConstraints.FIRST_LINE_START;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 0;
        c.weighty = 0;
        topBottomPanel.add(createAdvancedSettingsPanel(), c);
        super.addTab("Settings", topBottomPanel);

        super.addTab("Description", m_descriptionTab);

        // Output type mapping
        final Box typeMappingBox = new Box(BoxLayout.Y_AXIS);
        typeMappingBox.add(Box.createHorizontalGlue());
        final DialogComponentDataTypeMapping<SQLType> outputTypeMappingComponent =
            new DialogComponentDataTypeMapping<>(new SettingsModelDatabaseDataTypeMapping("output_type_mapping",
                DataTypeMappingDirection.EXTERNAL_TO_KNIME));
        m_outputTypeMappingComponent = outputTypeMappingComponent;
        typeMappingBox.add(outputTypeMappingComponent.getComponentPanel());
        typeMappingBox.add(Box.createHorizontalGlue());
        addTab("Type Mapping", typeMappingBox);
    }

    private void calculateAndSetSizeForTabs() {
        int width = (int)Math.max(m_groupCol.getComponentPanel().getMinimumSize().getWidth(),
            m_aggregationPanel.getComponentPanel().getMinimumSize().getWidth());
        width = (int)Math.max(width, m_patternPanel.getComponentPanel().getMinimumSize().getWidth());
        width = Math.max(width, DEFAULT_WIDTH);
        final Dimension dimension = new Dimension(width, DEFAULT_HEIGHT);
        m_tabs.setMinimumSize(dimension);
        m_tabs.setPreferredSize(dimension);

        m_descriptionTab.setMinimumSize(dimension);
        m_descriptionTab.setMaximumSize(dimension);
        m_descriptionTab.setPreferredSize(dimension);
    }

    private JPanel createGroupByColumnsPanel(final SettingsModelFilterString groupByCols) {
        m_groupCol.setIncludeTitle(" Group column(s) ");
        m_groupCol.setExcludeTitle(" Available column(s) ");
        //we are only interested in showing the invalid include columns
        m_groupCol.setShowInvalidIncludeColumns(true);
        groupByCols.addChangeListener(e -> changeColumnsInAggregation());
        final JPanel groupColPanel = m_groupCol.getComponentPanel();
        groupColPanel.setLayout(new GridLayout(1, 1));
        groupColPanel
            .setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(), " Group settings "));
        return groupColPanel;
    }

    private JComponent createAdvancedSettingsPanel() {
        final JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(), " Advanced settings "));
        final GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.anchor = GridBagConstraints.FIRST_LINE_START;
        c.fill = GridBagConstraints.NONE;
        final DialogComponentStringSelection colNamePolicy = new DialogComponentStringSelection(
            m_config.getColumnNamePolicy(), "Column naming:", ColumnNamePolicy.getPolicyLabels());
        panel.add(colNamePolicy.getComponentPanel(), c);
        addCountStarToPanel(panel, c);
        return panel;
    }

    private void addCountStarToPanel(final JPanel panel, final GridBagConstraints c) {
        c.gridx++;
        panel.add(new DialogComponentBoolean(m_config.getAddCountStar(), "Add COUNT(*)").getComponentPanel(), c);
        c.gridx++;
        panel.add(
            new DialogComponentString(m_config.getCountStarColName(), "column name: ", true, 15).getComponentPanel(),
            c);
    }

    /**
     * Synchronizes the available aggregation column list and the selected group columns.
     */
    private void changeColumnsInAggregation() {
        m_aggregationPanel.excludeColsChange(m_config.getGroupByCols().getIncludeList());
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        if (specs == null || specs.length < 1 || specs[0] == null) {
            throw new NotConfigurableException("No input connection found.");
        }
        final DBDataPortObjectSpec dbSpec = (DBDataPortObjectSpec)specs[0];
        final DataTableSpec spec = dbSpec.getData().getKNIMETableSpec();
        try {
            final DBTableSpec dbTableSpec = dbSpec.getData().getDBTableSpec();
            m_outputTypeMappingComponent.setExternalSourceTableSpecification(
                dbTableSpec == null ? null : dbTableSpec.toExternalDataTableSpec());
            m_outputTypeMappingComponent.loadSettingsFrom(settings, specs);

            final DBAggregationFunctionProvider functionProvider =
                new DBAggregationFunctionProvider(dbSpec.getDBSession().getAggregationFunctions());

            m_config.loadValidatedSettingsForDialog(settings);
            m_aggregationPanel.loadSettingsFrom(settings, functionProvider, spec);
            m_patternPanel.loadSettingsFrom(settings, functionProvider, spec);
            m_typePanel.loadSettingsFrom(settings, functionProvider, spec);
            refreshDescriptionTabContent(functionProvider);
            m_groupCol.loadSettingsFrom(settings, new DataTableSpec[]{spec});
            changeColumnsInAggregation();

        } catch (final InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage());
        }
    }

    private void refreshDescriptionTabContent(final DBAggregationFunctionProvider functionProvider) {
        m_descriptionTab.removeAll();
        final GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.CENTER;
        c.fill = GridBagConstraints.BOTH;
        c.weightx = 1;
        c.weighty = 1;
        m_descriptionTab.add(functionProvider.getDescriptionPane(), c);
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        validateSettings(settings);
        m_groupCol.saveSettingsTo(settings);
        m_aggregationPanel.saveSettingsTo(settings);
        m_patternPanel.saveSettingsTo(settings);
        m_typePanel.saveSettingsTo(settings);
        m_config.saveSettingsForDialog(settings);
        m_outputTypeMappingComponent.saveSettingsTo(settings);
    }

    private void validateSettings(final NodeSettingsWO settings) throws InvalidSettingsException {
        //check if the dialog contains invalid group columns
        m_config.validateSettingsForDialog(settings);
        final Set<String> invalidInclCols = m_groupCol.getInvalidIncludeColumns();
        if (invalidInclCols != null && !invalidInclCols.isEmpty()) {
            throw new InvalidSettingsException(invalidInclCols.size() + " invalid group columns found.");
        }
        m_aggregationPanel.validate();
        m_patternPanel.validate();
        m_typePanel.validate();
    }
}
