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
 * History
 *   Nov 3, 2025 (Paul Baernreuther): created
 */
package org.knime.database.node.manipulation.binner;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.util.binning.BinningSettings;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.array.ArrayWidget;
import org.knime.node.parameters.layout.After;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.layout.Section;
import org.knime.node.parameters.updates.Effect;
import org.knime.node.parameters.updates.Effect.EffectType;
import org.knime.node.parameters.updates.EffectPredicate;
import org.knime.node.parameters.updates.EffectPredicateProvider;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.widget.choices.ChoicesProvider;
import org.knime.node.parameters.widget.choices.ColumnChoicesProvider;
import org.knime.node.parameters.widget.choices.Label;
import org.knime.node.parameters.widget.choices.RadioButtonsWidget;
import org.knime.node.parameters.widget.choices.ValueSwitchWidget;
import org.knime.node.parameters.widget.choices.filter.ColumnFilter;
import org.knime.node.parameters.widget.choices.filter.TwinlistWidget;
import org.knime.node.parameters.widget.choices.util.ColumnSelectionUtil;
import org.knime.node.parameters.widget.number.NumberInputWidget;
import org.knime.node.parameters.widget.number.NumberInputWidgetValidation.MinValidation.IsPositiveIntegerValidation;
import org.knime.node.parameters.widget.text.TextInputWidget;
import org.knime.node.parameters.widget.text.TextInputWidgetValidation.PatternValidation.IsNotEmptyValidation;

class DBBinnerNodeParameters implements NodeParameters {

    DBBinnerNodeParameters() {
        // Default constructor
    }

    DBBinnerNodeParameters(final NodeParametersInput input) {
        input.getInPortSpec(0).ifPresent(nullSpec -> {
            try {
                final DBDataPortObjectSpec dbSpec = DBNodeModelHelper.asDBDataPortObjectSpec(nullSpec);
                final var tableSpec = dbSpec.getData().getKNIMETableSpec();
                m_selectedColumns =
                    new ColumnFilter(ColumnSelectionUtil.getDoubleColumns(tableSpec)).withIncludeUnknownColumns();
            } catch (final InvalidSettingsException e) {
                LOGGER.error("Could not get DB data object from port spec.", e);
            }
        });

    }

    @Section(title = "Binning")
    interface BinningSection {
    }

    @Section(title = "Output")
    @After(BinningSection.class)
    interface OutputSection {
    }

    @Section(title = "Number Format")
    @After(OutputSection.class)
    @Effect(predicate = BinNaming.ContainsDouble.class, type = EffectType.SHOW)
    interface NumberFormatSection {
    }

    static final NodeLogger LOGGER = NodeLogger.getLogger(DBBinnerNodeParameters.class);

    private static final String CUTOFF_DESC = """
            Specifies the exact value at which the bin boundary \
            should be placed.
            """;

    private static final String EXACT_MATCH_DESC = """
            Defines how to assign values that match a cutoff \
            exactly.
            """;

    @Layout(BinningSection.class)
    @Widget(title = "Columns to bin", description = """
            Select the numeric columns to apply binning to. Only the \
            selected columns will be transformed.
            """)
    @TwinlistWidget
    @ChoicesProvider(DBTableNumericColumnsProvider.class)
    ColumnFilter m_selectedColumns = new ColumnFilter().withIncludeUnknownColumns();

    static final class DBTableNumericColumnsProvider implements ColumnChoicesProvider {

        @Override
        public List<DataColumnSpec> columnChoices(final NodeParametersInput context) {
            final var inSpec = context.getInPortSpec(0);
            if (inSpec.isEmpty()) {
                return List.of();
            }
            try {
                final DBDataPortObjectSpec dbPortSpec = DBNodeModelHelper.asDBDataPortObjectSpec(inSpec.get());
                return ColumnSelectionUtil.getDoubleColumns(dbPortSpec.getData().getKNIMETableSpec());
            } catch (final InvalidSettingsException e) {
                LOGGER.error("Could not get DB data object from port spec.", e);
                return List.of();
            }
        }

    }

    @Layout(BinningSection.class)
    @Widget(title = "Binning type", description = "Select the method used to define bin intervals.")
    @RadioButtonsWidget
    @ValueReference(BinningType.Ref.class)
    BinningType m_binningType = BinningType.EQUAL_WIDTH;

    enum BinningType {
            @Label(value = BinningSettings.BinningMethod.EqualWidth.NAME_EQUAL_WIDTH,
                description = BinningSettings.BinningMethod.EqualWidth.DESC_EQUAL_WIDTH)
            EQUAL_WIDTH, //
            @Label(value = BinningSettings.BinningMethod.FixedBoundaries.NAME_CUSTOM_CUTOFFS,
                description = BinningSettings.BinningMethod.FixedBoundaries.DESC_CUSTOM_CUTOFFS)
            CUSTOM_CUTOFFS;

        interface Ref extends ParameterReference<BinningType> {
        }

        static final class IsEqualWidth implements EffectPredicateProvider {

            @Override
            public EffectPredicate init(final PredicateInitializer i) {
                return i.getEnum(Ref.class).isOneOf(EQUAL_WIDTH);
            }

        }

        static final class IsCustomCutoffs implements EffectPredicateProvider {

            @Override
            public EffectPredicate init(final PredicateInitializer i) {
                return i.getEnum(Ref.class).isOneOf(CUSTOM_CUTOFFS);
            }

        }

    }

    @Layout(BinningSection.class)
    @Widget(title = "Number of bins", description = """
            Specifies the number of bins to create. Used with Equal \
            width and Equal frequency binning.
            """)
    @NumberInputWidget(minValidation = IsPositiveIntegerValidation.class)
    @Effect(predicate = BinningType.IsEqualWidth.class, type = EffectType.SHOW)
    int m_numberOfBins = 20;

    @Layout(BinningSection.class)
    @Widget(title = "Custom cutoffs", description = """
            Specifies the exact value at which the bin boundary \
            should be placed.
            """) // this title and description aren't displayed in dialogue, only node desc
    @ArrayWidget(elementTitle = "Cutoff", addButtonText = "New cutoff", showSortButtons = true)
    @Effect(predicate = BinningType.IsCustomCutoffs.class, type = EffectType.SHOW)
    CustomCutoffs[] m_customCutoffs = new CustomCutoffs[]{ //
        new CustomCutoffs() //
    };

    static class CustomCutoffs implements NodeParameters {
        @Widget(title = "Cutoff", description = CUTOFF_DESC)
        @NumberInputWidget
        double m_cutoff;

        @Widget(title = "Exact match", description = EXACT_MATCH_DESC)
        @ValueSwitchWidget
        BinBoundaryExactMatchBehaviour m_matchType = BinBoundaryExactMatchBehaviour.TO_LOWER_BIN;

        CustomCutoffs() {
            // Default constructor
        }

        /**
         * Constructor used in tests.
         *
         * @param cutoff the cutoff value
         * @param matchType the exact match behaviour
         */
        CustomCutoffs(final double cutoff, final BinBoundaryExactMatchBehaviour matchType) {
            m_cutoff = cutoff;
            m_matchType = matchType;
        }

        enum BinBoundaryExactMatchBehaviour {
                @Label(value = BinningSettings.BinBoundary.BinBoundaryExactMatchBehaviour.NAME_TO_LOWER_BIN,
                    description = BinningSettings.BinBoundary.BinBoundaryExactMatchBehaviour.DESC_TO_LOWER_BIN)
                TO_LOWER_BIN(BinningSettings.BinBoundary.BinBoundaryExactMatchBehaviour.TO_LOWER_BIN), //
                @Label(value = BinningSettings.BinBoundary.BinBoundaryExactMatchBehaviour.NAME_TO_UPPER_BIN,
                    description = BinningSettings.BinBoundary.BinBoundaryExactMatchBehaviour.DESC_TO_UPPER_BIN)
                TO_UPPER_BIN(BinningSettings.BinBoundary.BinBoundaryExactMatchBehaviour.TO_UPPER_BIN);

            final BinningSettings.BinBoundary.BinBoundaryExactMatchBehaviour m_baseValue;

            BinBoundaryExactMatchBehaviour(final BinningSettings.BinBoundary.BinBoundaryExactMatchBehaviour value) {
                m_baseValue = value;
            }
        }
    }

    @Layout(BinningSection.class)
    @Widget(title = "Enforce integer cutoffs", description = """
            If enabled, bin boundaries will be rounded to the \
            nearest integer. Not available when using custom cutoffs.
            """)
    @Effect(predicate = BinningType.IsEqualWidth.class, type = EffectType.SHOW)
    boolean m_enforceIntegerCutoffs;

    @Layout(OutputSection.class)
    @Widget(title = "Bin names/values",
        description = "Selects how bins are labeled in the output. "
            + "Use a 'Number Format Manager' node to customize number formatting.")
    @RadioButtonsWidget
    @ValueReference(BinNaming.Ref.class)
    BinNaming m_binNames = BinNaming.NUMBERED;

    @Layout(OutputSection.class)
    @Widget(title = "Prefix", description = """
            Text to prepend to bin labels when using numbered \
            naming (e.g., Bin 1, Bin 2).
            """)
    @Effect(predicate = BinNaming.IsNumbered.class, type = EffectType.SHOW)
    String m_prefix = "Bin ";

    @Layout(OutputSection.class)
    @Widget(title = "Lower outlier value", description = "Label assigned to values below the fixed lower bound.")
    String m_lowerOutlierValue = "Lower outlier";

    @Layout(OutputSection.class)
    @Widget(title = "Upper outlier value", description = "Label assigned to values above the fixed upper bound.")
    String m_upperOutlierValue = "Upper outlier";

    @Layout(OutputSection.class)
    @Widget(title = "Output columns", description = """
            Whether to replace the original columns with the binned \
            columns, or to append the binned columns with new \
            names created by appending the specified suffix to \
            the original column names.
            """)
    @ValueSwitchWidget
    @ValueReference(ReplaceOrAppend.Ref.class)
    ReplaceOrAppend m_replaceOrAppend = ReplaceOrAppend.REPLACE;

    @Layout(OutputSection.class)
    @Widget(title = "Suffix",
        description = "Text appended to column names when new columns are created using the Append option.")
    @Effect(predicate = ReplaceOrAppend.IsAppend.class, type = EffectType.SHOW)
    @TextInputWidget(minLengthValidation = IsNotEmptyValidation.class)
    String m_suffix = " (Binned)";

    enum BinNaming {
            @Label(value = BinningSettings.BinNamingUtils.NAME_NUMBERED,
                description = BinningSettings.BinNamingUtils.DESC_NUMBERED)
            NUMBERED, //
            @Label(value = BinningSettings.BinNamingUtils.NAME_BORDERS,
                description = BinningSettings.BinNamingUtils.DESC_BORDERS)
            BORDERS, //
            @Label(value = BinningSettings.BinNamingUtils.NAME_MIDPOINTS,
                description = BinningSettings.BinNamingUtils.DESC_MIDPOINTS)
            MIDPOINTS;

        interface Ref extends ParameterReference<BinNaming> {
        }

        static final class ContainsDouble implements EffectPredicateProvider {

            @Override
            public EffectPredicate init(final PredicateInitializer i) {
                return i.getEnum(Ref.class).isOneOf(BORDERS, MIDPOINTS);
            }

        }

        static final class IsNumbered implements EffectPredicateProvider {

            @Override
            public EffectPredicate init(final PredicateInitializer i) {
                return i.getEnum(Ref.class).isOneOf(NUMBERED);
            }

        }
    }

    enum ReplaceOrAppend {
            @Label(value = "Replace", description = "Replaces the original column with the binned result.")
            REPLACE, //
            @Label(value = "Append with suffix", description = "Adds a new column with the binned values.")
            APPEND;

        static final class Ref implements ParameterReference<ReplaceOrAppend> {
        }

        static final class IsAppend implements EffectPredicateProvider {

            @Override
            public EffectPredicate init(final PredicateInitializer i) {
                return i //
                    .getEnum(Ref.class) //
                    .isOneOf(ReplaceOrAppend.APPEND);
            }
        }
    }

    @Widget(title = "Number formatting", description = """
            Determine which number format should be applied if bin naming is either 'Borders' or 'Midpoints'. \
            Choose <i>Advanced</i> to customize the number format using additional settings. \
            """)
    @Effect(predicate = BinNaming.ContainsDouble.class, type = EffectType.SHOW)
    @ValueSwitchWidget
    @Layout(NumberFormatSection.class)
    @ValueReference(NumberFormattingMode.Ref.class)
    NumberFormattingMode m_numberFormattingMode = NumberFormattingMode.DEFAULT;

    enum NumberFormattingMode {
            @Label("Default")
            DEFAULT, //
            @Label("Advanced")
            ADVANCED;

        static final class Ref implements ParameterReference<NumberFormattingMode> {
        }

        static final class IsAdvanced implements EffectPredicateProvider {

            @Override
            public EffectPredicate init(final PredicateInitializer i) {
                return i //
                    .getEnum(Ref.class) //
                    .isOneOf(ADVANCED);
            }
        }
    }

    static final class BinNamingContainsNumberAndNumberFormattingModeIsAdvanced implements EffectPredicateProvider {

        @Override
        public EffectPredicate init(final PredicateInitializer i) {
            return and(i.getPredicate(BinNaming.ContainsDouble.class),
                i.getPredicate(NumberFormattingMode.IsAdvanced.class));
        }

    }

    @Layout(NumberFormatSection.class)
    @Effect(predicate = BinNamingContainsNumberAndNumberFormattingModeIsAdvanced.class, type = EffectType.SHOW)
    NumberFormatParameters m_numberFormatParameters = new NumberFormatParameters();

    @Override
    public void validate() throws InvalidSettingsException {
        if (m_binningType == BinningType.CUSTOM_CUTOFFS && m_customCutoffs.length < 2) {
            throw new InvalidSettingsException("At least two custom cutoffs are required.");
        } else if (m_binningType == BinningType.EQUAL_WIDTH && m_numberOfBins < 1) {
            throw new InvalidSettingsException("Number of bins must be at least 1 for equal width binning.");
        }

        // check that quantiles or cutoffs are sorted (if applicable)
        if (m_binningType == BinningType.CUSTOM_CUTOFFS) {
            var isSorted = isInStrictOrder(Arrays.asList(m_customCutoffs), Comparator.comparingDouble(c -> c.m_cutoff));
            if (!isSorted) {
                throw new InvalidSettingsException("Custom cutoffs must be sorted in ascending order.");
            }
        }

        if (m_replaceOrAppend == ReplaceOrAppend.APPEND && m_suffix.isBlank()) {
            throw new InvalidSettingsException("Suffix must not be empty when appending columns.");
        }
    }

    static <T> boolean isInStrictOrder(final List<T> list, final Comparator<? super T> comparator) {
        for (int i = 1; i < list.size(); i++) {
            if (comparator.compare(list.get(i - 1), list.get(i)) >= 0) {
                return false;
            }
        }
        return true;
    }

}
