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
package org.knime.database.node.io.load.component;

import static java.util.Collections.unmodifiableMap;
import static java.util.Objects.requireNonNull;
import static javax.swing.BorderFactory.createCompoundBorder;
import static javax.swing.BorderFactory.createEmptyBorder;
import static javax.swing.BorderFactory.createEtchedBorder;
import static javax.swing.BorderFactory.createTitledBorder;
import static org.apache.commons.lang3.StringUtils.isBlank;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import javax.swing.ButtonGroup;
import javax.swing.ButtonModel;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.border.Border;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponent;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.database.agent.loader.DBLoaderMode;
import org.knime.database.node.component.PreferredHeightPanel;

/**
 * Dialog component to choose one of the available database loader mode options.
 *
 * @author Noemi Balassa
 */
public class DialogComponentLoaderMode extends DialogComponent {

    private static final Border BORDER_ETCHED = createEtchedBorder();

    private static final Border BORDER_INSETS = createEmptyBorder(0, 0, 10, 10);

    private static final Insets INSETS_DESCRIPTION = new Insets(0, 5, 0, 0);

    private static final Insets INSETS_LABEL = new Insets(5, 5, 0, 0);

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DialogComponentLoaderMode.class);

    private final JRadioButton m_firstModeRadioButton;

    private final String m_label;

    private final ButtonGroup m_modeButtonGroup;

    private final Map<String, DBLoaderMode> m_modeIdToMode;

    private final Map<String, JRadioButton> m_modeIdToRadioButton;

    private final Consumer<DBLoaderMode> m_onModeSelection;

    /**
     * Constructs a {@link DialogComponentLoaderMode} object.
     *
     * @param model the string model for storing the ID of the selected mode.
     * @param label the label of the component to show in messages.
     * @param modes the ordered set of loader mode options to display.
     * @param onModeSelection optional method to be called when a loader mode is selected on the UI, or by default,
     *            without updating the model.
     * @throws IllegalArgumentException if {@code label} is <em>blank</em> or {@code modes} contains less than two
     *             elements.
     * @throws NullPointerException if {@code model}, {@code label}, {@code modes}, or any element of {@code modes} is
     *             {@code null}.
     */
    public DialogComponentLoaderMode(final SettingsModelString model, final String label, final Set<DBLoaderMode> modes,
        final Consumer<DBLoaderMode> onModeSelection) {
        super(model);
        if (isBlank(requireNonNull(label, "label"))) {
            throw new IllegalArgumentException("label must not be blank.");
        }
        m_label = label;
        if (requireNonNull(modes, "modes").size() < 2) {
            throw new IllegalArgumentException("modes must contain at least two elements.");
        }
        final JPanel componentPanel = getComponentPanel();
        componentPanel.setBorder(createCompoundBorder(createTitledBorder(BORDER_ETCHED, label), BORDER_INSETS));
        componentPanel.setLayout(new BorderLayout());
        final JPanel listPanel = new PreferredHeightPanel(new GridBagLayout());
        final ButtonGroup modeButtonGroup = new ButtonGroup();
        m_modeButtonGroup = modeButtonGroup;
        final Map<String, JRadioButton> modeIdToRadioButton = new HashMap<>(modes.size());
        final Map<String, DBLoaderMode> modeIdToMode = new HashMap<>(modes.size());
        m_onModeSelection = onModeSelection;
        final ActionListener actionListener = onModeSelection == null ? null : event -> {
            onModeSelection.accept(getMode(event.getActionCommand()));
        };
        int modeIndex = 0;
        final GridBagConstraints listConstraints = new GridBagConstraints();
        listConstraints.anchor = GridBagConstraints.WEST;
        listConstraints.fill = GridBagConstraints.HORIZONTAL;
        listConstraints.gridheight = 1;
        listConstraints.gridwidth = 1;
        listConstraints.gridx = 0;
        listConstraints.weightx = 1;
        listConstraints.weighty = 0;
        final GridBagConstraints itemConstraints = new GridBagConstraints();
        JRadioButton firstModeRadioButton = null;
        for (final DBLoaderMode mode : modes) {
            if (mode == null) {
                throw new NullPointerException("modes[" + modeIndex + ']');
            }
            final JPanel modePanel = new PreferredHeightPanel(new GridBagLayout());
            modeIdToMode.put(mode.getId(), mode);
            final JRadioButton modeRadioButton = new JRadioButton();
            if (firstModeRadioButton == null) {
                firstModeRadioButton = modeRadioButton;
            }
            final String modeId = mode.getId();
            modeRadioButton.setActionCommand(modeId);
            if (actionListener != null) {
                modeRadioButton.addActionListener(actionListener);
            }
            modeButtonGroup.add(modeRadioButton);
            modeIdToRadioButton.put(modeId, modeRadioButton);
            itemConstraints.anchor = GridBagConstraints.WEST;
            itemConstraints.fill = GridBagConstraints.NONE;
            itemConstraints.gridheight = 1;
            itemConstraints.gridwidth = 1;
            itemConstraints.gridx = 0;
            itemConstraints.gridy = 0;
            itemConstraints.insets = INSETS_LABEL;
            itemConstraints.weightx = 0;
            itemConstraints.weighty = 0;
            modePanel.add(modeRadioButton, itemConstraints);
            itemConstraints.fill = GridBagConstraints.HORIZONTAL;
            itemConstraints.gridheight = 1;
            itemConstraints.gridx = 1;
            itemConstraints.weightx = 1;
            final JLabel nameLabel = new JLabel(mode.getName());
            final Font labelFont = nameLabel.getFont();
            nameLabel.setFont(labelFont.deriveFont(labelFont.getStyle() | Font.BOLD));
            modePanel.add(nameLabel, itemConstraints);
            final String description = mode.getDescription();
            if (description != null) {
                itemConstraints.gridy = 1;
                itemConstraints.insets = INSETS_DESCRIPTION;
                itemConstraints.weighty = 1;
                modePanel.add(new JLabel(description), itemConstraints);
            }
            listConstraints.gridy = modeIndex++;
            listPanel.add(modePanel, listConstraints);
        }
        m_firstModeRadioButton = requireNonNull(firstModeRadioButton, "firstModeRadioButton");
        m_modeIdToMode = unmodifiableMap(modeIdToMode);
        m_modeIdToRadioButton = unmodifiableMap(modeIdToRadioButton);
        componentPanel.add(listPanel, BorderLayout.CENTER);
        updateComponent();
    }

    /**
     * Gets the label of this component.
     *
     * @return a non-blank string.
     */
    public String getLabel() {
        return m_label;
    }

    @Override
    public void setToolTipText(final String text) {
        for (final JRadioButton radioButton : m_modeIdToRadioButton.values()) {
            radioButton.setToolTipText(text);
        }
    }

    @Override
    protected void checkConfigurabilityBeforeLoad(final PortObjectSpec[] specs) throws NotConfigurableException {
    }

    @Override
    protected void setEnabledComponents(final boolean enabled) {
        for (final JRadioButton radioButton : m_modeIdToRadioButton.values()) {
            radioButton.setEnabled(enabled);
        }
    }

    @Override
    protected void updateComponent() {
        final SettingsModelString model = (SettingsModelString)getModel();
        final String modeId = model.getStringValue();
        final JRadioButton radioButton = m_modeIdToRadioButton.get(model.getStringValue());
        if (radioButton == null) {
            if (isBlank(modeId)) {
                // There is no setting; select the default.
                final JRadioButton firstModeRadioButton = m_firstModeRadioButton;
                firstModeRadioButton.setSelected(true);
                final Consumer<DBLoaderMode> onModeSelection = m_onModeSelection;
                if (onModeSelection != null) {
                    onModeSelection.accept(getMode(firstModeRadioButton.getActionCommand()));
                }
            } else {
                // Invalid setting; do not select anything to avoid confusion.
                m_modeButtonGroup.clearSelection();
            }
        } else {
            radioButton.setSelected(true);
        }
        setEnabledComponents(model.isEnabled());
    }

    @Override
    protected void validateSettingsBeforeSave() throws InvalidSettingsException {
        final ButtonModel selection = m_modeButtonGroup.getSelection();
        if (selection == null) {
            throw new InvalidSettingsException(m_label + " is required.");
        }
        ((SettingsModelString)getModel()).setStringValue(selection.getActionCommand());
    }

    /**
     * Gets the currently selected loader mode.
     *
     * @return a {@link DBLoaderMode} object or {@code null} if no mode is selected, or the currently loaded setting is
     *         not known to the component.
     */
    public DBLoaderMode getLoaderMode() {
        final ButtonModel selection = m_modeButtonGroup.getSelection();
        return selection == null ? null : getMode(selection.getActionCommand());
    }

    private DBLoaderMode getMode(final String modeId) {
        return m_modeIdToMode.get(modeId);
    }

}
