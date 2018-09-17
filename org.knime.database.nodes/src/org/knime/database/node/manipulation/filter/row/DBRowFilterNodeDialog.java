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
 * ---------------------------------------------------------------------
 *
 *
 * History
 *   Jun 11, 2018 (Mor Kalla)
 */
package org.knime.database.node.manipulation.filter.row;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JPanel;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.rowfilter.component.RowFilterComponent;
import org.knime.core.node.rowfilter.component.RowFilterConfig;
import org.knime.core.node.rowfilter.component.RowFilterElementFactory;
import org.knime.database.DBDataObject;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.agent.rowfilter.panel.DBOperatorPanelParameters;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.node.util.PortSpecHelper;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;

/**
 * Database row filter dialog pane.
 *
 * @author Mor Kalla
 */
final class DBRowFilterNodeDialog extends NodeDialogPane {

    private final RowFilterConfig m_config =
        new RowFilterConfig(DBRowFilterNodeModel.CFG_CONDITIONS, DBRowFilterNodeModel.GROUP_TYPES);

    private final RowFilterElementFactory m_elementFactory = new DBRowFilterElementFactory();

    private final RowFilterComponent m_rowFilter = new RowFilterComponent(m_config, m_elementFactory);

    private DBType m_dbType;

    /**
     * Constructs a new {@link DBRowFilterNodeDialog} object.
     */
    DBRowFilterNodeDialog() {
        final JPanel rootPanel = new JPanel();
        rootPanel.setLayout(new GridBagLayout());

        final GridBagConstraints gbc = new GridBagConstraints();

        gbc.fill = GridBagConstraints.BOTH;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(2, 2, 2, 2);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 1;
        gbc.gridheight = 1;
        gbc.weightx = 1;
        gbc.weighty = 1;
        rootPanel.add(m_rowFilter.getTreePanel(), gbc);

        gbc.gridx++;
        rootPanel.add(m_rowFilter.getEditorPanel(), gbc);

        super.addTab("Conditions", rootPanel);
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] ports)
        throws NotConfigurableException {

        if (PortSpecHelper.isClassNotEqual(ports[0], DBDataPortObjectSpec.class)) {
            throw new NotConfigurableException("Wrong input port specifications");
        }

        final DBDataPortObjectSpec dataPortObject = (DBDataPortObjectSpec)ports[0];
        DataTableSpec tableSpec = null;
        DBSession session = null;
        DBDataObject dataObject = null;
        if (dataPortObject != null) {
            tableSpec = dataPortObject.getData().getKNIMETableSpec();
            session = dataPortObject.getDBSession();
            dataObject = dataPortObject.getData();
        }
        try {
            m_dbType = DBTypeRegistry.getInstance()
                .getRegisteredDBType(settings.getString(DBRowFilterNodeModel.KEY_DB_TYPE)).orElse(null);

            final DBOperatorPanelParameters parameters = new DBOperatorPanelParameters(session, dataObject);

            final DBOperatorRegistry operatorRegistry = DBOperatorRegistry.getInstance(m_dbType);

            m_rowFilter.loadSettingsFrom(settings, tableSpec, parameters, operatorRegistry);

        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage());
        }
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        settings.addString(DBRowFilterNodeModel.KEY_DB_TYPE, m_dbType.getId());
        m_rowFilter.saveSettingsTo(settings);
    }
}
