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

package org.knime.database.node.manipulation.concatenate;

import java.awt.FlowLayout;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JRadioButton;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.session.DBMetadata;
import org.knime.database.session.DBSession;

/**
 * This is the dialog for the database concatenate node.
 *
 * @author Zkriya Rakhimberdiyev
 */
public class DBConcatenateNodeDialog extends NodeDialogPane {

    private final DBConcatenateConfig m_config = new DBConcatenateConfig();

    private final JRadioButton m_columnIntersectButton;

    private final JRadioButton m_columnUnionButton;

    private final JRadioButton m_rowUnionButton;

    private final JRadioButton m_rowUnionAllButton;

    /**
     * Constructor for DBConcatenateNodeDialog.
     */
    DBConcatenateNodeDialog() {
        final JPanel panel = new JPanel(new GridLayout(0, 1));

        final JPanel columnHandlingPanel = new JPanel(new GridLayout(0, 1));
        columnHandlingPanel.setBorder(BorderFactory.createTitledBorder("Column handling"));

        final ButtonGroup columnGroup = new ButtonGroup();
        m_columnIntersectButton = new JRadioButton("Use intersection of columns");
        m_columnUnionButton = new JRadioButton("Use union of columns");
        columnGroup.add(m_columnIntersectButton);
        columnGroup.add(m_columnUnionButton);

        final JPanel columnIntersectPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        columnIntersectPanel.add(m_columnIntersectButton);
        columnHandlingPanel.add(columnIntersectPanel);
        final JPanel columnUnionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        columnUnionPanel.add(m_columnUnionButton);
        columnHandlingPanel.add(columnUnionPanel);

        panel.add(columnHandlingPanel);

        final JPanel rowHandlingPanel = new JPanel(new GridLayout(0, 1));
        rowHandlingPanel.setBorder(BorderFactory.createTitledBorder("Row handling"));

        final ButtonGroup rowGroup = new ButtonGroup();
        m_rowUnionButton = new JRadioButton("Remove duplicate rows (Union)");
        m_rowUnionAllButton = new JRadioButton("Keep all rows (Union all)");
        rowGroup.add(m_rowUnionButton);
        rowGroup.add(m_rowUnionAllButton);

        final JPanel rowUnionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        rowUnionPanel.add(m_rowUnionButton);
        rowHandlingPanel.add(rowUnionPanel);
        final JPanel rowUnionAllPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        rowUnionAllPanel.add(m_rowUnionAllButton);
        rowHandlingPanel.add(rowUnionAllPanel);

        panel.add(rowHandlingPanel);

        addTab("Settings", panel);
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {

        try {
            m_config.loadSettingsInDialog(settings);
        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage());
        }

        if (m_config.getIntersectOfColumns().getBooleanValue()) {
            m_columnIntersectButton.doClick();
        } else {
            m_columnUnionButton.doClick();
        }

        final DBSession session = DBNodeDialogHelper
            .getDBSession(DBNodeDialogHelper.asDBDataPortObjectSpec(specs[0], false, false)).orElse(DBNodeDialogHelper
                .getDBSession(DBNodeDialogHelper.asDBDataPortObjectSpec(specs[1], true, false)).orElse(null));
        final SettingsModelBoolean unionOfRows = m_config.getUnionOfRows();
        boolean enable = unionOfRows.isEnabled();
        if (session != null) {
            //if we have the session use it to get he supported union methods otherwise use the settingsmodel status
            final DBMetadata metadata = session.getMetadata();
            enable = metadata.isSupportsUnion() && metadata.isSupportsUnionAll();
            if (!metadata.isSupportsUnion() && unionOfRows.getBooleanValue()) {
                unionOfRows.setBooleanValue(false);
            }
            if (!metadata.isSupportsUnionAll() && !unionOfRows.getBooleanValue()) {
                unionOfRows.setBooleanValue(true);
            }
        }

        //enable buttons to set the value
        m_rowUnionButton.setEnabled(true);
        m_rowUnionAllButton.setEnabled(true);
        if (unionOfRows.getBooleanValue()) {
            m_rowUnionButton.doClick();
        } else {
            m_rowUnionAllButton.doClick();
        }
        //set button status according to the supported methods
        m_rowUnionButton.setEnabled(enable);
        m_rowUnionAllButton.setEnabled(enable);
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        m_config.setIntersectOfColumns(m_columnIntersectButton.isSelected());
        m_config.setUnionOfRows(m_rowUnionButton.isSelected());
        m_config.saveSettingsTo(settings);
    }
}
