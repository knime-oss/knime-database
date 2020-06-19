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

import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.JTextField;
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
import org.knime.core.node.defaultnodesettings.DialogComponentString;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.defaultnodesettings.SettingsModelDoubleBounded;
import org.knime.core.node.defaultnodesettings.SettingsModelIntegerBounded;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.agent.sampling.impl.DefaultDBSampling;
import org.knime.database.node.manipulation.sampling.method.CountMethod;
import org.knime.database.node.manipulation.sampling.method.SamplingMethod;
import org.knime.database.node.util.DBNodeDialogHelper;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;

/**
 * Dialog class for database sampling node.
 *
 * @author Mor Kalla
 */
public final class DBSampleNodeDialog extends NodeDialogPane {

    private static final int IDX_TEXT_FIELD = 1;

    private DialogComponentButtonGroup m_countComp;

    private DialogComponentNumber m_absoluteComp;

    private DialogComponentNumber m_relativeComp;

    private DialogComponentButtonGroup m_samplingComp;

    private DialogComponentColumnNameSelection m_columnComp;

    private DialogComponentBoolean m_useSeedComp;

    private DialogComponentString m_seedValueComp;

    private boolean m_supportsRandomSeed;

    /**
     * Constructs a {@link DBSampleNodeDialog}.
     */
    @SuppressWarnings("unchecked")
    public DBSampleNodeDialog() {
        final JPanel samplingPanel = new JPanel(new GridBagLayout());
        final GridBagConstraints c = new GridBagConstraints();

        final DBSampleNodeConfig config = new DBSampleNodeConfig();
        final SettingsModelString countMethod = config.getCountMethod();
        final SettingsModelString samplingMethod = config.getSamplingMethod();
        final SettingsModelIntegerBounded absoluteCount = config.getAbsoluteCount();
        final SettingsModelDoubleBounded relativeFraction = config.getRelativeFraction();
        final SettingsModelString classColumnName = config.getClassColumnName();
        final SettingsModelBoolean useSeed = config.getUseSeed();
        final SettingsModelString seedValue = config.getSeedValue();

        m_countComp = new DialogComponentButtonGroup(countMethod, null, true, CountMethod.values());

        m_absoluteComp = new DialogComponentNumber(absoluteCount, "", 50, 10);
        m_relativeComp = new DialogComponentNumber(relativeFraction, "", 10, 10);

        m_samplingComp = new DialogComponentButtonGroup(samplingMethod, null, true, SamplingMethod.values());
        m_columnComp = new DialogComponentColumnNameSelection(classColumnName, null, 0, DataValue.class);

        m_useSeedComp = new DialogComponentBoolean(useSeed, "Use random seed");

        m_seedValueComp = new DialogComponentString(seedValue, "");
        ((JTextField)m_seedValueComp.getComponentPanel().getComponent(IDX_TEXT_FIELD)).setColumns(14);

        countMethod.addChangeListener(e -> {
            ensurePanelState();
        });

        samplingMethod.addChangeListener(e -> {

            final SamplingMethod selectedMethod = SamplingMethod.getMethod(samplingMethod.getStringValue());

            classColumnName.setEnabled(SamplingMethod.STRATIFIED == selectedMethod);

            if (m_supportsRandomSeed) {
                final boolean isRandom = isRandom(selectedMethod);
                useSeed.setEnabled(isRandom);
                seedValue.setEnabled(isRandom && useSeed.getBooleanValue());
            }

        });

        useSeed.addChangeListener(e -> {
            seedValue.setEnabled(useSeed.getBooleanValue());
        });

        c.gridx = 0;
        c.gridy = 0;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(2, 1, 2, 1);

        samplingPanel.add(m_countComp.getComponentPanel(), c);

        final JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        rightPanel.setPreferredSize(new Dimension(165, m_countComp.getComponentPanel().getPreferredSize().height));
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

        m_columnComp.getComponentPanel().setBorder(new EmptyBorder(45, 0, 0, 0));

        c.gridx++;
        samplingPanel.add(m_columnComp.getComponentPanel(), c);
        c.gridy++;
        c.gridx--;
        samplingPanel.add(m_useSeedComp.getComponentPanel(), c);

        c.gridx++;
        samplingPanel.add(m_seedValueComp.getComponentPanel(), c);
        super.addTab("Sampling Method", samplingPanel);

    }

    private void ensurePanelState() {
        final boolean absolute =
            ((SettingsModelString)m_countComp.getModel()).getStringValue().equals(CountMethod.ABSOLUTE.name());
        m_absoluteComp.getModel().setEnabled(absolute);
        m_relativeComp.getModel().setEnabled(!absolute);
    }

    private static boolean isRandom(final SamplingMethod selectedMethod) {
        return SamplingMethod.STRATIFIED == selectedMethod || SamplingMethod.RANDOM == selectedMethod;
    }

    @Override
    protected void loadSettingsFrom(final NodeSettingsRO settings, final PortObjectSpec[] specs)
        throws NotConfigurableException {
        final DBDataPortObjectSpec dbPortSpec = DBNodeDialogHelper.asDBDataPortObjectSpec(specs[0], true, false);
        final DBSession session = DBNodeDialogHelper.getDBSession(dbPortSpec).orElse(null);

        final DataTableSpec[] tableSpec = new DataTableSpec[]{dbPortSpec.getData().getKNIMETableSpec()};

        m_countComp.loadSettingsFrom(settings, tableSpec);
        m_absoluteComp.loadSettingsFrom(settings, tableSpec);
        m_relativeComp.loadSettingsFrom(settings, tableSpec);
        m_samplingComp.loadSettingsFrom(settings, tableSpec);
        m_columnComp.loadSettingsFrom(settings, tableSpec);
        m_useSeedComp.loadSettingsFrom(settings, tableSpec);
        m_seedValueComp.loadSettingsFrom(settings, tableSpec);

        final SettingsModelString samplingModel = (SettingsModelString)m_samplingComp.getModel();
        final boolean supportsRandom;
        final boolean supportsRandomSeed;
        if (session != null) {
            supportsRandom = session.getAttributeValues().get(DefaultDBSampling.ATTRIBUTE_CAPABILITY_RANDOM);
            supportsRandomSeed = session.getAttributeValues().get(DefaultDBSampling.ATTRIBUTE_CAPABILITY_RANDOM_SEED);
        } else {
            supportsRandom = false;
            supportsRandomSeed = false;
        }
        if (!supportsRandom) {
            final String msg;
            if (session != null) {
                msg = "Connected database does not support random sampling";
                samplingModel.setStringValue(SamplingMethod.FIRST.getActionCommand());
            } else {
                msg = "No connection available to determing random sampling support";
            }
            m_samplingComp.setToolTipText(msg);
        } else {
            m_samplingComp.setToolTipText(null);
        }
        samplingModel.setEnabled(supportsRandom);

        m_supportsRandomSeed = supportsRandomSeed;

        final SettingsModelBoolean useSeed = (SettingsModelBoolean)m_useSeedComp.getModel();
        final SettingsModelString seedValue = (SettingsModelString)m_seedValueComp.getModel();

        if (!m_supportsRandomSeed) {
            final String msg;
            if (session != null) {
                msg = "Connected database does not support random seed sampling";
                useSeed.setBooleanValue(false);
            } else {
                msg = "No connection available to determing random seed support";
            }
            m_useSeedComp.setToolTipText(msg);
            m_seedValueComp.setToolTipText(msg);
        } else {
            m_useSeedComp.setToolTipText(null);
            m_seedValueComp.setToolTipText(null);
        }

        final SamplingMethod selectedMethod = SamplingMethod.getMethod(samplingModel.getStringValue());

        useSeed.setEnabled(m_supportsRandomSeed && isRandom(selectedMethod));
        seedValue.setEnabled(m_supportsRandomSeed && useSeed.getBooleanValue());

        ensurePanelState();
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) throws InvalidSettingsException {
        m_countComp.saveSettingsTo(settings);
        m_absoluteComp.saveSettingsTo(settings);
        m_relativeComp.saveSettingsTo(settings);
        m_samplingComp.saveSettingsTo(settings);
        m_columnComp.saveSettingsTo(settings);
        m_useSeedComp.saveSettingsTo(settings);
        m_seedValueComp.saveSettingsTo(settings);
    }
}
