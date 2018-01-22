/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 * ---------------------------------------------------------------------
 *
 * History
 *   Dec 11, 2017 (Viktor_Buria): created
 */
package org.knime.database.node.component.typeconverter;

import static org.knime.database.node.component.typeconverter.TypeConverterTableModel.COLUMN_CONVERT_TO_TYPE_IDX;
import static org.knime.database.node.component.typeconverter.TypeConverterTableModel.COLUMN_TYPE_IDX;

import java.awt.BorderLayout;
import java.awt.Dimension;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponent;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;

/**
 * The Type Converter dialog component
 *
 * @author Viktor Buria, KNIME
 * @param <T> a type for conversion
 * @param <CT> a type after conversion
 */
public class TypeConverterDialogComponent<T, CT> extends DialogComponent {

    private static final int PANEL_DEFAULT_WIDTH = 500;

    private static final int PANEL_DEFAULT_HEIGHT = 320;

    private final TypeConverterHelper<T, CT> m_typeConverterHelper;

    private final JTable m_table;

    /**
     * Constructor
     *
     * @param model the settings model
     * @param typeConverterHelper the type converter helper to provide type specific operations
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public TypeConverterDialogComponent(final SettingsModelTypeConverter model,
        final TypeConverterHelper<T, CT> typeConverterHelper) {
        super(model);
        m_typeConverterHelper = typeConverterHelper;

        final JPanel panel = new JPanel(new BorderLayout());

        m_table = new JTable(model.getTableModel());
        m_table.setPreferredScrollableViewportSize(new Dimension(PANEL_DEFAULT_WIDTH, PANEL_DEFAULT_HEIGHT));
        m_table.getTableHeader().setReorderingAllowed(false);
        m_table.setFillsViewportHeight(true);
        m_table.addMouseListener(new TypeConverterTableMouseListener<>(typeConverterHelper));

        final TableColumnModel tableModel = m_table.getColumnModel();
        tableModel.getColumn(COLUMN_TYPE_IDX).setCellRenderer(new TypeCellRenderer());

        TableColumn sqlTypeColumn = tableModel.getColumn(COLUMN_CONVERT_TO_TYPE_IDX);
        sqlTypeColumn.setCellEditor(new ConvertToTypeCellEditor(typeConverterHelper));
        sqlTypeColumn.setCellRenderer(new ConvertToTypeCellRenderer(typeConverterHelper));

        final JScrollPane scrollPane = new JScrollPane(m_table);
        panel.add(scrollPane);

        getComponentPanel().add(panel);
    }

    /**
     * Set DB type converter registry
     * 
     * @param typeConverterRegistry
     */
    public void setDBTypeConverterRegistry(final DBTypeConverterRegistry typeConverterRegistry) {
        m_typeConverterHelper.setDBTypeConverterRegistry(typeConverterRegistry);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void updateComponent() {

    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void validateSettingsBeforeSave() throws InvalidSettingsException {
        stopTableCellEditing();
    }

    /**
     * To stop cell editing.
     */
    private void stopTableCellEditing() {
        if (m_table.isEditing()) {
            m_table.getCellEditor().stopCellEditing();
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void checkConfigurabilityBeforeLoad(final PortObjectSpec[] portObjectSpecs)
        throws NotConfigurableException {
        // nothing to do
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void setEnabledComponents(final boolean enabled) {
        // nothing to do
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setToolTipText(final String text) {
        // nothing to do
    }
}
