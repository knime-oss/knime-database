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
 *   Mar 27, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.connector.component;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.knime.core.data.DataType;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.connector.component.DBConnectorNodeMappingUtils.NullStringProvider;
import org.knime.database.node.connector.component.DBTypeUtils.DBTypeRef;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.ByNameOutputMappingSettings;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.ByNameOutputMappingSettings.ByNameOutputMappingModification;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.ByTypeOutputMappingSettings;
import org.knime.database.node.webui.typemapping.DBOutputTypeMapping.ByTypeOutputMappingSettings.ByTypeOutputMappingModification;
import org.knime.database.node.webui.typemapping.DBTypeMappingUtils.ToDBTypeChoicesProvider;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.WidgetGroup;
import org.knime.node.parameters.array.ArrayWidget;
import org.knime.node.parameters.layout.After;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.layout.Section;
import org.knime.node.parameters.persistence.Persistable;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.widget.choices.DataTypeChoicesProvider;
import org.knime.node.parameters.widget.choices.StringChoicesProvider;

/**
 * Output type mapping {@link WidgetGroup} that can be used to define mapping from Knime {@link DataType} to SQL types.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.6
 */
@SuppressWarnings("restriction")
public final class DBConnectorNodeOutputMapping implements WidgetGroup, Persistable {

    /**
     * Default constructors.
     */
    public DBConnectorNodeOutputMapping() {
        this(DBType.DEFAULT);
    }

    /**
     * Creates a default mapping for the specified {@link DBType}.
     *
     * @param dbType
     */
    public DBConnectorNodeOutputMapping(final DBType dbType) {
        setDefaultValues(dbType);
    }

    /**
     * @param byName array of byName rules
     * @param byType array of byType rules
     * @since 5.7
     */
    public DBConnectorNodeOutputMapping(final ByNameOutputMappingSettings[] byName,
        final ByTypeOutputMappingSettings[] byType) {
        this.m_byNameSettings = byName;
        this.m_byTypeSettings = byType;
    }

    @Section(title = "Output mapping by name")
    interface MappingByName {
    }

    @Section(title = "Output mapping by type")
    @After(MappingByName.class)
    interface MappingByType {
    }

    @ValueReference(RefreshRef.class)
    Void m_refresh;

    interface RefreshRef extends ParameterReference<Void> {
    }

    @Widget(title = "Output mapping by name", description = """
            Columns that match the given name (or regular expression) and KNIME type will be mapped to the specified \
            database type.
            """)
    @ArrayWidget(addButtonText = "Add name", elementTitle = "Column name")
    @Layout(MappingByName.class)
    @Modification(ByNameModification.class)
    ByNameOutputMappingSettings[] m_byNameSettings = new ByNameOutputMappingSettings[0];

    static final class ByNameModification extends ByNameOutputMappingModification {

        @Override
        protected Optional<Class<? extends DataTypeChoicesProvider>> getFromColTypeChoicesProvider() {
            return Optional.of(KnimeTypeChoicesProvider.class);
        }

        @Override
        protected Optional<Class<? extends StringChoicesProvider>> getToColTypeChoicesProvider() {
            return Optional.of(ToDBTypeByNameChoicesProvider.class);
        }

        @Override
        protected Optional<Class<? extends StateProvider<String>>> getToColTypeValueProvider() {
            return Optional.of(ByNameOutputToColTypeValueProvider.class);
        }

    }

    @Widget(title = "Output mapping by type",
        description = "Columns that match the given KNIME type will be mapped to the specified database type.")
    @ArrayWidget(addButtonText = "Add type", elementTitle = "Type")
    @ValueReference(ByTypeRef.class)
    @Layout(MappingByType.class)
    @Modification(ByTypeModification.class)
    ByTypeOutputMappingSettings[] m_byTypeSettings = new ByTypeOutputMappingSettings[0];

    static final class ByTypeModification extends ByTypeOutputMappingModification {

        @Override
        protected Optional<Class<? extends DataTypeChoicesProvider>> getFromColTypeChoicesProvider() {
            return Optional.of(DynamicKnimeTypeChoicesProvider.class);
        }

        @Override
        protected Optional<Class<? extends StringChoicesProvider>> getToColTypeChoicesProvider() {
            return Optional.of(ToDBTypeByTypeChoicesProvider.class);
        }

        @Override
        protected Optional<Class<? extends StateProvider<String>>> getToColTypeValueProvider() {
            return Optional.of(ByTypeOutputToColTypeValueProvider.class);
        }

    }

    void setDefaultValues(final DBType dbType) {
        final var mappingService = DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType);
        final var defaultMapping =
            mappingService.createDefaultMappingConfiguration(DataTypeMappingDirection.KNIME_TO_EXTERNAL);

        this.m_byNameSettings = new ByNameOutputMappingSettings[0];

        this.m_byTypeSettings = defaultMapping.getTypeRules().stream()
            .sorted((r1, r2) -> r1.getKnimeType().getIdentifier().compareTo(r2.getKnimeType().getIdentifier()))
            .map(rule -> new ByTypeOutputMappingSettings(rule.getKnimeType(),
                String.format("%s;%s", rule.getConsumptionPath().getConverterFactory().getIdentifier(),
                    rule.getConsumptionPath().getConsumerFactory().getIdentifier())))
            .toArray(ByTypeOutputMappingSettings[]::new);
    }

    /**
     * @return the byNameSettings
     * @since 5.7
     */
    public ByNameOutputMappingSettings[] getByNameSettings() {
        return m_byNameSettings;
    }

    /**
     * @return the byTypeSettings
     * @since 5.7
     */
    public ByTypeOutputMappingSettings[] getByTypeSettings() {
        return m_byTypeSettings;
    }

    interface ByTypeRef extends ParameterReference<ByTypeOutputMappingSettings[]> {
    }

    static class KnimeTypeChoicesProvider implements DataTypeChoicesProvider {
        /** DB type supplier. */
        protected Supplier<String> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeBeforeOpenDialog();
            initializer.computeOnValueChange(RefreshRef.class);
            this.m_dbType = initializer.getValueSupplier(DBTypeRef.class);
        }

        @Override
        public List<DataType> choices(final NodeParametersInput context) {
            final var dbType = DBTypeRegistry.getInstance().getRegisteredDBType(this.m_dbType.get());
            if (dbType.isEmpty()) {
                return List.of();
            }
            final var mappingService = DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType.get());
            return getDataTypes(mappingService).sorted((t1, t2) -> t1.getIdentifier().compareTo(t2.getIdentifier()))
                .toList();
        }

        protected Stream<DataType> getDataTypes(final DBTypeMappingService<?, ?> mappingService) {
            return mappingService.getKnimeSourceTypes().stream();
        }
    }

    //TODO Should be removed when UIEXT-1596 is Done
    static final class DynamicKnimeTypeChoicesProvider extends KnimeTypeChoicesProvider {

        private Supplier<DataType> m_fromType;

        private Supplier<ByTypeOutputMappingSettings[]> m_byTypeOutputSettings;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.getValueSupplier(DBTypeUtils.DBTypeRef.class);
            this.m_fromType = initializer.computeFromValueSupplier(ByTypeOutputMappingSettings.FromColTypeRef.class);
            this.m_byTypeOutputSettings = initializer.computeFromValueSupplier(ByTypeRef.class);
            initializer.computeBeforeOpenDialog();
            initializer.computeOnValueChange(RefreshRef.class);
        }

        @Override
        public List<DataType> choices(final NodeParametersInput context) {
            final var dbType = DBTypeRegistry.getInstance().getRegisteredDBType(this.m_dbType.get());
            if (dbType.isEmpty()) {
                return List.of();
            }
            final var mappingService = DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType.get());
            final var existingTypes =
                Arrays.stream(this.m_byTypeOutputSettings.get()).map(setting -> setting.getFromType())
                    .filter(type -> type != null && !type.equals(this.m_fromType.get())).collect(Collectors.toSet());
            return getDataTypes(mappingService).filter(t -> !existingTypes.contains(t))
                .sorted((t1, t2) -> t1.getIdentifier().compareTo(t2.getIdentifier())).toList();
        }
    }

    abstract static class AbstractToDBTypeChoicesProvider<R extends ParameterReference<DataType>>
        extends ToDBTypeChoicesProvider<R> {

        protected AbstractToDBTypeChoicesProvider(final Class<R> ref) {
            super(ref);
        }

        private Supplier<String> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.getValueSupplier(DBTypeUtils.DBTypeRef.class);
            initializer.computeOnValueChange(RefreshRef.class);
            super.init(initializer);
        }

        @Override
        protected Optional<DBType> getDBType(final NodeParametersInput context) {
            return DBTypeRegistry.getInstance().getRegisteredDBType(this.m_dbType.get());
        }

    }

    static final class ToDBTypeByNameChoicesProvider
        extends AbstractToDBTypeChoicesProvider<ByNameOutputMappingSettings.FromColTypeRef> {

        ToDBTypeByNameChoicesProvider() {
            super(ByNameOutputMappingSettings.FromColTypeRef.class);
        }
    }

    static final class ToDBTypeByTypeChoicesProvider
        extends AbstractToDBTypeChoicesProvider<ByTypeOutputMappingSettings.FromColTypeRef> {

        ToDBTypeByTypeChoicesProvider() {
            super(ByTypeOutputMappingSettings.FromColTypeRef.class);
        }
    }

    static final class ByNameOutputToColTypeValueProvider implements NullStringProvider {

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeOnValueChange(ByNameOutputMappingSettings.FromColTypeRef.class);
        }
    }

    static final class ByTypeOutputToColTypeValueProvider implements NullStringProvider {

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeOnValueChange(ByTypeOutputMappingSettings.FromColTypeRef.class);
        }
    }
}
