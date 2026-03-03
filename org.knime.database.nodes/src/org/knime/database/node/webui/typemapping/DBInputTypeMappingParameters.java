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
 *   Jun 5, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.webui.typemapping;

import java.sql.SQLType;
import java.util.Optional;
import java.util.function.Supplier;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.database.DBType;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.webui.typemapping.DBInputTypeMapping.ByNameInputMappingSettings;
import org.knime.database.node.webui.typemapping.DBInputTypeMapping.ByNameInputMappingSettings.AbstractByNameToColChoicesProvider;
import org.knime.database.node.webui.typemapping.DBInputTypeMapping.ByNameInputMappingSettings.ByNameInputMappingModification;
import org.knime.database.node.webui.typemapping.DBInputTypeMapping.ByTypeInputMappingSettings;
import org.knime.database.node.webui.typemapping.DBInputTypeMapping.ByTypeInputMappingSettings.AbstractByTypeToColChoicesProvider;
import org.knime.database.node.webui.typemapping.DBInputTypeMapping.ByTypeInputMappingSettings.ByTypeInputMappingModification;
import org.knime.database.node.webui.typemapping.DBInputTypeMapping.ByTypeInputMappingSettings.DynamicSQLTypeChoicesProvider;
import org.knime.database.node.webui.typemapping.DBInputTypeMapping.SQLTypeChoicesProvider;
import org.knime.database.node.webui.typemapping.DBTypeMappingUtils.FirstDBPortDBTypeProvider;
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
import org.knime.node.parameters.widget.choices.StringChoicesProvider;

/**
 * Use theses parameters to overwrite the default input type mapping of a DB Connection.
 *
 * Currently uses by DB Table Selector and DB Type Mapper and thus hardcoded to the first input port.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings({"restriction", "javadoc"})
public class DBInputTypeMappingParameters implements NodeParameters {

    @Section(title = "Input mapping by name (Excluding Defaults)")
    interface MappingByName {
    }

    @Section(title = "Input mapping by type (Excluding Defaults)")
    @After(MappingByName.class)
    interface MappingByType {
    }

    /**
     * Input mapping settings by name.
     */
    @Widget(title = "Name", description = """
            Columns that match the given name (or regular expression) and database type will be mapped to the \
            specified KNIME type.
            """)
    @ArrayWidget(addButtonText = "Add name", elementTitle = "Overriden column name")
    @Layout(MappingByName.class)
    @Modification(ByNameModification.class)
    public ByNameInputMappingSettings[] m_byNameSettings = new ByNameInputMappingSettings[0];

    /**
     * Input mapping settings by type.
     */
    @Widget(title = "Type",
        description = "Columns that match the given database type will be mapped to the specified KNIME type.")
    @ArrayWidget(addButtonText = "Add type", elementTitle = "Overriden DB type")
    @Layout(MappingByType.class)
    @ValueReference(ByTypeRef.class)
    @Modification(ByTypeModification.class)
    public ByTypeInputMappingSettings[] m_byTypeSettings = new ByTypeInputMappingSettings[0];

    /**
     * Modification class for the "by name" type mapping settings. Enables the dynamic update of the possible values for
     * the "from type" and "to type" columns based on the current database connection.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    static final class ByNameModification extends ByNameInputMappingModification {

        @Override
        protected Optional<Class<? extends StringChoicesProvider>> getFromColTypeChoicesProvider() {
            return Optional.of(ByNameFromColChoicesProvider.class);
        }

        @Override
        protected Optional<Class<? extends StringChoicesProvider>> getToColTypeChoicesProvider() {
            return Optional.of(ByNameToColChoicesProvider.class);
        }

        @Override
        protected Optional<Class<? extends StateProvider<String>>> getToColTypeValueProvider() {
            return Optional.of(ToNameProvider.class);
        }

    }

    /**
     * Provide the possible values for the column selection in the DB "by name" type mapping.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    static final class ByNameToColChoicesProvider extends AbstractByNameToColChoicesProvider {

        private Supplier<Optional<DBType>> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.computeFromProvidedState(FirstDBPortDBTypeProvider.class);
            super.init(initializer);
        }

        @Override
        protected Optional<DBType> getDBType(final NodeParametersInput context) {
            return this.m_dbType.get();
        }

    }

    /**
     * Reference to the array of {@link ByTypeInputMappingSettings} in the parent settings class. Make sure to tag your
     * array setting with {@link ValueReference} pointing to this interface so that the modifications work.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    interface ByTypeRef extends ParameterReference<ByTypeInputMappingSettings[]> {
    }

    /**
     * Provide the possible values for the "from type" column in the DB "by name" type mapping.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    static final class ByNameFromColChoicesProvider extends SQLTypeChoicesProvider {

        private Supplier<Optional<DBType>> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.computeFromProvidedState(FirstDBPortDBTypeProvider.class);
            super.init(initializer);
        }

        @Override
        protected Optional<DBType> getDBType() {
            return this.m_dbType.get();
        }

    }

    /**
     * Provide the possible values for the "from type" column in the DB "by type" type mapping.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    static final class ByTypeFromColChoicesProvider extends DynamicSQLTypeChoicesProvider {

        private Supplier<Optional<DBType>> m_dbType;

        private Supplier<ByTypeInputMappingSettings[]> m_array;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.computeFromProvidedState(FirstDBPortDBTypeProvider.class);
            this.m_array = initializer.computeFromValueSupplier(ByTypeRef.class);
            super.init(initializer);
        }

        @Override
        protected ByTypeInputMappingSettings[] getByTypeInputSettings() {
            return this.m_array.get();
        }

        @Override
        protected Optional<DBType> getDBType() {
            return this.m_dbType.get();
        }

    }

    /**
     * Modification class for the "by type" type mapping settings. Enables the dynamic update of the possible values for
     * the "from type" and "to type" columns based on the current database connection.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    static final class ByTypeModification extends ByTypeInputMappingModification {

        @Override
        protected Optional<Class<? extends StringChoicesProvider>> getFromColTypeChoicesProvider() {
            return Optional.of(ByTypeFromColChoicesProvider.class);
        }

        @Override
        protected Optional<Class<? extends StringChoicesProvider>> getToColTypeChoicesProvider() {
            return Optional.of(ByTypeToColChoicesProvider.class);
        }

        @Override
        protected Optional<Class<? extends StateProvider<String>>> getToColTypeValueProvider() {
            return Optional.of(ToTypeProvider.class);
        }

    }

    /**
     * Provide the possible values for the column selection in the DB "by type" type mapping.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    static final class ByTypeToColChoicesProvider extends AbstractByTypeToColChoicesProvider {

        ByTypeToColChoicesProvider() {
            super();
        }

        private Supplier<Optional<DBType>> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.computeFromProvidedState(FirstDBPortDBTypeProvider.class);
            super.init(initializer);
        }

        @Override
        protected Optional<DBType> getDBType(final NodeParametersInput context) {
            return this.m_dbType.get();
        }

    }

    /**
     * Provide the possible values for the "to type" column in the DB "by name" type mapping.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    static final class ToNameProvider implements StateProvider<String> {

        private Supplier<String> m_fromColumn;

        private Supplier<String> m_fromType;

        @Override
        public void init(final StateProviderInitializer initializer) {

            this.m_fromColumn = initializer.computeFromValueSupplier(ByNameInputMappingSettings.FromColRef.class);
            this.m_fromType = initializer.computeFromValueSupplier(ByNameInputMappingSettings.FromColTypeRef.class);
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
                        dbSpec.getExternalToKnimeTypeMapping().resolve(mappingService,
                            DataTypeMappingDirection.EXTERNAL_TO_KNIME);
                    final var matchingRule = outputConfiguration.getNameRules().stream()
                        .filter(rule -> rule.getColumnName().equals(this.m_fromColumn.get()) && mappingService
                            .convertExternalTypeToString(rule.getExternalType()).equals(this.m_fromType.get()))
                        .findFirst();
                    if (matchingRule.isPresent()) {
                        final var path = matchingRule.get().getProductionPath();
                        return String.format("%s;%s", path.getProducerFactory().getIdentifier(),
                            path.getConverterFactory().getIdentifier());
                    }
                } catch (InvalidSettingsException ex) {
                    return null;
                }
            }
            return null;
        }

    }

    /**
     * Provide the possible values for the "to type" column in the DB "by type" type mapping.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    static final class ToTypeProvider implements StateProvider<String> {

        private Supplier<String> m_fromType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_fromType = initializer.computeFromValueSupplier(ByTypeInputMappingSettings.FromColTypeRef.class);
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
                        dbSpec.getExternalToKnimeTypeMapping().resolve(mappingService,
                            DataTypeMappingDirection.EXTERNAL_TO_KNIME);
                    final var matchingRule = outputConfiguration
                        .getTypeRules().stream().filter(rule -> mappingService
                            .convertExternalTypeToString(rule.getExternalType()).equals(this.m_fromType.get()))
                        .findFirst();
                    if (matchingRule.isPresent()) {
                        final var path = matchingRule.get().getProductionPath();
                        return String.format("%s;%s", path.getProducerFactory().getIdentifier(),
                            path.getConverterFactory().getIdentifier());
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
    public static void validateByNameSettings(final ByNameInputMappingSettings[] nameSettings)
        throws InvalidSettingsException {
        for (int i = 0; i < nameSettings.length; i++) {
            final var nameSetting = nameSettings[i];
            if (StringUtils.isBlank(nameSetting.getFromType())) {
                throw new InvalidSettingsException("Database type cannot be empty");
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
    public static void validateByTypeSettings(final ByTypeInputMappingSettings[] typeSettings)
        throws InvalidSettingsException {
        for (int i = 0; i < typeSettings.length; i++) {
            final var typeSetting = typeSettings[i];
            if (StringUtils.isBlank(typeSetting.getFromType())) {
                throw new InvalidSettingsException("From type cannot be empty");
            }
            if (StringUtils.isBlank(typeSetting.getToType())) {
                throw new InvalidSettingsException("To type cannot be empty");
            }
        }
    }

    /**
     * Validate the DB input type mapping settings. Checks that the settings are not null and that the individual
     * entries are valid via the {@code validateByNameSettings} and {@code validateByTypeSettings} methods.
     *
     * @param settings the settings to validate
     * @throws InvalidSettingsException if the settings are invalid
     */
    public static void validateSettings(final DBInputTypeMappingParameters settings) throws InvalidSettingsException {
        if (settings == null) {
            throw new InvalidSettingsException("Input type mapping settings cannot be null");
        }

        if (settings.m_byNameSettings == null) {
            throw new InvalidSettingsException("By name input type mapping settings cannot be null");
        }
        validateByNameSettings(settings.m_byNameSettings);

        if (settings.m_byTypeSettings == null) {
            throw new InvalidSettingsException("By type input type mapping settings cannot be null");
        }
        validateByTypeSettings(settings.m_byTypeSettings);
    }
}
