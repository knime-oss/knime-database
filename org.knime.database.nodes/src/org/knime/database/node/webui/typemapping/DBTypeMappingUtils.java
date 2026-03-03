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
 *   Jun 25, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.webui.typemapping;

import java.sql.SQLType;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.database.DBType;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.webui.typemapping.DBInputTypeMapping.ByNameInputMappingSettings;
import org.knime.database.node.webui.typemapping.DBInputTypeMapping.ByTypeInputMappingSettings;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.ByNameOutputMappingSettings;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.ByTypeOutputMappingSettings;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.widget.choices.Label;
import org.knime.node.parameters.widget.choices.StringChoice;
import org.knime.node.parameters.widget.choices.StringChoicesProvider;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
public final class DBTypeMappingUtils {

    private DBTypeMappingUtils() {
        // Utils class
    }

    /**
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    public enum FilterType {
            /**
             * Manual filter.
             */
            @Label(value = "Manual", description = "Use the exact name of the column")
            MANUAL, //
            /**
             * Regex filter.
             */
            @Label(value = "Regex", description = "Allow regex expressions to select multiple columns")
            REGEX
    }

    abstract static class ToTypeChoicesProvider<T1, T2 extends ParameterReference<T1>>
        implements StringChoicesProvider {

        ToTypeChoicesProvider(final Class<T2> ref) {
            this.m_ref = ref;
        }

        private Supplier<T1> m_fromColType;

        private Class<T2> m_ref;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_fromColType = initializer.computeFromValueSupplier(this.m_ref);
            initializer.computeBeforeOpenDialog();
        }

        @Override
        public List<StringChoice> computeState(final NodeParametersInput context) {
            final var dbType = getDBType(context);
            if (this.m_fromColType.get() == null || dbType.isEmpty()) {
                return List.of();
            }
            final var mappingService = DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType.get());

            return getChoices(mappingService, this.m_fromColType.get());
        }

        protected abstract List<StringChoice> getChoices(DBTypeMappingService<?, ?> mappingService, T1 fromColType);

        protected abstract Optional<DBType> getDBType(NodeParametersInput context);

    }

    abstract static class ToKnimeTypeChoicesProvider<T extends ParameterReference<String>>
        extends ToTypeChoicesProvider<String, T> {

        ToKnimeTypeChoicesProvider(final Class<T> ref) {
            super(ref);
        }

        @Override
        protected List<StringChoice> getChoices(final DBTypeMappingService<?, ?> mappingService,
            final String fromColType) {
            final SQLType sqlType = mappingService.convertStringToExternalType(fromColType);

            return mappingService.getProductionPathsFor(sqlType).stream()
                .sorted((p1, p2) -> p1.toString().compareTo(p2.toString()))
                .map(path -> new StringChoice(
                    String.format("%s;%s", path.getProducerFactory().getIdentifier(),
                        path.getConverterFactory().getIdentifier()),
                    "\u2192 " + path.getConverterFactory().getSourceType().getSimpleName() + " \u2192 "
                        + path.getDestinationType().getName()))
                .toList();
        }
    }

    public abstract static class ToDBTypeChoicesProvider<T extends ParameterReference<DataType>>
        extends ToTypeChoicesProvider<DataType, T> {

        /**
         * @param ref {@link ParameterReference} class for the From type field.
         */
        protected ToDBTypeChoicesProvider(final Class<T> ref) {
            super(ref);
        }

        @Override
        protected List<StringChoice> getChoices(final DBTypeMappingService<?, ?> mappingService,
            final DataType fromColType) {
            final Optional<DataType> dataType =
                mappingService.getKnimeSourceTypes().stream().filter(type -> type.equals(fromColType)).findFirst();
            if (dataType.isEmpty()) {
                return List.of();
            }
            return mappingService.getConsumptionPathsFor(dataType.get()).stream()
                .sorted((p1, p2) -> p1.toString().compareTo(p2.toString()))
                .map(path -> new StringChoice(
                    String.format("%s;%s", path.getConverterFactory().getIdentifier(),
                        path.getConsumerFactory().getIdentifier()),
                    "\u2192 " + path.getConverterFactory().getDestinationType().getSimpleName() + " \u2192 "
                        + path.getConsumerFactory().getDestinationType()))
                .toList();
        }
    }

    /**
     * Generate the dataType configuration from the out mapping settings.
     *
     * @param mappingService the database type mapping service
     * @param nameSettings type mapping rules sorted by column name
     * @param typeSettings type mapping rules sorted by data type
     * @return the type mapping configuration
     * @throws InvalidSettingsException if the mapping service can't be used create the ConsumptionPath
     * @since 5.7
     */
    public static DataTypeMappingConfiguration<SQLType> createOutputMapping( //
        final DBTypeMappingService<? extends DBSource, ? extends DBDestination> mappingService, //
        final ByNameOutputMappingSettings[] nameSettings, //
        final ByTypeOutputMappingSettings[] typeSettings //
    ) throws InvalidSettingsException {
        final var mapping = mappingService.createMappingConfiguration(DataTypeMappingDirection.KNIME_TO_EXTERNAL);
        for (int i = 0; i < nameSettings.length; i++) {
            final var dataType = nameSettings[i].getFromType();
            mapping.addRule(nameSettings[i].getFromColName(), nameSettings[i].getFilterType() == FilterType.REGEX,
                dataType, nameSettings[i].getConsumptionPath(mappingService));
        }
        for (int i = 0; i < typeSettings.length; i++) {
            final var dataType = typeSettings[i].getFromType();
            mapping.addRule(dataType, typeSettings[i].getConsumptionPath(mappingService));
        }

        return mapping;
    }

    /**
     * Generate the dataType configuration from the input mapping settings.
     *
     * @param mappingService the database type mapping service
     * @param nameSettings type mapping rules sorted by column name
     * @param typeSettings type mapping rules sorted by data type
     * @return the type mapping configuration
     * @throws InvalidSettingsException if the mapping service can't be used create the ProductionPath
     * @since 5.7
     */
    public static DataTypeMappingConfiguration<SQLType> createInputMapping( //
        final DBTypeMappingService<? extends DBSource, ? extends DBDestination> mappingService, //
        final ByNameInputMappingSettings[] nameSettings, //
        final ByTypeInputMappingSettings[] typeSettings //
    ) throws InvalidSettingsException {
        final var mapping = mappingService.createMappingConfiguration(DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        for (int i = 0; i < nameSettings.length; i++) {
            mapping.addRule(nameSettings[i].getFromColName(), nameSettings[i].getFilterType() == FilterType.REGEX,
                nameSettings[i].getProductionPath(mappingService));
        }
        for (int i = 0; i < typeSettings.length; i++) {
            mapping.addRule(typeSettings[i].getProductionPath(mappingService));
        }
        return mapping;
    }

    /**
     * Get the first {@link DBPortObject} from the input port specs, if exists.
     * <p>
     * Note that this method returns {@link DBPortObject} which is the common super interface of both
     * {@link DBSessionPortObjectSpec} and {@link DBDataPortObjectSpec}.
     *
     * @param inputPortSpecs the input port specs
     * @return the first {@link DBPortObject} from the input port specs, if exists
     */
    static Optional<DBPortObject> getFirstDBPortSpec(final PortObjectSpec[] inputPortSpecs) {
        for (var spec : inputPortSpecs) {
            if (spec instanceof DBPortObject dbSpec && dbSpec.isSessionExists()) {
                return Optional.of(dbSpec);
            }
        }
        return Optional.empty();
    }

    /**
     * Provides the current {@link DBType} of the first connected input database or table. If no connection is
     * available, {@link Optional#empty()} is returned.
     */
    static final class FirstDBPortDBTypeProvider implements StateProvider<Optional<DBType>> {

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
        }

        @Override
        public Optional<DBType> computeState(final NodeParametersInput context)
            throws StateComputationFailureException {
            final var optSpec = getFirstDBPortSpec(context.getInPortSpecs());
            if (optSpec.isPresent()) {
                var dbSpec = optSpec.get();
                return Optional.of(dbSpec.getDBSession().getDBType());
            }
            return Optional.empty();
        }
    }
}
