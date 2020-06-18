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

package org.knime.node.datatype.mapping;

import static java.util.Objects.requireNonNull;

import java.awt.BorderLayout;
import java.awt.Insets;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponent;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.datatype.mapping.DataTypeMappingService;
import org.knime.datatype.mapping.ExternalDataColumnSpec;
import org.knime.datatype.mapping.ExternalDataTableSpec;

/**
 * Dialog component for setting up data type mapping rules.
 *
 * @param <X> the type whose instances describe the external data types.
 * @author Noemi Balassa
 */
public class DialogComponentDataTypeMapping<X> extends DialogComponent {


    /**Name of the tab for the external to KNIME mapping direction.*/
    public static final String TAB_EXTERNAL_TO_KNIME = "Input Type Mapping";
    /**Name of the tab for the KNIME to external type mapping direction.*/
    public static final String TAB_KNIME_TO_EXTERNAL = "Output Type Mapping";

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DialogComponentDataTypeMapping.class);

    private static final Border BORDER_INSETS = new EmptyBorder(new Insets(2, 6, 2, 6));

    private static final int TABLE_NAME_PANEL_HEIGHT = 127;

    private static final int TABLE_TYPE_PANEL_HEIGHT = 205;

    private static final int TABLE_PANEL_WIDTH = 600;

    private Collection<String> m_sourceColumnNames;

    private Collection<ExternalDataColumnSpec<X>> m_externalSourceColumns;

    private Collection<DataColumnSpec> m_knimeSourceColumns;

    private DataTypeMappingService<X, ?, ?> m_mappingService;

    private final NameToDataTypeMappingTable<X> m_nameToTypeMappingTable;

    private final DataTypeToTypeMappingTable<X> m_typeToTypeMappingTable;

    private DataTypeMappingConfiguration<X> m_inputDataTypeMappingConfiguration;

    private final boolean m_disallowEmpty;

    //Flag that indicates if the component is disabled due to missing settings
    private boolean m_disabled;
    private final JScrollPane m_nameToTypeMappingScrollPane;
    private final JScrollPane m_typeToTypeMappingScrollPane;

    /**
     * Constructs a {@link DialogComponentDataTypeMapping}.
     *
     * @param settingsModel the model of the dialog's settings.
     */
    public DialogComponentDataTypeMapping(final SettingsModelDataTypeMapping<X> settingsModel) {
        this(settingsModel, false);
    }
    /**
     * Constructs a {@link DialogComponentDataTypeMapping}.
     *
     * @param settingsModel the model of the dialog's settings.
     * @param disallowEmpty <code>true</code> if at least one rule needs to be specified
     */
    public DialogComponentDataTypeMapping(final SettingsModelDataTypeMapping<X> settingsModel,
        final boolean disallowEmpty) {
        super(settingsModel);
        m_disallowEmpty = disallowEmpty;
        final JPanel panel = getComponentPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.PAGE_AXIS));
        panel.setBorder(BORDER_INSETS);
        // Name to type mapping table
        final JPanel nameToTypeMappingPanel =
            new FixedSizePanel(TABLE_NAME_PANEL_HEIGHT, TABLE_PANEL_WIDTH, new BorderLayout());
        nameToTypeMappingPanel
            .setBorder(BorderFactory.createTitledBorder(BorderFactory.createEmptyBorder(), "Mapping by Name"));
        final NameToDataTypeMappingTable<X> nameToTypeMappingTable = new NameToDataTypeMappingTable<>(
            new NameToDataTypeMappingTableModel<>(settingsModel, this::getMappingService));
        m_nameToTypeMappingTable = nameToTypeMappingTable;
        m_nameToTypeMappingScrollPane = new JScrollPane(nameToTypeMappingTable);
        m_nameToTypeMappingScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        m_nameToTypeMappingScrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        nameToTypeMappingPanel.add(m_nameToTypeMappingScrollPane, BorderLayout.CENTER);
        panel.add(nameToTypeMappingPanel);
        // Type to type mapping table
        final JPanel typeToTypeMappingPanel =
            new FixedSizePanel(TABLE_TYPE_PANEL_HEIGHT, TABLE_PANEL_WIDTH, new BorderLayout());
        typeToTypeMappingPanel
            .setBorder(BorderFactory.createTitledBorder(BorderFactory.createEmptyBorder(), "Mapping by Type"));
        final DataTypeToTypeMappingTable<X> typeToTypeMappingTable = new DataTypeToTypeMappingTable<>(
            new DataTypeToTypeMappingTableModel<>(settingsModel, this::getMappingService));
        m_typeToTypeMappingTable = typeToTypeMappingTable;
        m_typeToTypeMappingScrollPane = new JScrollPane(typeToTypeMappingTable);
        m_typeToTypeMappingScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        m_typeToTypeMappingScrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        typeToTypeMappingPanel.add(m_typeToTypeMappingScrollPane, BorderLayout.CENTER);
        panel.add(typeToTypeMappingPanel);
    }

    /**
     * Gets the data type mapping settings model associated with this component.
     *
     * @return a {@link SettingsModelDataTypeMapping} object.
     */
    @SuppressWarnings("unchecked")
    public SettingsModelDataTypeMapping<X> getDataTypeMappingModel() {
        return (SettingsModelDataTypeMapping<X>)getModel();
    }

    /**
     * Sets the external source table's specification.
     *
     * @param tableSpecification the external table specification, or {@code null} if not available.
     */
    public void setExternalSourceTableSpecification(final ExternalDataTableSpec<X> tableSpecification) {
        if (tableSpecification == null) {
            setSourceColumnNames(null);
            setExternalSourceColumns(null);
        } else {
            final List<ExternalDataColumnSpec<X>> columnSpecifications = tableSpecification.getColumns();
            final int columnCount = columnSpecifications.size();
            final Collection<String> columnNames = new LinkedHashSet<>(columnCount);
            final Collection<ExternalDataColumnSpec<X>> columns = new HashSet<>(columnCount);
            for (final ExternalDataColumnSpec<X> columnSpecification : columnSpecifications) {
                columnNames.add(columnSpecification.getName());
                columns.add(columnSpecification);
            }
            setSourceColumnNames(columnNames);
            setExternalSourceColumns(columns);
        }
    }

    /**
     * Sets the KNIME source table's specification.
     *
     * @param tableSpecification the KNIME source table specification, or {@code null} if not available.
     */
    public void setKnimeSourceTableSpecification(final DataTableSpec tableSpecification) {
        if (tableSpecification == null) {
            setSourceColumnNames(null);
            setKnimeSourceColumns(null);
        } else {
            final int columnCount = tableSpecification.getNumColumns();
            final Collection<String> columnNames = new LinkedHashSet<>(columnCount);
            final Collection<DataColumnSpec> columns = new HashSet<>(columnCount);
            for (int i = 0; i < columnCount; i++) {
                final DataColumnSpec columnSpecification = tableSpecification.getColumnSpec(i);
                columnNames.add(columnSpecification.getName());
                columns.add(columnSpecification);
            }
            setSourceColumnNames(columnNames);
            setKnimeSourceColumns(columns);
        }
    }

    /**
     * Sets the data type mapping service to use.
     *
     * @param mappingService the data type mapping service for this component to use.
     * @throws NullPointerException if {@code mappingService} is {@code null}.
     */
    public void setMappingService(final DataTypeMappingService<X, ?, ?> mappingService) {
        m_mappingService = requireNonNull(mappingService, "mappingService");
    }

    @Override
    public void setToolTipText(final String text) {
        getComponentPanel().setToolTipText(text);
        m_nameToTypeMappingScrollPane.setToolTipText(text);
        m_typeToTypeMappingScrollPane.setToolTipText(text);
    }

    /**
     * Gets the input data type configuration.
     *
     * @return a {@link DataTypeMappingConfiguration} object
     */
    public DataTypeMappingConfiguration<X> getInputDataTypeMappingConfiguration() {
        return m_inputDataTypeMappingConfiguration;
    }

    /**
     * Sets the configuration that contains the input data type mapping rules.
     *
     * @param inputDataTypeMappingConfiguration the {@link DataTypeMappingConfiguration} object to set.
     */
    public void
        setInputDataTypeMappingConfiguration(final DataTypeMappingConfiguration<X> inputDataTypeMappingConfiguration) {
        m_inputDataTypeMappingConfiguration = inputDataTypeMappingConfiguration;
        m_typeToTypeMappingTable.getTableModel()
            .setInputDataTypeMappingConfiguration(m_inputDataTypeMappingConfiguration);
        m_nameToTypeMappingTable.getTableModel()
            .setInputDataTypeMappingConfiguration(m_inputDataTypeMappingConfiguration);
    }

    @Override
    public void updateComponent() {
        // After cancel a cell may still be edited; stop with the old models in place.
        stopTableCellEditing();
        // Update table models.
        final SettingsModelDataTypeMapping<X> settingsModel = getDataTypeMappingModel();
        setEnabledComponents(settingsModel.isEnabled() && !m_disabled);
        if (m_disabled) {
            //nothing to update since the component is disabled
            return;
        }
        final DataTypeMappingService<X, ?, ?> mappingService = m_mappingService;
        if (mappingService != null) {
            final DataTypeMappingConfiguration<X> inputConfiguration = m_inputDataTypeMappingConfiguration;
            try {
                final DataTypeMappingConfiguration<X> configuration =
                    settingsModel.getDataTypeMappingConfiguration(mappingService);
                final DataTypeMappingTableModel<X> nameToTypeDataModel = m_nameToTypeMappingTable.getTableModel();
                nameToTypeDataModel.setRowsFrom(inputConfiguration, configuration);
                nameToTypeDataModel.setSourceColumnNames(m_sourceColumnNames);
                final DataTypeMappingTableModel<X> typeToTypeDataModel = m_typeToTypeMappingTable.getTableModel();
                typeToTypeDataModel.setRowsFrom(inputConfiguration, configuration);
                typeToTypeDataModel.setSourceColumnNames(m_sourceColumnNames);
                if (settingsModel.getDataTypeMappingDirection() == DataTypeMappingDirection.EXTERNAL_TO_KNIME) {
                    nameToTypeDataModel.setExternalSourceColumnSpecs(m_externalSourceColumns);
                    typeToTypeDataModel.setExternalSourceColumnSpecs(m_externalSourceColumns);
                } else {
                    nameToTypeDataModel.setKnimeSourceColumnSpecs(m_knimeSourceColumns);
                    typeToTypeDataModel.setKnimeSourceColumnSpecs(m_knimeSourceColumns);
                }
            } catch (final InvalidSettingsException exception) {
                LOGGER.error("Could not update the data type mapping dialog component.", exception);
            }
        } else {
            LOGGER.coding("Data type mapping service is not available."
                + " It is not possible to update the data type mapping dialog component.");
        }
    }

    @Override
    protected void checkConfigurabilityBeforeLoad(final PortObjectSpec[] specs) throws NotConfigurableException {
        // Nothing to check.
    }

    /**
     * If set to <code>true</code> the component is disabled and will not show any mapping rules. It will also not
     * interpret its settings but simply retain them as they are. So closing and opening the dialog with a disabled
     * component will keep the settings as they are.
     *
     * @param disabled the disabled to set
     * @see #setToolTipText(String)
     */
    public void setDisabled(final boolean disabled) {
        m_disabled = disabled;
    }

    @Override
    protected void setEnabledComponents(final boolean enabled) {
        m_nameToTypeMappingTable.setEnabled(enabled);
        m_typeToTypeMappingTable.setEnabled(enabled);
    }

    /**
     * Sets the external source table's columns.
     *
     * @param <T> the type of the argument collection.
     * @param externalSourceColumns the collection of column types. May be {@code null}.
     */
    protected <T extends Collection<ExternalDataColumnSpec<X>>> void
        setExternalSourceColumns(final T externalSourceColumns) {
        DataTypeMappingConfiguration.ensureMappingDirection(getDataTypeMappingModel().getDataTypeMappingDirection(),
            DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        m_externalSourceColumns = externalSourceColumns;
    }

    /**
     * Sets the KNIME source table's columns.
     *
     * @param <T> the type of the argument collection.
     * @param knimeSourceColumns the collection of column types. May be {@code null}.
     */
    protected <T extends Collection<DataColumnSpec>> void setKnimeSourceColumns(final T knimeSourceColumns) {
        DataTypeMappingConfiguration.ensureMappingDirection(getDataTypeMappingModel().getDataTypeMappingDirection(),
            DataTypeMappingDirection.KNIME_TO_EXTERNAL);
        m_knimeSourceColumns = knimeSourceColumns;
    }

    /**
     * Sets the source table's column names.
     *
     * @param sourceColumnNames the ordered collection of column names. May be {@code null}.
     */
    protected void setSourceColumnNames(final Collection<String> sourceColumnNames) {
        m_sourceColumnNames = sourceColumnNames;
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
    protected void validateSettingsBeforeSave() throws InvalidSettingsException {

        if (m_disabled) {
            //Keep the old settings as they are.
            return;
        }

        stopTableCellEditing();
        final DataTypeMappingService<X, ?, ?> mappingService = m_mappingService;
        if (mappingService == null) {
            throw new InvalidSettingsException("Data type mapping service is not available.");
        }
        try {
            final SettingsModelDataTypeMapping<X> settingsModel = getDataTypeMappingModel();
            final DataTypeMappingConfiguration<X> configuration =
                mappingService.createMappingConfiguration(settingsModel.getDataTypeMappingDirection());
            final DataTypeMappingTableModel<X> typeToTypeDataModel = m_typeToTypeMappingTable.getTableModel();
            typeToTypeDataModel.addRowsTo(configuration);
            final DataTypeMappingTableModel<X> nameToTypeDataModel = m_nameToTypeMappingTable.getTableModel();
            nameToTypeDataModel.addRowsTo(configuration);
            if (m_disallowEmpty && configuration.getTypeRules().isEmpty() && configuration.getNameRules().isEmpty()) {
                final String direction =
                        configuration.getDirection().equals(DataTypeMappingDirection.EXTERNAL_TO_KNIME)
                        ? "input" : "output";
                throw new InvalidSettingsException("Please provide at least one " + direction + " type mapping rule");
            }
            settingsModel.setDataTypeMappingConfiguration(configuration);
        } catch (IllegalStateException e) {
            throw new InvalidSettingsException(e.getMessage(), e);
        }
    }

    private DataTypeMappingService<X, ?, ?> getMappingService() {
        return m_mappingService;
    }

}
