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
import javax.swing.JTable;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponent;
import org.knime.core.node.port.PortObjectSpec;

/**
 * Dialog component for setting up data type mapping rules.
 *
 * @author Noemi Balassa
 */
public class DialogComponentDataTypeMapping extends DialogComponent {

    private static final Border BORDER_INSETS = new EmptyBorder(new Insets(2, 6, 2, 6));

    private static final int HEIGHT_TABLE_PANEL = 127;

    private final JTable m_nameToTypeMappingTable;

    private final JTable m_typeToTypeMappingTable;

    /**
     * Constructs a {@link DialogComponentDataTypeMapping}.
     *
     * @param settingsModel the model of the dialog's settings.
     */
    public DialogComponentDataTypeMapping(final SettingsModelDataTypeMapping settingsModel) {
        super(settingsModel);
        final JPanel panel = getComponentPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.PAGE_AXIS));
        panel.setBorder(BORDER_INSETS);
        // Type to type mapping table
        final JPanel typeToTypeMappingPanel = new FixedHeightPanel(HEIGHT_TABLE_PANEL, new BorderLayout());
        typeToTypeMappingPanel
            .setBorder(BorderFactory.createTitledBorder(BorderFactory.createEmptyBorder(), "Conversion by type"));
        final JTable typeToTypeMappingTable = new DataTypeToTypeMappingTable();
        m_typeToTypeMappingTable = typeToTypeMappingTable;
        typeToTypeMappingPanel.add(new JScrollPane(typeToTypeMappingTable), BorderLayout.CENTER);
        panel.add(typeToTypeMappingPanel);
        // Name to type mapping table
        final JPanel nameToTypeMappingPanel = new FixedHeightPanel(HEIGHT_TABLE_PANEL, new BorderLayout());
        nameToTypeMappingPanel
            .setBorder(BorderFactory.createTitledBorder(BorderFactory.createEmptyBorder(), "Conversion by name"));
        final JTable nameToTypeMappingTable = new NameToDataTypeMappingTable();
        m_nameToTypeMappingTable = nameToTypeMappingTable;
        nameToTypeMappingPanel.add(new JScrollPane(nameToTypeMappingTable), BorderLayout.CENTER);
        panel.add(nameToTypeMappingPanel);
    }

    @Override
    protected void updateComponent() {
        final SettingsModelDataTypeMapping settingsModel = (SettingsModelDataTypeMapping)getModel();
        setEnabledComponents(settingsModel.isEnabled());
    }

    @Override
    protected void validateSettingsBeforeSave() throws InvalidSettingsException {
        // TODO (AP-8822): Add validation.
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
