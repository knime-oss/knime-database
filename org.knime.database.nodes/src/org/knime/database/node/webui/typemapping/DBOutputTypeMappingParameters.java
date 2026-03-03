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
 *   Sep 3, 2025 (Paul Baernreuther): created
 */
package org.knime.database.node.webui.typemapping;

import java.sql.SQLType;
import java.util.Optional;
import java.util.function.Supplier;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.database.DBType;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.ByNameOutputMappingSettings;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.ByNameOutputMappingSettings.ByNameOutputMappingModification;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.ByTypeOutputMappingSettings;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.ByTypeOutputMappingSettings.ByTypeOutputMappingModification;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.ByTypeOutputMappingSettings.DynamicKnimeTypeChoicesProvider;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.KnimeTypeChoicesProvider;
import org.knime.database.node.webui.typemapping.DBTypeMappingUtils.FirstDBPortDBTypeProvider;
import org.knime.database.node.webui.typemapping.DBTypeMappingUtils.ToDBTypeChoicesProvider;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.array.ArrayWidget;
import org.knime.node.parameters.layout.After;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.layout.Section;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.widget.choices.DataTypeChoicesProvider;
import org.knime.node.parameters.widget.choices.StringChoicesProvider;

/**
 * Settings for output column type mapping used to overwrite default mappings.
 *
 * These are currently used by all manipulator nodes and with that hard-coded to use the second input port.
 *
 * @author Paul Baernreuther
 */
@SuppressWarnings("javadoc")
public final class DBOutputTypeMappingParameters implements NodeParameters {

    @Section(title = "Output mapping by name (Excluding Defaults)")
    interface MappingByName {
    }

    @Section(title = "Output mapping by type (Excluding Defaults)")
    @After(DBOutputTypeMappingParameters.MappingByName.class)
    interface MappingByType {
    }

    abstract static class AbstractToDBTypeChoicesProvider<R extends ParameterReference<DataType>>
        extends ToDBTypeChoicesProvider<R> {

        protected AbstractToDBTypeChoicesProvider(final Class<R> ref) {
            super(ref);
        }

        private Supplier<Optional<DBType>> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            m_dbType = initializer.computeFromProvidedState(FirstDBPortDBTypeProvider.class);
            super.init(initializer);
        }

        @Override
        protected Optional<DBType> getDBType(final NodeParametersInput context) {
            return m_dbType.get();
        }

    }

    /**
     * Output mapping settings by name.
     */
    @Widget(title = "Name", description = """
            Columns that match the given name (or regular expression) and KNIME type will be mapped to the \
            specified database type.
            """)
    @ArrayWidget(addButtonText = "Add name", elementTitle = "Column name")
    @Layout(DBOutputTypeMappingParameters.MappingByName.class)
    @Modification(DBOutputTypeMappingParameters.ByNameModification.class)
    public ByNameOutputMappingSettings[] m_byNameSettings = new ByNameOutputMappingSettings[0];

    static final class ByNameModification extends ByNameOutputMappingModification {

        @Override
        protected Optional<Class<? extends DataTypeChoicesProvider>> getFromColTypeChoicesProvider() {
            return Optional.of(DBOutputTypeMappingParameters.ByNameKnimeTypeChoicesProvider.class);
        }

        @Override
        protected Optional<Class<? extends StringChoicesProvider>> getToColTypeChoicesProvider() {
            return Optional.of(DBOutputTypeMappingParameters.ToDBTypeByNameChoicesProvider.class);
        }

        @Override
        protected Optional<Class<? extends StateProvider<String>>> getToColTypeValueProvider() {
            return Optional.of(DBOutputTypeMappingParameters.ToNameProvider.class);
        }

    }

    static final class ToDBTypeByNameChoicesProvider extends
        DBOutputTypeMappingParameters.AbstractToDBTypeChoicesProvider<ByNameOutputMappingSettings.FromColTypeRef> {

        ToDBTypeByNameChoicesProvider() {
            super(ByNameOutputMappingSettings.FromColTypeRef.class);
        }
    }

    static final class ByNameKnimeTypeChoicesProvider extends KnimeTypeChoicesProvider {

        private Supplier<Optional<DBType>> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            m_dbType = initializer.computeFromProvidedState(FirstDBPortDBTypeProvider.class);
            super.init(initializer);
        }

        @Override
        protected Optional<DBType> getDBType(final NodeParametersInput context) {
            return m_dbType.get();
        }

    }

    interface ByTypeRef extends ParameterReference<ByTypeOutputMappingSettings[]> {
    }

    /**
     * Output mapping settings by type.
     */
    @Widget(title = "Type",
        description = "Columns that match the given KNIME type will be mapped to the specified database type.")
    @ArrayWidget(addButtonText = "Add type", elementTitle = "Type")
    @ValueReference(DBOutputTypeMappingParameters.ByTypeRef.class)
    @Layout(DBOutputTypeMappingParameters.MappingByType.class)
    @Modification(DBOutputTypeMappingParameters.ByTypeModification.class)
    public ByTypeOutputMappingSettings[] m_byTypeSettings = new ByTypeOutputMappingSettings[0];

    static final class ByTypeModification extends ByTypeOutputMappingModification {

        @Override
        protected Optional<Class<? extends DataTypeChoicesProvider>> getFromColTypeChoicesProvider() {
            return Optional.of(DBOutputTypeMappingParameters.ByTypeDynamicKnimeTypeChoicesProvider.class);
        }

        @Override
        protected Optional<Class<? extends StringChoicesProvider>> getToColTypeChoicesProvider() {
            return Optional.of(DBOutputTypeMappingParameters.ToDBTypeByTypeChoicesProvider.class);
        }

        @Override
        protected Optional<Class<? extends StateProvider<String>>> getToColTypeValueProvider() {
            return Optional.of(DBOutputTypeMappingParameters.ToTypeProvider.class);
        }

    }

    static final class ToDBTypeByTypeChoicesProvider extends
        DBOutputTypeMappingParameters.AbstractToDBTypeChoicesProvider<ByTypeOutputMappingSettings.FromColTypeRef> {
        ToDBTypeByTypeChoicesProvider() {
            super(ByTypeOutputMappingSettings.FromColTypeRef.class);
        }
    }

    static final class ByTypeDynamicKnimeTypeChoicesProvider extends DynamicKnimeTypeChoicesProvider {

        private Supplier<Optional<DBType>> m_dbType;

        private Supplier<ByTypeOutputMappingSettings[]> m_array;

        @Override
        public void init(final StateProviderInitializer initializer) {
            m_dbType = initializer.computeFromProvidedState(FirstDBPortDBTypeProvider.class);
            m_array = initializer.computeFromValueSupplier(DBOutputTypeMappingParameters.ByTypeRef.class);
            super.init(initializer);
        }

        @Override
        protected Optional<DBType> getDBType(final NodeParametersInput context) {
            return m_dbType.get();
        }

        @Override
        protected ByTypeOutputMappingSettings[] getByTypeOutputSettings() {
            return m_array.get();
        }

    }

    static final class ToNameProvider implements StateProvider<String> {

        private Supplier<String> m_fromColumn;

        private Supplier<DataType> m_fromType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            m_fromColumn = initializer.computeFromValueSupplier(ByNameOutputMappingSettings.FromColRef.class);
            m_fromType = initializer.computeFromValueSupplier(ByNameOutputMappingSettings.FromColTypeRef.class);
        }

        @Override
        public String computeState(final NodeParametersInput context) throws StateComputationFailureException {
            final var optSpec = DBTypeMappingUtils.getFirstDBPortSpec(context.getInPortSpecs());
            if (optSpec.isPresent()) {
                var dbSpec = optSpec.get();
                final DBSession session = dbSpec.getDBSession();

                final DBTypeMappingService<?, ?> mappingService =
                    DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

                try {
                    final DataTypeMappingConfiguration<SQLType> outputConfiguration =
                        dbSpec.getKnimeToExternalTypeMapping().resolve(mappingService,
                            DataTypeMappingDirection.KNIME_TO_EXTERNAL);
                    var matchingRule = outputConfiguration.getNameRules().stream()
                        .filter(rule -> rule.getColumnName().equals(this.m_fromColumn.get())
                            && rule.getKnimeType().equals(this.m_fromType.get()))
                        .findFirst();
                    if (matchingRule.isEmpty()) {
                        matchingRule =
                            mappingService.createDefaultMappingConfiguration(DataTypeMappingDirection.KNIME_TO_EXTERNAL)
                                .getTypeRules().stream()
                                .filter(rule -> rule.getKnimeType().equals(this.m_fromType.get())).findFirst();
                    }
                    if (matchingRule.isPresent()) {
                        final var path = matchingRule.get().getConsumptionPath();
                        return String.format("%s;%s", path.getConverterFactory().getIdentifier(),
                            path.getConsumerFactory().getIdentifier());
                    }
                } catch (InvalidSettingsException ex) {
                    return null;
                }
            }
            return null;
        }

    }

    static final class ToTypeProvider implements StateProvider<String> {

        private Supplier<DataType> m_fromType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            m_fromType = initializer.computeFromValueSupplier(ByTypeOutputMappingSettings.FromColTypeRef.class);
        }

        @Override
        public String computeState(final NodeParametersInput context) throws StateComputationFailureException {
            final var optSpec = DBTypeMappingUtils.getFirstDBPortSpec(context.getInPortSpecs());
            if (optSpec.isPresent()) {
                var dbSpec = optSpec.get();
                final DBSession session = dbSpec.getDBSession();

                final DBTypeMappingService<?, ?> mappingService =
                    DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

                try {
                    final DataTypeMappingConfiguration<SQLType> outputConfiguration =
                        dbSpec.getKnimeToExternalTypeMapping().resolve(mappingService,
                            DataTypeMappingDirection.KNIME_TO_EXTERNAL);
                    var matchingRule = outputConfiguration.getTypeRules().stream()
                        .filter(rule -> rule.getKnimeType().equals(this.m_fromType.get())).findFirst();
                    if (matchingRule.isPresent()) {
                        final var path = matchingRule.get().getConsumptionPath();
                        return String.format("%s;%s", path.getConverterFactory().getIdentifier(),
                            path.getConsumerFactory().getIdentifier());
                    }
                } catch (InvalidSettingsException ex) {
                    return null;
                }
            }
            return null;
        }

    }

    /**
     * Validate the 'by name' part of the DB type mapping settings.
     *
     * @param nameSettings the settings to validate
     * @throws InvalidSettingsException if the settings are invalid
     */
    public static void validateByNameSettings(final ByNameOutputMappingSettings[] nameSettings)
        throws InvalidSettingsException {
        for (int i = 0; i < nameSettings.length; i++) {
            final var nameSetting = nameSettings[i];
            if (nameSetting.getFromType() == null) {
                throw new InvalidSettingsException("Source type cannot be empty");
            }
            if (StringUtils.isBlank(nameSetting.getToType())) {
                throw new InvalidSettingsException("Mapping to cannot be empty");
            }
        }
    }

    /**
     * Validate the 'by type' part of the DB type mapping settings.
     *
     * @param typeSettings the settings to validate
     * @throws InvalidSettingsException if the settings are invalid
     */
    public static void validateByTypeSettings(final ByTypeOutputMappingSettings[] typeSettings)
        throws InvalidSettingsException {
        for (int i = 0; i < typeSettings.length; i++) {
            final var typeSetting = typeSettings[i];
            if (typeSetting.getFromType() == null) {
                throw new InvalidSettingsException("From type cannot be empty");
            }
            if (StringUtils.isBlank(typeSetting.getToType())) {
                throw new InvalidSettingsException("To type cannot be empty");
            }
        }
    }

    /**
     * Validate the DB output type mapping settings. Checks that the settings are not null and that the individual
     * entries are valid via the {@code validateByNameSettings} and {@code validateByTypeSettings} methods.
     *
     * @param settings the settings to validate
     * @throws InvalidSettingsException if the settings are invalid
     */
    public static void validateSettings(final DBOutputTypeMappingParameters settings) throws InvalidSettingsException {
        if (settings == null) {
            throw new InvalidSettingsException("Output type mapping settings cannot be null");
        }

        if (settings.m_byNameSettings == null) {
            throw new InvalidSettingsException("By name output type mapping settings cannot be null");
        }
        validateByNameSettings(settings.m_byNameSettings);

        if (settings.m_byTypeSettings == null) {
            throw new InvalidSettingsException("By type output type mapping settings cannot be null");
        }
        validateByTypeSettings(settings.m_byTypeSettings);
    }
}
