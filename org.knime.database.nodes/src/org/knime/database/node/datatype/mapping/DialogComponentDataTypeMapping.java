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

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;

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

    private static final int HEIGHT_TABLE_PANEL = 127;

    // TODO (AP-9742): Change ? to X.
    private final NameToDataTypeMappingTable<?> m_nameToTypeMappingTable;

    private final DataTypeToTypeMappingTable<?> m_typeToTypeMappingTable;

    private final SettingsModelDataTypeMapping<X> m_settingsModel;

    /**
     * Constructs a {@link DialogComponentDataTypeMapping}.
     *
     * @param settingsModel the model of the dialog's settings.
     */
    public DialogComponentDataTypeMapping(final SettingsModelDataTypeMapping<X> settingsModel) {
        super(settingsModel);
        m_settingsModel = settingsModel;
        final DataTypeMappingDirection mappingDirection = settingsModel.getDataTypeMappingDirection();
        final JPanel panel = getComponentPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.PAGE_AXIS));
        panel.setBorder(BORDER_INSETS);
        // Type to type mapping table
        // TODO (AP-9742): Limit the height. = new FixedHeightPanel(HEIGHT_TABLE_PANEL, new BorderLayout());
        final JPanel typeToTypeMappingPanel = new JPanel(new BorderLayout());
        typeToTypeMappingPanel
            .setBorder(BorderFactory.createTitledBorder(BorderFactory.createEmptyBorder(), "Conversion by type"));
        final DataTypeToTypeMappingTable<?> typeToTypeMappingTable =
            new DataTypeToTypeMappingTable<>(new DataTypeToTypeMappingTableModel(mappingDirection));
        m_typeToTypeMappingTable = typeToTypeMappingTable;
        typeToTypeMappingPanel.add(new JScrollPane(typeToTypeMappingTable), BorderLayout.CENTER);
        panel.add(typeToTypeMappingPanel);
        // Name to type mapping table
        final JPanel nameToTypeMappingPanel = new FixedHeightPanel(HEIGHT_TABLE_PANEL, new BorderLayout());
        nameToTypeMappingPanel
            .setBorder(BorderFactory.createTitledBorder(BorderFactory.createEmptyBorder(), "Conversion by name"));
        final NameToDataTypeMappingTable<?> nameToTypeMappingTable =
            new NameToDataTypeMappingTable<>(new NameToDataTypeMappingTableModel(mappingDirection));
        m_nameToTypeMappingTable = nameToTypeMappingTable;
        nameToTypeMappingPanel.add(new JScrollPane(nameToTypeMappingTable), BorderLayout.CENTER);
        // TODO (AP-9742): Add the table again to the component.
        //panel.add(nameToTypeMappingPanel);
    }

    /**
     * Gets the data type mapping settings model associated with this component.
     *
     * @return a {@link SettingsModelDataTypeMapping} object.
     */
    public SettingsModelDataTypeMapping<X> getDataTypeMappingModel() {
        return m_settingsModel;
    }

    @Override
    protected void updateComponent() {
        final SettingsModelDataTypeMapping<X> settingsModel = m_settingsModel;
        setEnabledComponents(settingsModel.isEnabled());
        final DataTypeMappingConfiguration<X> configuration = settingsModel.getDataTypeMappingConfiguration();
        // TODO (AP-9742): The unsafe cast is to be removed after the type parameters get fixed.
        @SuppressWarnings("unchecked") // Currently X can only be SQLType.
        final DataTypeMappingTableModel<X> typeToTypeDataModel =
            (DataTypeMappingTableModel<X>)m_typeToTypeMappingTable.getTableModel();
        typeToTypeDataModel.setRowsFrom(configuration);
        @SuppressWarnings("unchecked") // Currently X can only be SQLType.
        final DataTypeMappingTableModel<X> nameToTypeDataModel =
            (DataTypeMappingTableModel<X>)m_nameToTypeMappingTable.getTableModel();
        nameToTypeDataModel.setRowsFrom(configuration);
    }

    @Override
    protected void validateSettingsBeforeSave() throws InvalidSettingsException {
        final SettingsModelDataTypeMapping<X> settingsModel = m_settingsModel;
        final DataTypeMappingConfiguration<X> configuration =
            new DataTypeMappingConfiguration<>(settingsModel.getDataTypeMappingDirection());
        // TODO (AP-9742): The unsafe cast is to be removed after the type parameters get fixed.
        @SuppressWarnings("unchecked") // Currently X can only be SQLType.
        final DataTypeMappingTableModel<X> typeToTypeDataModel =
            (DataTypeMappingTableModel<X>)m_typeToTypeMappingTable.getTableModel();
        typeToTypeDataModel.addRowsTo(configuration);
        @SuppressWarnings("unchecked") // Currently X can only be SQLType.
        final DataTypeMappingTableModel<X> nameToTypeDataModel =
            (DataTypeMappingTableModel<X>)m_nameToTypeMappingTable.getTableModel();
        nameToTypeDataModel.addRowsTo(configuration);
        settingsModel.setDataTypeMappingConfiguration(configuration);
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

    @Override
    public void setToolTipText(final String text) {
        // No tool tip.
    }

}
