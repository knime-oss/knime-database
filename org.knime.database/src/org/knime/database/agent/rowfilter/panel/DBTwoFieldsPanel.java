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

package org.knime.database.agent.rowfilter.panel;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import javax.swing.JButton;
import javax.swing.JPanel;

import org.knime.base.data.filter.row.dialog.OperatorPanel;
import org.knime.base.data.filter.row.dialog.OperatorPanelParameters;
import org.knime.base.data.filter.row.dialog.ValidationResult;
import org.knime.base.data.filter.row.dialog.ValidationResult.OperandError;
import org.knime.database.agent.rowfilter.panel.fetch.DBPanelPossibleValuesReader;
import org.knime.database.agent.rowfilter.panel.fetch.FetchPossibleValuesButton;

/**
 * Operator panel for database row filter with two fields.
 *
 * @author Viktor Buria
 */
public class DBTwoFieldsPanel extends JPanel implements OperatorPanel {

    private static final long serialVersionUID = -3921896691680007464L;

    private static final int COMBO_BOX_WIDTH = 180;

    private final DBComboBox m_firstComboBox;

    private final DBComboBox m_secondComboBox;

    private final FetchPossibleValuesButton m_fetchButton;

    private DBOperatorPanelParameters m_parameters;

    private Consumer<String[]> m_onChangeConsumer;

    /**
     * Constructs a {@link DBTwoFieldsPanel} object.
     */
    public DBTwoFieldsPanel() {

        final Runnable onChange = () -> m_onChangeConsumer.accept(getValues());

        m_firstComboBox = new DBComboBox(COMBO_BOX_WIDTH, onChange);
        add(m_firstComboBox);

        m_secondComboBox = new DBComboBox(COMBO_BOX_WIDTH, onChange);
        add(m_secondComboBox);

        m_fetchButton = new FetchPossibleValuesButton(
            exec ->  m_parameters.getPossibleValuesReader().orElseThrow(IllegalStateException::new).fetchPossibleValues(
                exec, m_parameters.getColumnSpec()));
        m_fetchButton.addValuesConsumer(m_firstComboBox::fillComboBox);
        m_fetchButton.addValuesConsumer(m_secondComboBox::fillComboBox);
        add(m_fetchButton.getButton());
    }

    @Override
    public void cancelEveryExecution() {
        m_fetchButton.cancel();
    }

    @Override
    public void init(final OperatorPanelParameters parameters) {
        if (parameters instanceof DBOperatorPanelParameters) {
            m_parameters = (DBOperatorPanelParameters)parameters;

            m_fetchButton.reset();

            final String[] values = m_parameters.getValues();

            m_firstComboBox.setValue(values == null || values.length == 0 ? "" : values[0]);
            m_secondComboBox.setValue(values == null || values.length < 2 ? "" : values[1]);

            final Optional<DBPanelPossibleValuesReader> readerOptional = m_parameters.getPossibleValuesReader();
            final JButton button = m_fetchButton.getButton();
            final List<String> possibleValues;
            if (readerOptional.isPresent()) {
                possibleValues = readerOptional.get().getFetchedValues(m_parameters.getColumnSpec());
                button.setEnabled(true);
            } else {
                possibleValues = Collections.<String>emptyList();
                button.setEnabled(false);
                button.setToolTipText("No connection available to fetch possible values");
            }

            m_firstComboBox.fillComboBox(possibleValues);
            m_secondComboBox.fillComboBox(possibleValues);
        } else {
            throw new IllegalArgumentException(
                "OperatorPanelParameters must be an instance of " + DBOperatorPanelParameters.class.getSimpleName());
        }
    }

    @Override
    public JPanel getPanel() {
        return this;
    }

    @Override
    public String[] getValues() {
        return new String[]{m_firstComboBox.getValue(), m_secondComboBox.getValue()};
    }

    @Override
    public void setOnValuesChanged(final Consumer<String[]> consumer) {
        m_onChangeConsumer = consumer;
    }

    @Override
    public void setValidationResult(final ValidationResult result) {
        final Map<Integer, List<OperandError>> errorsMap =
            result.getErrors().stream().collect(Collectors.groupingBy(OperandError::getIdx, Collectors.toList()));

        m_firstComboBox.setErrors(errorsMap.get(0));
        m_secondComboBox.setErrors(errorsMap.get(1));
    }

}
