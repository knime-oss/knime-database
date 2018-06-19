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
 */
package org.knime.database.node.manipulation.binning.auto;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.util.binning.auto.AutoBinnerLearnSettings;
import org.knime.core.util.binning.auto.AutoBinnerSettingsPanel;
import org.knime.core.util.binning.auto.NumberFormatSettingsPanel;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 * Dialog class for database auto-binner node.
 *
 * @author Mor Kalla
 */
public class DBAutoBinnerNodeDialog extends NodeDialogPane {

    private final AutoBinnerLearnSettings m_settings = new AutoBinnerLearnSettings();

    private final AutoBinnerSettingsPanel m_autoBinnerSettingsPanel = new AutoBinnerSettingsPanel(false, m_settings);

    private final NumberFormatSettingsPanel m_numberFormatSettingsPanel = new NumberFormatSettingsPanel(m_settings);

    /**
     * Constructs a {@link DBAutoBinnerNodeDialog} object.
     */
    DBAutoBinnerNodeDialog() {
        addTab("Auto Binner Settings", m_autoBinnerSettingsPanel);
        addTab("Number Format Settings", m_numberFormatSettingsPanel);
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        final DBDataPortObjectSpec dbSpec = (DBDataPortObjectSpec)specs[0];
        final DataTableSpec spec = dbSpec == null ? null : dbSpec.getData().getKNIMETableSpec();
        if (spec != null) {
            m_autoBinnerSettingsPanel.loadSettingsFrom(settings, new PortObjectSpec[]{spec});
            m_numberFormatSettingsPanel.loadSettingsFrom(settings, new PortObjectSpec[]{spec});
        } else {
            throw new NotConfigurableException("Input data table specification is invalid.");
        }
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        m_autoBinnerSettingsPanel.saveSettingsTo(settings);
        m_numberFormatSettingsPanel.saveSettingsTo(settings);
    }

}
