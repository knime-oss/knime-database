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
 *   17 Dec 2025 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */

package org.knime.database.node.manipulation.groupby.common;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.knime.base.data.aggregation.AggregationOperatorParameters;
import org.knime.base.data.aggregation.parameters.AggregationFunctionParametersProvider.AggregationMethodRef;
import org.knime.base.data.aggregation.parameters.AggregationSpec;
import org.knime.base.data.aggregation.parameters.DefaultAggregationMethodProvider;
import org.knime.base.data.aggregation.parameters.HasOperatorParameters;
import org.knime.base.node.preproc.groupby.common.ColumnAggregatorElement.ColumnAggregatorElementModifier;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.util.ClassUtils;
import org.knime.core.webui.node.dialog.defaultdialog.internal.dynamic.DynamicParameters;
import org.knime.core.webui.node.dialog.defaultdialog.internal.persistence.PersistArrayElement;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification.WidgetGroupModifier;
import org.knime.database.function.aggregation.DBAggregationFunction;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.layout.SubParameters;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.ValueProvider;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.widget.choices.ChoicesProvider;
import org.knime.node.parameters.widget.choices.ColumnChoicesProvider;
import org.knime.node.parameters.widget.choices.StringChoice;
import org.knime.node.parameters.widget.choices.StringChoicesProvider;
import org.knime.node.parameters.widget.choices.TypedStringChoice;

/**
 * Aggregation operators for manually selected columns.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
public class ManualAggregatorElement implements NodeParameters {

    static final class ColumnRef implements ParameterReference<String>, Modification.Reference {
    }

    @Widget(title = "Column", description = "The column to aggregate")
    @PersistArrayElement(ManualAggregatorsArrayPersistor.ColumnNamePersistor.class)
    @ValueReference(ColumnRef.class)
    @Modification.WidgetReference(ColumnRef.class)
    String m_columnName;

    private static final class ColumnTypeRef implements ParameterReference<DataType> {
    }

    /**
     * Not exposed in UI, but we need this for saving aggregation operators to the settings in the legacy persistor.
     */
    @PersistArrayElement(ManualAggregatorsArrayPersistor.ColumnTypePersistor.class)
    @ValueProvider(ColumnTypeProvider.class)
    @ValueReference(ColumnTypeRef.class)
    DataType m_columnType;

    private static final class ColumnAggregationMethodRef implements AggregationMethodRef {
    }

    @Widget(title = "Aggregation", description = "The aggregation method to use")
    @SubParameters(subLayoutRoot = ColumnAggregationOperatorParametersRef.class,
        showSubParametersProvider = HasColumnOperatorParameters.class)
    @ValueReference(ColumnAggregationMethodRef.class)
    @ChoicesProvider(AggregationMethodChoices.class)
    @ValueProvider(DefaultMethodProvider.class)
    @PersistArrayElement(ManualAggregatorsArrayPersistor.AggregationMethodPersistor.class)
    String m_aggregationMethod;

    private static final class ColumnAggregationOperatorParametersRef
        implements ParameterReference<AggregationOperatorParameters> {
    }

    @ValueProvider(ColumnAggregationParametersOnLoadTransformer.class)
    @DynamicParameters(value = ColumnAggregationOperatorParametersProvider.class,
        widgetAppearingInNodeDescription = @Widget(title = "Operator settings", description = """
                Additional parameters for the selected aggregation method.
                Most aggregation methods do not have additional parameters.
                """))
    @ValueReference(ColumnAggregationOperatorParametersRef.class)
    @Layout(ColumnAggregationOperatorParametersRef.class)
    @PersistArrayElement(ManualAggregatorsArrayPersistor.OperatorParametersPersistor.class)
    AggregationOperatorParameters m_parameters;

    ManualAggregatorElement() {
        // needed by framework
    }

    ManualAggregatorElement(final NodeParametersInput in) {
        // auto-select first column if available
        m_columnName = in.getInPortSpec(0) //
            .flatMap((final PortObjectSpec spec) -> ClassUtils.castOptional(DBDataPortObjectSpec.class, spec)) //
            .flatMap(dbSpec -> dbSpec.getData().getKNIMETableSpec().stream() //
                .findFirst().map(DataColumnSpec::getName))
            .orElse(null);
    }

    ManualAggregatorElement(final String columnName) {
        m_columnName = columnName;
    }

    /* ===== Providers ===== */

    private static final class OptionalSelectedColumnTypeProvider implements StateProvider<Optional<DataType>> {

        private Supplier<String> m_columnNameSupplier;

        @Override
        public void init(final StateProviderInitializer init) {
            m_columnNameSupplier = init.computeFromValueSupplier(ColumnRef.class);
        }

        @Override
        public Optional<DataType> computeState(final NodeParametersInput input) {
            final var selectedName = m_columnNameSupplier.get();
            return input.getInPortSpec(0).flatMap(spec -> ClassUtils.castOptional(DBDataPortObjectSpec.class, spec))
                .map(dbSpec -> dbSpec.getData().getKNIMETableSpec()) //
                .map(dts -> dts.getColumnSpec(selectedName)) // handles `null` selectedName
                .map(DataColumnSpec::getType);
        }
    }

    private static final class ColumnTypeProvider implements StateProvider<DataType> {

        private Supplier<Optional<DataType>> m_optionalColumnTypeSupplier;

        @Override
        public void init(final StateProviderInitializer init) {
            m_optionalColumnTypeSupplier = init.computeFromProvidedState(OptionalSelectedColumnTypeProvider.class);
        }

        @Override
        public DataType computeState(final NodeParametersInput input) throws StateComputationFailureException {
            return m_optionalColumnTypeSupplier.get().orElseThrow(StateComputationFailureException::new);
        }
    }

    private static final class AggregationMethodChoices implements StringChoicesProvider {

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeAfterOpenDialog();
        }

        @Override
        public List<StringChoice> computeState(final NodeParametersInput parametersInput) {
            // utility only available if the input spec is available (i.e. DB session)
            return parametersInput.getInPortSpec(0) //
                .flatMap(DBAggregationFunctionsUtility::fromPortObjectSpec) //
                .map(util -> util.getFunctions(true)).orElse(Stream.empty()) //
                .map(agg -> new StringChoice(agg.getId(), agg.getLabel())) //
                .toList();
        }

    }

    private static final class DefaultMethodProvider
        extends DefaultAggregationMethodProvider<DBAggregationFunction, DBAggregationFunctionsUtility> {

        @Override
        protected Class<? extends AggregationMethodRef> getMethodSelfProvider() {
            return ColumnAggregationMethodRef.class;
        }

        @Override
        protected Class<? extends ParameterReference<DataType>> getTypeProvider() {
            return ColumnTypeRef.class;
        }

        @Override
        protected Optional<DBAggregationFunctionsUtility> getUtility(final PortObjectSpec spec) {
            return DBAggregationFunctionsUtility.fromPortObjectSpec(spec);
        }

    }

    private static final class HasColumnOperatorParameters extends HasOperatorParameters {

        @Override
        protected Class<? extends AggregationMethodRef> getAggregationMethodRefClass() {
            return ColumnAggregationMethodRef.class;
        }

        @Override
        protected Optional<AggregationSpec> lookupFunctionById(final PortObjectSpec spec, final String id) {
            final var util = DBAggregationFunctionsUtility.fromPortObjectSpec(spec) //
                .orElseGet(DBAggregationFunctionsUtility::empty);
            return util.lookupFunctionById(id).map(util::mapToSpec);
        }
    }

    private static final class ColumnAggregationOperatorParametersProvider
        extends DBAggregationFunctionParametersProvider {

        @Override
        protected Class<? extends ParameterReference<AggregationOperatorParameters>> getParameterRefClass() {
            return ColumnAggregationOperatorParametersRef.class;
        }

        @Override
        protected Class<? extends AggregationMethodRef> getMethodParameterRefClass() {
            return ColumnAggregationMethodRef.class;
        }
    }

    static final class ColumnAggregationParametersOnLoadTransformer
        extends DBAggregationParametersOnLoadTransformer {

        @Override
        protected Class<? extends ParameterReference<? extends AggregationOperatorParameters>> getParameterRefClass() {
            return ColumnAggregationOperatorParametersRef.class;
        }

        @Override
        protected Class<? extends AggregationMethodRef> getMethodParameterRefClass() {
            return ColumnAggregationMethodRef.class;
        }
    }

    /**
     * To be attached to the array layout of the aggregation columns to provide a default element from the available
     * choices.
     */
    public abstract static class DefaultManualAggregatorElementProvider
        implements StateProvider<ManualAggregatorElement> {

        private Class<? extends ColumnChoicesProvider> m_aggregationColumnChoicesProviderClass;

        /**
         * Constructor.
         *
         * @param aggregationColumnChoicesProviderClass the same class that is used for the column choices one the
         *            selected column field (note that this can be changed via a the
         *            {@link ColumnAggregatorElementModifier}.
         */
        protected DefaultManualAggregatorElementProvider(
            final Class<? extends ColumnChoicesProvider> aggregationColumnChoicesProviderClass) {
            m_aggregationColumnChoicesProviderClass = aggregationColumnChoicesProviderClass;
        }

        private Supplier<List<TypedStringChoice>> m_aggregationColumnChoicesSupplier;

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeAfterOpenDialog();
            m_aggregationColumnChoicesSupplier =
                initializer.computeFromProvidedState(m_aggregationColumnChoicesProviderClass);
        }

        @Override
        public ManualAggregatorElement computeState(final NodeParametersInput parametersInput)
            throws StateComputationFailureException {
            final var choices = m_aggregationColumnChoicesSupplier.get();
            if (choices.isEmpty()) {
                return new ManualAggregatorElement();
            }
            return new ManualAggregatorElement(choices.get(0).id());
        }

    }

    /**
     * Use this modifier on the column aggregator element field to change the column choices provider used for the
     * selected column field.
     */
    public abstract static class SelectedColumnModifier implements Modification.Modifier {

        private Class<? extends ColumnChoicesProvider> m_columnChoicesProviderClass;

        /**
         * Constructor.
         *
         * @param aggregationColumnChoicesProviderClass the class of the column choices provider to use.
         */
        protected SelectedColumnModifier(
            final Class<? extends ColumnChoicesProvider> aggregationColumnChoicesProviderClass) {
            m_columnChoicesProviderClass = aggregationColumnChoicesProviderClass;
        }

        @Override
        public void modify(final WidgetGroupModifier group) {
            group.find(ColumnRef.class).addAnnotation(ChoicesProvider.class).withValue(m_columnChoicesProviderClass)
                .modify();

        }

    }

}
