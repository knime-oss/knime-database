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

package org.knime.database.node.manipulation.filter.row;

import java.sql.SQLType;

import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

import org.knime.base.data.filter.row.dialog.component.DefaultRowFilterElementFactory;
import org.knime.base.data.filter.row.dialog.component.RowFilterComponent;
import org.knime.base.data.filter.row.dialog.component.RowFilterConfig;
import org.knime.base.data.filter.row.dialog.component.RowFilterElementFactory;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.DBDataObject;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.agent.rowfilter.panel.DBOperatorPanelParameters;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Database row filter dialog pane.
 *
 * @author Mor Kalla
 */
final class DBFilterRowNodeDialog extends NodeDialogPane {

    private final RowFilterConfig m_config =
        new RowFilterConfig(DBFilterRowNodeModel.CFG_CONDITIONS, DBFilterRowNodeModel.GROUP_TYPES);

    private final RowFilterElementFactory m_elementFactory = new DefaultRowFilterElementFactory();

    private final RowFilterComponent m_rowFilter = new RowFilterComponent(m_config, m_elementFactory);

    private DBType m_dbType;

    /**
     * Constructs a new {@link DBFilterRowNodeDialog} object.
     */
    DBFilterRowNodeDialog() {
        final JPanel panel = m_rowFilter.getPanel();
        panel.setBorder(new EmptyBorder(2, 2, 2, 2));
        super.addTab("Conditions", panel);
    }

    @Override
    public void onClose() {
        m_rowFilter.cancelEveryExecution();
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        final DBDataPortObjectSpec dbPortSpec = DBNodeDialogHelper.asDBDataPortObjectSpec(specs[0], true, false);
        final DBSession session = DBNodeDialogHelper.getDBSession(dbPortSpec, false);

        final DBDataObject dataObject = dbPortSpec.getData();
        final DataTableSpec tableSpec = dataObject.getKNIMETableSpec();
        final DataTypeMappingConfiguration<SQLType> externalToKnime;
        if (session != null) {
            final DBTypeMappingService<?, ?> mappingService =
                DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
            try {
                externalToKnime = dbPortSpec.getExternalToKnimeTypeMapping().resolve(mappingService,
                    DataTypeMappingDirection.EXTERNAL_TO_KNIME);
            } catch (final InvalidSettingsException exception) {
                throw new NotConfigurableException(exception.getMessage(), exception);
            }
        } else {
            externalToKnime = null;
        }
        try {
            m_dbType = DBTypeRegistry.getInstance()
                .getRegisteredDBType(settings.getString(DBFilterRowNodeModel.KEY_DB_TYPE)).orElse(null);

            final DBOperatorPanelParameters parameters =
                new DBOperatorPanelParameters(session, dataObject, externalToKnime);

            final DBOperatorRegistry operatorRegistry = DBOperatorRegistry.getInstance(m_dbType);

            m_rowFilter.loadSettingsFrom(settings, tableSpec, parameters, operatorRegistry);

        } catch (InvalidSettingsException e) {
            throw new NotConfigurableException(e.getMessage());
        }
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        settings.addString(DBFilterRowNodeModel.KEY_DB_TYPE, m_dbType.getId());
        m_rowFilter.saveSettingsTo(settings);
    }
}
