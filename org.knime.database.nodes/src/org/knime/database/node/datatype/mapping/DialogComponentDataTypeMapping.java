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
 *   May 25, 2018 (Noemi_Balassa): created
 */
package org.knime.database.node.datatype.mapping;

import java.awt.BorderLayout;
import java.awt.Insets;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponent;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.database.datatype.mapping.DataTypeMappingDirection;

/**
 * Dialog component for setting up data type mapping rules.
 *
 * @param <X> the type whose instances describe the external data types.
 * @author Noemi Balassa
 */
public class DialogComponentDataTypeMapping<X> extends DialogComponent {

    private static final Border BORDER_INSETS = new EmptyBorder(new Insets(2, 6, 2, 6));

    private static final int HEIGHT_TABLE_PANEL = 147;

    private Collection<X> m_externalInputColumnTypes;

    private Collection<String> m_inputColumnNames;

    private Collection<DataType> m_knimeInputColumnTypes;

    private final NameToDataTypeMappingTable<X> m_nameToTypeMappingTable;

    private final DataTypeToTypeMappingTable<X> m_typeToTypeMappingTable;

    private final SettingsModelDataTypeMapping<X> m_settingsModel;

    /**
     * Constructs a {@link DialogComponentDataTypeMapping}.
     *
     * @param settingsModel the model of the dialog's settings.
     * @param typeToTypeDataModel the tabular data model of the data-type-to-data-type mapping table.
     * @param nameToTypeDataModel the tabular data model of the name-to-data-type mapping table.
     */
    public DialogComponentDataTypeMapping(final SettingsModelDataTypeMapping<X> settingsModel,
        final DataTypeToTypeMappingTableModel<X> typeToTypeDataModel,
        final NameToDataTypeMappingTableModel<X> nameToTypeDataModel) {
        this(settingsModel, new DataTypeToTypeMappingTable<>(typeToTypeDataModel),
            new NameToDataTypeMappingTable<>(nameToTypeDataModel));
    }

    /**
     * Constructs a {@link DialogComponentDataTypeMapping}.
     *
     * @param settingsModel the model of the dialog's settings.
     * @param typeToTypeMappingTable the table for displaying and editing data-type-to-data-type mappings.
     * @param nameToTypeMappingTable the table for displaying and editing name-to-data-type mappings.
     */
    public DialogComponentDataTypeMapping(final SettingsModelDataTypeMapping<X> settingsModel,
        final DataTypeToTypeMappingTable<X> typeToTypeMappingTable,
        final NameToDataTypeMappingTable<X> nameToTypeMappingTable) {
        super(settingsModel);
        m_settingsModel = settingsModel;
        final JPanel panel = getComponentPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.PAGE_AXIS));
        panel.setBorder(BORDER_INSETS);
        // Type to type mapping table
        final JPanel typeToTypeMappingPanel = new FixedHeightPanel(HEIGHT_TABLE_PANEL, new BorderLayout());
        typeToTypeMappingPanel
            .setBorder(BorderFactory.createTitledBorder(BorderFactory.createEmptyBorder(), "Mapping by type"));
        m_typeToTypeMappingTable = typeToTypeMappingTable;
        final JScrollPane typeToTypeMappingScrollPane = new JScrollPane(typeToTypeMappingTable);
        typeToTypeMappingScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        typeToTypeMappingScrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        typeToTypeMappingPanel.add(typeToTypeMappingScrollPane, BorderLayout.CENTER);
        panel.add(typeToTypeMappingPanel);
        // Name to type mapping table
        final JPanel nameToTypeMappingPanel = new FixedHeightPanel(HEIGHT_TABLE_PANEL, new BorderLayout());
        nameToTypeMappingPanel
            .setBorder(BorderFactory.createTitledBorder(BorderFactory.createEmptyBorder(), "Mapping by name"));
        m_nameToTypeMappingTable = nameToTypeMappingTable;
        final JScrollPane nameToTypeMappingScrollPane = new JScrollPane(nameToTypeMappingTable);
        nameToTypeMappingScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        nameToTypeMappingScrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        nameToTypeMappingPanel.add(nameToTypeMappingScrollPane, BorderLayout.CENTER);
        panel.add(nameToTypeMappingPanel);
    }

    /**
     * Gets the data type mapping settings model associated with this component.
     *
     * @return a {@link SettingsModelDataTypeMapping} object.
     */
    public SettingsModelDataTypeMapping<X> getDataTypeMappingModel() {
        return m_settingsModel;
    }

    /**
     * Sets the KNIME input table's specification.
     *
     * @param tableSpecification the KNIME input table specification, or {@code null} if not available.
     */
    public void setKnimeInputTableSpecification(final DataTableSpec tableSpecification) {
        if (tableSpecification == null) {
            setInputColumnNames(null);
            setKnimeInputColumnTypes(null);
        } else {
            final int columnCount = tableSpecification.getNumColumns();
            final Collection<String> columnNames = new LinkedHashSet<>(columnCount);
            final Collection<DataType> columnTypes = new HashSet<>(columnCount);
            for (int i = 0; i < columnCount; i++) {
                final DataColumnSpec columnSpecification = tableSpecification.getColumnSpec(i);
                columnNames.add(columnSpecification.getName());
                columnTypes.add(columnSpecification.getType());
            }
            setInputColumnNames(columnNames);
            setKnimeInputColumnTypes(columnTypes);
        }
    }

    @Override
    public void setToolTipText(final String text) {
        // No tool tip.
    }

    @Override
    protected void checkConfigurabilityBeforeLoad(final PortObjectSpec[] specs) throws NotConfigurableException {
        // Nothing to check.
    }

    @Override
    protected void setEnabledComponents(final boolean enabled) {
        m_nameToTypeMappingTable.setEnabled(enabled);
        m_typeToTypeMappingTable.setEnabled(enabled);
    }

    /**
     * Sets the external input table's column types.
     *
     * @param <T> the type of the argument collection.
     * @param externalInputColumnTypes the collection of column types. May be {@code null}.
     */
    protected <T extends Collection<X>> void setExternalInputColumnTypes(final T externalInputColumnTypes) {
        DataTypeMappingConfiguration.ensureMappingDirection(m_settingsModel.getDataTypeMappingDirection(),
            DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        m_externalInputColumnTypes = externalInputColumnTypes;
    }

    /**
     * Sets the input table's column names.
     *
     * @param inputColumnNames the ordered collection of column names. May be {@code null}.
     */
    protected void setInputColumnNames(final Collection<String> inputColumnNames) {
        m_inputColumnNames = inputColumnNames;
    }

    /**
     * Sets the KNIME input table's column types.
     *
     * @param <T> the type of the argument collection.
     * @param knimeInputColumnTypes the collection of column types. May be {@code null}.
     */
    protected <T extends Collection<DataType>> void setKnimeInputColumnTypes(final T knimeInputColumnTypes) {
        DataTypeMappingConfiguration.ensureMappingDirection(m_settingsModel.getDataTypeMappingDirection(),
            DataTypeMappingDirection.KNIME_TO_EXTERNAL);
        m_knimeInputColumnTypes = knimeInputColumnTypes;
    }

    /**
     * Stops all table cell editors on this dialog component. If validation prevents stopping an editor then
     * {@code false} is returned.
     *
     * @return {@code true} iff editing was stopped.
     */
    protected boolean stopTableCellEditing() {
        boolean result = true;
        final DataTypeToTypeMappingTable<X> typeToTypeMappingTable = m_typeToTypeMappingTable;
        if (typeToTypeMappingTable.isEditing()) {
            result &= typeToTypeMappingTable.getCellEditor().stopCellEditing();
        }
        final DataTypeToTypeMappingTable<X> nameToTypeMappingTable = m_nameToTypeMappingTable;
        if (nameToTypeMappingTable.isEditing()) {
            result &= nameToTypeMappingTable.getCellEditor().stopCellEditing();
        }
        return result;
    }

    @Override
    protected void updateComponent() {
        // After cancel a cell may still be edited; stop with the old models in place.
        stopTableCellEditing();
        // Update table models.
        final SettingsModelDataTypeMapping<X> settingsModel = m_settingsModel;
        setEnabledComponents(settingsModel.isEnabled());
        final DataTypeMappingConfiguration<X> configuration = settingsModel.getDataTypeMappingConfiguration();
        final DataTypeMappingTableModel<X> nameToTypeDataModel = m_nameToTypeMappingTable.getTableModel();
        nameToTypeDataModel.setRowsFrom(configuration);
        nameToTypeDataModel.setInputColumnNames(m_inputColumnNames);
        final DataTypeMappingTableModel<X> typeToTypeDataModel = m_typeToTypeMappingTable.getTableModel();
        typeToTypeDataModel.setRowsFrom(configuration);
        typeToTypeDataModel.setInputColumnNames(m_inputColumnNames);
        if (m_settingsModel.getDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME) {
            nameToTypeDataModel.setExternalInputColumnTypes(m_externalInputColumnTypes);
            typeToTypeDataModel.setExternalInputColumnTypes(m_externalInputColumnTypes);
        } else {
            nameToTypeDataModel.setKnimeInputColumnTypes(m_knimeInputColumnTypes);
            typeToTypeDataModel.setKnimeInputColumnTypes(m_knimeInputColumnTypes);
        }

    }

    @Override
    protected void validateSettingsBeforeSave() throws InvalidSettingsException {
        stopTableCellEditing();
        final SettingsModelDataTypeMapping<X> settingsModel = m_settingsModel;
        final DataTypeMappingConfiguration<X> configuration = settingsModel.getDataTypeMappingRegistry()
            .createMappingConfiguration(settingsModel.getDataTypeMappingDirection());
        final DataTypeMappingTableModel<X> typeToTypeDataModel = m_typeToTypeMappingTable.getTableModel();
        typeToTypeDataModel.addRowsTo(configuration);
        final DataTypeMappingTableModel<X> nameToTypeDataModel = m_nameToTypeMappingTable.getTableModel();
        nameToTypeDataModel.addRowsTo(configuration);
        settingsModel.setDataTypeMappingConfiguration(configuration);
    }

}
