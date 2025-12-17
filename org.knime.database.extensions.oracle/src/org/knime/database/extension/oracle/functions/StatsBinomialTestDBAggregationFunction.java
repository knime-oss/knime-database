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
 */

package org.knime.database.extension.oracle.functions;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.knime.base.data.aggregation.AggregationOperatorParameters;
import org.knime.core.data.DataType;
import org.knime.core.data.DataValue;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.webui.node.dialog.defaultdialog.internal.widget.PersistWithin.PersistEmbedded;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification.Modifier;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification.WidgetGroupModifier;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.function.aggregation.DBAggregationFunctionFactory;
import org.knime.database.function.aggregation.impl.functions.parameter.AbstractStringNumberSelectFunctionDBAggregationFunction;
import org.knime.database.function.aggregation.impl.functions.parameter.NumberParameterDBFunctionParameters;
import org.knime.database.function.aggregation.impl.functions.parameter.ParameterSelectionDBFunctionParameters;
import org.knime.database.function.aggregation.impl.functions.parameter.StringParameterDBFunctionParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.widget.choices.StringChoice;
import org.knime.node.parameters.widget.choices.StringChoicesProvider;

/**
 * STATS_BINOMIAL_TEST aggregation function.
 *
 * @author Ole Ostergaard, KNIME.com
 */
public final class StatsBinomialTestDBAggregationFunction
    extends AbstractStringNumberSelectFunctionDBAggregationFunction {

    private static final String ID = "STATS_BINOMIAL_TEST";

    private enum ReturnValue {
            TWO_SIDED_PROB("Two-sided: Observed proportion or more extreme"),
            EXACT_PROB("Exact: Observed proportion exactly"),
            ONE_SIDED_PROB_OR_MORE("One-sided (>=): Observed proportion or larger"),
            ONE_SIDED_PROB_OR_LESS("One-sided (<=): Observed proportion or smaller");

        private final String m_label;

        ReturnValue(final String label) {
            m_label = label;
        }
    }

    private static final String DEFAULT = ReturnValue.TWO_SIDED_PROB.name();

    private static final List<String> RETURN_VALUES = Arrays.stream(ReturnValue.values()) //
            .map(ReturnValue::name).toList();

    /** Factory for parent class. */
    public static final class Factory implements DBAggregationFunctionFactory {
        @Override
        public String getId() {
            return ID;
        }

        @Override
        public DBAggregationFunction createInstance() {
            return new StatsBinomialTestDBAggregationFunction();
        }

    }

    /**
     * Constructor.
     */
    private StatsBinomialTestDBAggregationFunction() {
        super("Value for which the proportion is expected to be: ", "", "Proportion to test against: ", 0, 1, 0,
            "Return Value: ", DEFAULT, RETURN_VALUES);
    }

    @SuppressWarnings("restriction") // webui
    static final class ParametersModification implements Modifier {

        @Override
        public void modify(final WidgetGroupModifier group) {
            new StringParameterDBFunctionParameters.StringParameterModifier(
                "Value for which the proportion is expected to be",
                "Specify the value for which the proportion is expected to be").modify(group);
            new NumberParameterDBFunctionParameters.NumberParameterModifier(
                "Proportion to test against",
                "Specify the proportion to test against (between 0 and 1)").modify(group);
            new ParameterSelectionDBFunctionParameters.ParameterModifier("Return value",
                "Specify the return value for the test.", //
                ReturnValuesChoicesProvider.class).modify(group);
        }

    }

    static final class ReturnValuesChoicesProvider implements StringChoicesProvider {

        @Override
        public List<StringChoice> computeState(final NodeParametersInput context) {
            return Arrays.stream(ReturnValue.values()) //
                .map(rv -> new StringChoice(rv.name(), rv.m_label)) //
                .toList();
        }
    }

    @SuppressWarnings("restriction") // webui
    @Modification(ParametersModification.class)
    static final class StatsBinomialTestParameters implements AggregationOperatorParameters {

        @PersistEmbedded
        StringParameterDBFunctionParameters m_stringParameter = new StringParameterDBFunctionParameters("");

        @PersistEmbedded
        NumberParameterDBFunctionParameters m_numberParameter = new NumberParameterDBFunctionParameters(0.0);

        @PersistEmbedded
        ParameterSelectionDBFunctionParameters m_parameter = new ParameterSelectionDBFunctionParameters(DEFAULT);
    }

    @Override
    public Class<? extends AggregationOperatorParameters> getParametersClass() {
        return StatsBinomialTestParameters.class;
    }

    @Override
    public DataType getType(final DataType originalType) {
        return DoubleCell.TYPE;
    }

    @Override
    public String getLabel() {
        return getId();
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getColumnName() {
        String function = getSelectedFunction();
        if (function.contains("MORE")) {
            function = "ONE_MORE";
        } else if (function.contains("LESS")) {
            function = "ONE_LESS";
        } else {
            function = function.substring(0, 5);
        }

        return "BINOM" + "_" + getStringParameter() + "_" + getNumberParameter().toString() + "_" + function;
    }

    @Override
    public boolean isCompatible(final DataType type) {
        return type.isCompatible(DataValue.class);
    }

    /**
     * Returns the description for the return value parameters.
     *
     * @return Description for return value parameters
     */
    public static String getReturnDescription() {
        return Arrays.stream(ReturnValue.values()) //
                .map(rv -> rv.name() + ": " + rv.m_label).collect(Collectors.joining(", ", "(", ")"));
    }

    @Override
    public String getDescription() {
        return "This an exact probability test used for dichotomous variables, "
            + "where only two possible values exist. "
            + "It tests the difference between a sample proportion and a given proportion. " + getReturnDescription();
    }
}
