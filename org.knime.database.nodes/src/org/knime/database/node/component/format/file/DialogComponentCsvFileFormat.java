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
package org.knime.database.node.component.format.file;

import static java.nio.charset.StandardCharsets.ISO_8859_1;
import static java.nio.charset.StandardCharsets.US_ASCII;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Objects.requireNonNull;
import static org.knime.base.node.io.csvwriter.FileWriterSettings.escapeString;
import static org.knime.base.node.io.csvwriter.FileWriterSettings.unescapeString;

import java.awt.Component;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.Spring;
import javax.swing.SpringLayout;
import javax.swing.SpringLayout.Constraints;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.node.io.csvwriter.FileWriterSettings;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NotConfigurableException;
import org.knime.core.node.defaultnodesettings.DialogComponent;
import org.knime.core.node.port.PortObjectSpec;

/**
 * Dialog component for specifying the format of a CSV file.
 *
 * @author Noemi Balassa
 */
public class DialogComponentCsvFileFormat extends DialogComponent {

    private static final Charset[] STANDARD_CHARSETS = {UTF_8, ISO_8859_1, US_ASCII};

    private final JComboBox<Charset> m_charset;

    private final JTextField m_columnSeparator = new JTextField(null, 3);

    private final JComboBox<FileWriterSettings.LineEnding> m_lineEnding =
        new JComboBox<>(FileWriterSettings.LineEnding.values());

    private final JTextField m_missingValue = new JTextField(null, 10);

    private final JTextField m_quote = new JTextField(null, 3);

    private final JTextField m_quoteReplacement = new JTextField(null, 5);

    /**
     * Constructs a {@link DialogComponentCsvFileFormat} object with the allowed character sets listed below.
     * <ul>
     * <li>{@linkplain StandardCharsets#UTF_8 UTF-8}</li>
     * <li>{@linkplain StandardCharsets#ISO_8859_1 ISO 8859-1}</li>
     * <li>{@linkplain StandardCharsets#US_ASCII ASCII}</li>
     * </ul>
     *
     * @param model the settings model of the dialog component.
     */
    public DialogComponentCsvFileFormat(final SettingsModelCsvFileFormat model) {
        super(model);
        m_charset = new JComboBox<>(STANDARD_CHARSETS);
        initialize();
    }

    /**
     * Constructs a {@link DialogComponentCsvFileFormat} object with the specified allowed character sets.
     *
     * @param model the settings model of the dialog component.
     * @param charsets the allowed character set options.
     * @throws IllegalArgumentException if {@code charsets} is {@linkplain List#isEmpty() empty}.
     * @throws NullPointerException if {@code charsets} or any of its elements is {@code null}.
     */
    public DialogComponentCsvFileFormat(final SettingsModelCsvFileFormat model, final List<Charset> charsets) {
        super(model);
        final int charsetCount = requireNonNull(charsets, "charsets").size();
        if (charsetCount == 0) {
            throw new IllegalArgumentException("charsets must not be empty.");
        }
        final Charset[] charsetArray = charsets.toArray(new Charset[0]);
        for (int i = 0; i < charsetCount; ++i) {
            if (charsetArray[i] == null) {
                throw new NullPointerException("charsets[" + i + ']');
            }
        }
        m_charset = new JComboBox<>(charsetArray);
        initialize();
    }

    @Override
    public void setToolTipText(final String text) {
        getComponentPanel().setToolTipText(text);
    }

    @Override
    protected void checkConfigurabilityBeforeLoad(final PortObjectSpec[] specs) throws NotConfigurableException {
    }

    @Override
    protected void setEnabledComponents(final boolean enabled) {
        m_charset.setEnabled(enabled);
        m_columnSeparator.setEnabled(enabled);
        m_lineEnding.setEnabled(enabled);
        m_missingValue.setEnabled(enabled);
        m_quote.setEnabled(enabled);
        m_quoteReplacement.setEnabled(enabled);
    }

    @Override
    protected void updateComponent() {
        final SettingsModelCsvFileFormat model = (SettingsModelCsvFileFormat)getModel();
        final FileWriterSettings settings = model.getFileWriterSettings();
        final String charsetName = settings.getCharacterEncoding();
        m_charset.setSelectedItem(StringUtils.isBlank(charsetName) ? UTF_8 : Charset.forName(charsetName));
        m_columnSeparator.setText(escapeString(settings.getColSeparator()));
        m_lineEnding.setSelectedItem(settings.getLineEndingMode());
        m_missingValue.setText(settings.getMissValuePattern());
        m_quote.setText(settings.getQuoteBegin());
        m_quoteReplacement.setText(settings.getQuoteReplacement());
        setEnabledComponents(model.isEnabled());
    }

    @Override
    protected void validateSettingsBeforeSave() throws InvalidSettingsException {
        updateModel();
    }

    private void arrangeComponents(final JPanel panel) {
        final SpringLayout layout = (SpringLayout)panel.getLayout();
        final Spring padding = Spring.constant(5);
        final Component[] components = panel.getComponents();
        final int componentCount = components.length;
        if (componentCount == 0 || componentCount % 2 != 0) {
            throw new IllegalStateException("Only pairs of components can be arranged.");
        }
        final Constraints firstComponentConstraints = layout.getConstraints(components[0]);
        Spring maximumHeight = firstComponentConstraints.getHeight();
        for (int i = 1; i < componentCount; ++i) {
            maximumHeight = Spring.max(maximumHeight, layout.getConstraints(components[i]).getHeight());
        }
        for (final Component component : components) {
            layout.getConstraints(component).setHeight(maximumHeight);
        }
        Spring maximumWidth =
            Spring.max(firstComponentConstraints.getWidth(), layout.getConstraints(components[1]).getWidth());
        for (int i = 2; i < componentCount;) {
            final Constraints labelConstraints = layout.getConstraints(components[i++]);
            final Constraints inputConstraints = layout.getConstraints(components[i++]);
            maximumWidth =
                Spring.max(Spring.max(maximumWidth, labelConstraints.getWidth()), inputConstraints.getWidth());
        }
        final Constraints panelConstraints = layout.getConstraints(panel);
        final Spring horizontalCenter = panelConstraints.getConstraint(SpringLayout.HORIZONTAL_CENTER);
        Constraints lastInputConstraints = null;
        Constraints lastLabelConstraints = null;
        for (int i = 0; i < componentCount;) {
            final Constraints labelConstraints = layout.getConstraints(components[i++]);
            final Constraints inputConstraints = layout.getConstraints(components[i++]);
            if (lastInputConstraints == null) {
                labelConstraints.setY(padding);
                inputConstraints.setY(padding);
            } else {
                assert lastLabelConstraints != null; // IDE hint.
                labelConstraints.setY(Spring.sum(lastLabelConstraints.getConstraint(SpringLayout.SOUTH), padding));
                inputConstraints.setY(Spring.sum(lastInputConstraints.getConstraint(SpringLayout.SOUTH), padding));
            }

            labelConstraints.setX(padding);
            inputConstraints.setConstraint(SpringLayout.WEST, Spring.sum(horizontalCenter, padding));
            lastLabelConstraints = labelConstraints;
            lastInputConstraints = inputConstraints;
        }
        final Spring southPadding = Spring.constant(5, 5, Integer.MAX_VALUE);
        panelConstraints.setConstraint(SpringLayout.SOUTH,
            Spring.sum(lastInputConstraints.getConstraint(SpringLayout.SOUTH), southPadding));
        final Spring totalHorizontalPadding = Spring.constant(15);
        panelConstraints.setConstraint(SpringLayout.WIDTH,
            Spring.sum(totalHorizontalPadding, Spring.sum(maximumWidth, maximumWidth)));
    }

    private void initialize() {
        // Layout
        final JPanel formPanel = new JPanel(new SpringLayout());
        formPanel.add(new JLabel("Column separator:"));
        formPanel.add(m_columnSeparator);
        formPanel.add(new JLabel("Missing value pattern:"));
        formPanel.add(m_missingValue);
        formPanel.add(new JLabel("Quote:"));
        formPanel.add(m_quote);
        formPanel.add(new JLabel("Quote replacement:"));
        formPanel.add(m_quoteReplacement);
        formPanel.add(new JLabel("Line ending:"));
        formPanel.add(m_lineEnding);
        formPanel.add(new JLabel("Character set:"));
        formPanel.add(m_charset);
        arrangeComponents(formPanel);
        getComponentPanel().add(formPanel);
        updateComponent();
    }

    private void updateModel() {
        final FileWriterSettings settings = ((SettingsModelCsvFileFormat)getModel()).getFileWriterSettings();
        settings.setCharacterEncoding(((Charset)m_charset.getSelectedItem()).name());
        settings.setColSeparator(unescapeString(m_columnSeparator.getText()));
        settings.setLineEndingMode((FileWriterSettings.LineEnding)m_lineEnding.getSelectedItem());
        settings.setMissValuePattern(m_missingValue.getText());
        final String quote = m_quote.getText();
        settings.setQuoteBegin(quote);
        settings.setQuoteEnd(quote);
        settings.setQuoteMode(FileWriterSettings.quoteMode.STRINGS);
        settings.setQuoteReplacement(m_quoteReplacement.getText());
        settings.setReplaceSeparatorInStrings(false);
        settings.setWriteColumnHeader(false);
        settings.setWriteRowID(false);
    }

}
