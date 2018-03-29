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
package org.knime.database.node.manipulation.sampling;

import static org.knime.database.node.util.PortSpecHelper.isClassNotEqual;

import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.border.EmptyBorder;

import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataValue;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponentBoolean;
import org.knime.core.node.defaultnodesettings.DialogComponentButtonGroup;
import org.knime.core.node.defaultnodesettings.DialogComponentColumnNameSelection;
import org.knime.core.node.defaultnodesettings.DialogComponentNumber;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.defaultnodesettings.SettingsModelDoubleBounded;
import org.knime.core.node.defaultnodesettings.SettingsModelIntegerBounded;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.node.manipulation.sampling.method.CountMethod;
import org.knime.database.node.manipulation.sampling.method.SamplingMethod;
import org.knime.database.port.DBDataPortObjectSpec;

/**
 * Dialog class for database sampling node.
 *
 * @author Mor Kalla
 */
final class DBSamplingNodeDialog extends NodeDialogPane {

    private DialogComponentButtonGroup m_countComp;

    private DialogComponentNumber m_absoluteComp;

    private DialogComponentNumber m_relativeComp;

    private DialogComponentButtonGroup m_samplingComp;

    private DialogComponentBoolean m_stratifiedComp;

    private DialogComponentColumnNameSelection m_columnComp;

    private final DBSamplingNodeConfig m_config = new DBSamplingNodeConfig();

    /**
     * Create query dialog.
     */
    @SuppressWarnings("unchecked")
    DBSamplingNodeDialog() {
        JPanel samplingPanel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();

        final SettingsModelString countMethod = m_config.getCountMethod();
        final SettingsModelIntegerBounded absoluteCount = m_config.getAbsoluteCount();
        final SettingsModelDoubleBounded relativeFraction = m_config.getRelativeFraction();
        final SettingsModelBoolean stratified = m_config.getStratified();
        final SettingsModelString classColumnName = m_config.getClassColumnName();

        m_countComp = new DialogComponentButtonGroup(countMethod, null, true, CountMethod.values());

        m_absoluteComp = new DialogComponentNumber(absoluteCount, "", 50, 10);
        m_relativeComp = new DialogComponentNumber(relativeFraction, "", 10, 10);

        m_samplingComp =
            new DialogComponentButtonGroup(m_config.getSamplingMethod(), null, true, SamplingMethod.values());
        m_stratifiedComp = new DialogComponentBoolean(stratified, "Stratified sampling");
        m_columnComp = new DialogComponentColumnNameSelection(classColumnName, null, 0, DataValue.class);

        countMethod.addChangeListener(e -> {
            boolean absolute = countMethod.getStringValue().equals(CountMethod.ABSOLUTE.name());
            absoluteCount.setEnabled(absolute);
            relativeFraction.setEnabled(!absolute);

        });
        stratified.addChangeListener(e -> classColumnName.setEnabled(m_stratifiedComp.isSelected()));

        c.gridx = 0;
        c.gridy = 0;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(2, 1, 2, 1);

        samplingPanel.add(m_countComp.getComponentPanel(), c);

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        rightPanel.setPreferredSize(new Dimension(150, m_countComp.getComponentPanel().getPreferredSize().height));
        m_absoluteComp.getComponentPanel().setBorder(new EmptyBorder(1, 0, -4, 0));
        rightPanel.add(m_absoluteComp.getComponentPanel());
        m_relativeComp.getComponentPanel().setBorder(new EmptyBorder(-3, 0, 0, 0));
        rightPanel.add(m_relativeComp.getComponentPanel());

        c.gridx++;
        samplingPanel.add(rightPanel, c);

        c.gridx = 0;
        c.gridy++;
        c.gridwidth = 2;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        samplingPanel.add(new JSeparator(), c);

        c.gridy++;
        c.gridwidth = 1;
        c.fill = GridBagConstraints.NONE;
        samplingPanel.add(m_samplingComp.getComponentPanel(), c);

        c.gridy++;
        samplingPanel.add(m_stratifiedComp.getComponentPanel(), c);

        c.gridx++;
        samplingPanel.add(m_columnComp.getComponentPanel(), c);

        super.addTab("Sampling Method", samplingPanel);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {

        if (isClassNotEqual(specs[0], DBDataPortObjectSpec.class)) {
            throw new NotConfigurableException("Wrong input port specifications");
        }

        DBDataPortObjectSpec dataPortObject = ((DBDataPortObjectSpec)specs[0]);
        final DataTableSpec[] dataSpec = new DataTableSpec[]{dataPortObject.getData().getKNIMETableSpec()};

        m_countComp.loadSettingsFrom(settings, dataSpec);
        m_absoluteComp.loadSettingsFrom(settings, dataSpec);
        m_relativeComp.loadSettingsFrom(settings, dataSpec);
        m_samplingComp.loadSettingsFrom(settings, dataSpec);
        m_stratifiedComp.loadSettingsFrom(settings, dataSpec);
        m_columnComp.loadSettingsFrom(settings, dataSpec);

        final boolean supportsRandom = dataPortObject.getDBSession().getAgent().getDialectParameters()
            .getAttributeValues().get(SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_RANDOM);

        if (!supportsRandom) {
            m_samplingComp.setToolTipText("Connected database does not support random sampling");
            m_config.getSamplingMethod().setStringValue(SamplingMethod.FIRST.getActionCommand());
        } else {
            m_samplingComp.setToolTipText(null);
        }
        m_config.getSamplingMethod().setEnabled(supportsRandom);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        m_countComp.saveSettingsTo(settings);
        m_absoluteComp.saveSettingsTo(settings);
        m_relativeComp.saveSettingsTo(settings);
        m_samplingComp.saveSettingsTo(settings);
        m_stratifiedComp.saveSettingsTo(settings);
        m_columnComp.saveSettingsTo(settings);
    }
}
