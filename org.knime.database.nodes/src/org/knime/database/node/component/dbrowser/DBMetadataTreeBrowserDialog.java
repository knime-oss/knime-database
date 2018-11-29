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
 *   Mar 3, 2017 (adewi): created
 */
package org.knime.database.node.component.dbrowser;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import org.knime.core.node.ExecutionMonitor;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.model.DBObject;
import org.knime.database.node.component.dbrowser.filter.selected.SelectedElementFilter;
import org.knime.database.node.component.dbrowser.filter.selection.SelectionFilter;
import org.knime.database.node.component.sqleditor.DBDataTypeMappingConfigurationSupplier;

/**
 * The dialog window for the metadata tree browser.
 *
 * @author Andisa Dewi, KNIME.com, Berlin, Germany
 */
public class DBMetadataTreeBrowserDialog extends JDialog {

    private static final long serialVersionUID = 3508901287156639856L;

    private static final int PANEL_DEFAULT_WIDTH = 500;

    private static final int PANEL_DEFAULT_HEIGHT = 500;

    private static final boolean MODAL_WINDOW = true;

    private static final String SEARCH_LABEL = "";

    private final DBMetadataTreeBrowserPanel m_panel;

    private DBObject m_selectedObject = null;

    private final SelectionFilter m_selectionFilter;

    private final ExecutionMonitor m_executionMonitor;

    private final DBSearchFilterPanel m_searchFilterPanel;

    /**
     * Constructor for the metadata tree browser dialog.
     *
     * @param frame the parent frame
     * @param metadataReader the metadata reader
     * @param label the label for the dialog window
     * @param selectionFilter the selection filter
     * @param selectedElementFilter the selected element filter
     * @param executionMonitor from the node
     */
    public DBMetadataTreeBrowserDialog(final Frame frame, final DBMetadataReader metadataReader, final String label,
        final SelectionFilter selectionFilter, final SelectedElementFilter selectedElementFilter,
        final ExecutionMonitor executionMonitor) {
        super(frame, MODAL_WINDOW);
        m_selectionFilter = selectionFilter;

        setTitle(label);
        setPreferredSize(new Dimension(PANEL_DEFAULT_WIDTH, PANEL_DEFAULT_HEIGHT));
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        m_executionMonitor = executionMonitor;

        m_panel = new DBMetadataTreeBrowserPanel(executionMonitor, metadataReader, selectionFilter,
            selectedElementFilter, selectedObject -> executeOkCommand());

        m_searchFilterPanel = new DBSearchFilterPanel(m_panel, SEARCH_LABEL);

        m_panel.registerTreeRefreshListener(m_searchFilterPanel::doSearch);

        add(m_searchFilterPanel, BorderLayout.NORTH);
        add(m_panel, BorderLayout.CENTER);

        final JPanel buttonPanel = createControlButtonPanel();
        add(buttonPanel, BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(frame);
    }

    /**
     * Reinitialize the dialog.
     */
    public void reinitDialog() {
        m_panel.updateFetchTimeInformation();
        m_panel.updateTreeFilter(m_searchFilterPanel.getSearchFilter());
    }

    /**
     * Sets the external to KNIME mapping configuration supplier.
     *
     * @param externalToKnimeSupplier the configuration supplier that contains the data type mapping rules
     */
    public void setDataTypeMapping(final DBDataTypeMappingConfigurationSupplier externalToKnimeSupplier) {
        m_panel.setDataTypeMapping(externalToKnimeSupplier);
    }

    private JPanel createControlButtonPanel() {
        final JPanel buttonPanel = new JPanel(new FlowLayout());
        final JButton okButton = new JButton("OK");
        okButton.addActionListener(e -> executeOkCommand());
        buttonPanel.add(okButton, BorderLayout.EAST);

        final JButton cancelButton = new JButton("Cancel");
        cancelButton.addActionListener(e -> closeDialog());
        buttonPanel.add(cancelButton, BorderLayout.WEST);

        return buttonPanel;
    }

    /**
     * execute ok command on dialog
     */
    public void executeOkCommand() {
        final DBObject selectedObj = m_panel.getSelectedObject();
        if (selectedObj != null) {
            setSelectedObject(selectedObj);
            closeDialog();
        } else {
            JOptionPane.showMessageDialog(m_panel, getSelectionFilter().getErrorMessage(), "Selection not allowed",
                JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Get the selected object in the tree browser.
     *
     * @return the selected object
     */
    public DBObject getSelectedObject() {
        return m_selectedObject;
    }

    /**
     * @param selectedObject the selectedObject to set
     */
    public void setSelectedObject(final DBObject selectedObject) {
        m_selectedObject = selectedObject;
    }

    /**
     * @return the selectionFilter
     */
    public SelectionFilter getSelectionFilter() {
        return m_selectionFilter;
    }

    /**
     *
     */
    public void switchToTreeUI() {
        m_panel.switchToTreeUI();
    }

    /**
     * Open the dialog window and update the selected element filter.
     *
     * @param selectedElementFilter the new selected element filter
     */
    public void open(final SelectedElementFilter selectedElementFilter) {
        m_panel.updateSelectedObject(selectedElementFilter);
        m_selectedObject = m_panel.getSelectedObject();
        setVisible(true);
    }

    /**
     * To close the dialog
     */
    public void closeDialog() {
        m_executionMonitor.getProgressMonitor().setExecuteCanceled();
        m_panel.cancelWorkers();
        dispose();
    }

}
