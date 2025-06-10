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
package org.knime.database.node.datatype.mapping;

import java.sql.SQLType;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.webui.node.dialog.configmapping.ConfigMigration;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings;
import org.knime.core.webui.node.dialog.defaultdialog.layout.After;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Layout;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Section;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.Migration;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.NodeSettingsMigration;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.core.webui.node.dialog.defaultdialog.widget.ArrayWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Widget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.StringChoicesProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Reference;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.StateProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.ValueReference;
import org.knime.database.DBType;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.component.typemapping.DBInputTypeMapping.ByNameInputMappingSettings;
import org.knime.database.node.component.typemapping.DBInputTypeMapping.ByNameInputMappingSettings.AbstractByNameToColChoicesProvider;
import org.knime.database.node.component.typemapping.DBInputTypeMapping.ByNameInputMappingSettings.ByNameInputMappingModification;
import org.knime.database.node.component.typemapping.DBInputTypeMapping.ByTypeInputMappingSettings;
import org.knime.database.node.component.typemapping.DBInputTypeMapping.ByTypeInputMappingSettings.AbstractByTypeToColChoicesProvider;
import org.knime.database.node.component.typemapping.DBInputTypeMapping.ByTypeInputMappingSettings.ByTypeInputMappingModification;
import org.knime.database.node.component.typemapping.DBInputTypeMapping.ByTypeInputMappingSettings.DynamicSQLTypeChoicesProvider;
import org.knime.database.node.component.typemapping.DBInputTypeMapping.SQLTypeChoicesProvider;
import org.knime.database.node.component.typemapping.DBTypeMappingPersistorUtils;
import org.knime.database.node.datatype.mapping.DBTypeMappingNodeSettings.DBTypeMappingNodeMigration;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
@Migration(DBTypeMappingNodeMigration.class)
final class DBTypeMappingNodeSettings implements DefaultNodeSettings {

    @Section(title = "Input mapping by name (Excluding Defaults)")
    interface MappingByName {
    }

    @Section(title = "Input mapping by type (Excluding Defaults)")
    @After(MappingByName.class)
    interface MappingByType {
    }

    @Widget(title = "Name", description = """
            Columns that match the given name (or regular expression) and database type will be mapped to the \
            specified KNIME type.
            """)
    @ArrayWidget(addButtonText = "Add name", elementTitle = "Overriden column name")
    @Layout(MappingByName.class)
    @Modification(ByNameModification.class)
    ByNameInputMappingSettings[] m_byNameSettings = new ByNameInputMappingSettings[0];

    static final class ByNameFromColChoicesProvider extends SQLTypeChoicesProvider {

        private Supplier<Optional<DBType>> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.computeFromProvidedState(DBTypeProvider.class);
            super.init(initializer);
        }

        @Override
        protected Optional<DBType> getDBType(final DefaultNodeSettingsContext context) {
            return this.m_dbType.get();
        }

    }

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

    static final class ByNameToColChoicesProvider extends AbstractByNameToColChoicesProvider {

        private Supplier<Optional<DBType>> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.computeFromProvidedState(DBTypeProvider.class);
            super.init(initializer);
        }

        @Override
        protected Optional<DBType> getDBType(final DefaultNodeSettingsContext context) {
            return this.m_dbType.get();
        }

    }

    interface ByTypeRef extends Reference<ByTypeInputMappingSettings[]> {
    }

    @Widget(title = "Type",
        description = "Columns that match the given database type will be mapped to the specified KNIME type.")
    @ArrayWidget(addButtonText = "Add type", elementTitle = "Overriden DB type")
    @Layout(MappingByType.class)
    @ValueReference(ByTypeRef.class)
    @Modification(ByTypeModification.class)
    ByTypeInputMappingSettings[] m_byTypeSettings = new ByTypeInputMappingSettings[0];

    static final class ByTypeFromColChoicesProvider extends DynamicSQLTypeChoicesProvider {

        private Supplier<Optional<DBType>> m_dbType;

        private Supplier<ByTypeInputMappingSettings[]> m_array;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.computeFromProvidedState(DBTypeProvider.class);
            this.m_array = initializer.computeFromValueSupplier(ByTypeRef.class);
            super.init(initializer);
        }

        @Override
        protected ByTypeInputMappingSettings[] getByTypeInputSettings() {
            return this.m_array.get();
        }

        @Override
        protected Optional<DBType> getDBType(final DefaultNodeSettingsContext context) {
            return this.m_dbType.get();
        }

    }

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

    static final class ByTypeToColChoicesProvider extends AbstractByTypeToColChoicesProvider {

        ByTypeToColChoicesProvider() {
            super();
        }

        private Supplier<Optional<DBType>> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.computeFromProvidedState(DBTypeProvider.class);
            super.init(initializer);
        }

        @Override
        protected Optional<DBType> getDBType(final DefaultNodeSettingsContext context) {
            return this.m_dbType.get();
        }

    }

    static final class ToNameProvider implements StateProvider<String> {

        private Supplier<String> m_fromColumn;

        private Supplier<String> m_fromType;

        @Override
        public void init(final StateProviderInitializer initializer) {

            this.m_fromColumn = initializer.computeFromValueSupplier(ByNameInputMappingSettings.FromColRef.class);
            this.m_fromType = initializer.computeFromValueSupplier(ByNameInputMappingSettings.FromColTypeRef.class);
        }

        @Override
        public String computeState(final DefaultNodeSettingsContext context) throws StateComputationFailureException {
            final var spec = context.getPortObjectSpec(0);
            if (spec.isPresent() && spec.get() instanceof DBDataPortObjectSpec dbSpec && dbSpec.isSessionExists()) {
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

    static final class ToTypeProvider implements StateProvider<String> {

        private Supplier<String> m_fromType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_fromType = initializer.computeFromValueSupplier(ByTypeInputMappingSettings.FromColTypeRef.class);
        }

        @Override
        public String computeState(final DefaultNodeSettingsContext context) throws StateComputationFailureException {
            final var spec = context.getPortObjectSpec(0);
            if (spec.isPresent() && spec.get() instanceof DBDataPortObjectSpec dbSpec && dbSpec.isSessionExists()) {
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

    static final class DBTypeProvider implements StateProvider<Optional<DBType>> {

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
        }

        @Override
        public Optional<DBType> computeState(final DefaultNodeSettingsContext context)
            throws StateComputationFailureException {
            final var spec = context.getPortObjectSpec(0);
            if (spec.isPresent() && spec.get() instanceof DBDataPortObjectSpec dbSpec && dbSpec.isSessionExists()) {
                return Optional.of(dbSpec.getDBSession().getDBType());
            }
            return Optional.empty();
        }

    }

    static final class DBTypeMappingNodeMigration implements NodeSettingsMigration<DBTypeMappingNodeSettings> {

        private static DBTypeMappingNodeSettings load(final NodeSettingsRO settings) throws InvalidSettingsException {
            final var newSettings = new DBTypeMappingNodeSettings();
            newSettings.m_byNameSettings = DBTypeMappingPersistorUtils.loadByNameSettings(settings);
            newSettings.m_byTypeSettings = DBTypeMappingPersistorUtils.loadByTypeSettings(settings);
            return newSettings;
        }

        @Override
        public List<ConfigMigration<DBTypeMappingNodeSettings>> getConfigMigrations() {
            return List.of(//
                ConfigMigration.builder(DBTypeMappingNodeMigration::load) //
                    .withDeprecatedConfigPath(DBTypeMappingPersistorUtils.INPUT_MAPPING_KEY) //
                    .build());
        }

    }
}
