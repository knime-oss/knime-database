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

import java.sql.SQLType;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.knime.core.data.DataType;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings.DefaultNodeSettingsContext;
import org.knime.core.webui.node.dialog.defaultdialog.layout.After;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Layout;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Section;
import org.knime.core.webui.node.dialog.defaultdialog.layout.WidgetGroup;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.PersistableSettings;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.Persistor;
import org.knime.core.webui.node.dialog.defaultdialog.widget.ArrayWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.TextInputWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.ValueSwitchWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Widget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.ChoicesProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.StringChoice;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.StringChoicesProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Reference;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.ValueProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.ValueReference;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.connector.component.DBConnectorNodeMappingUtils.FilterType;
import org.knime.database.node.connector.component.DBConnectorNodeMappingUtils.NullStringProvider;
import org.knime.database.node.connector.component.DBConnectorNodeMappingUtils.ProductionPathPersistor;
import org.knime.database.node.connector.component.DBConnectorNodeMappingUtils.ToKnimeTypeChoicesProvider;
import org.knime.database.node.connector.component.DBTypeUtils.DBTypeRef;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Input type mapping {@link WidgetGroup} that can be used to define mapping from SQL types to Knime {@link DataType}.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.5
 */
@SuppressWarnings("restriction")
public final class DBConnectorNodeInputMapping implements WidgetGroup, PersistableSettings {

    /**
     * Default constructor.
     */
    public DBConnectorNodeInputMapping() {
        this(DBType.DEFAULT);
    }

    /**
     * Creates a default mapping for the specified {@link DBType}.
     *
     * @param dbType
     */
    public DBConnectorNodeInputMapping(final DBType dbType) {
        setDefaultValues(dbType);
    }

    /**
     * @param byName array of byName rules
     * @param byType array of byType rules
     */
    public DBConnectorNodeInputMapping(final ByNameInputMappingSettings[] byName,
        final ByTypeInputMappingSettings[] byType) {
        this.m_byNameSettings = byName;
        this.m_byTypeSettings = byType;
    }

    @Section(title = "Input mapping by name")
    interface MappingByName {
    }

    @Section(title = "Input mapping by type")
    @After(DBConnectorNodeInputMapping.MappingByName.class)
    interface MappingByType {
    }

    @ValueReference(RefreshRef.class)
    Void m_refresh;

    interface RefreshRef extends Reference<Void> {
    }

    @Widget(title = "Name", description = """
            Columns that match the given name (or regular expression) and database type will be mapped to the \
            specified KNIME type.
            """)
    @ArrayWidget(addButtonText = "Add name", elementTitle = "Column name")
    @Layout(DBConnectorNodeInputMapping.MappingByName.class)
    ByNameInputMappingSettings[] m_byNameSettings = new ByNameInputMappingSettings[0];

    @Widget(title = "Type",
        description = "Columns that match the given database type will be mapped to the specified KNIME type.")
    @ArrayWidget(addButtonText = "Add type", elementTitle = "Type")
    @Layout(DBConnectorNodeInputMapping.MappingByType.class)
    @ValueReference(ByTypeRef.class)
    ByTypeInputMappingSettings[] m_byTypeSettings = new ByTypeInputMappingSettings[0];

    void setDefaultValues(final DBType dbType) {
        final var mappingService = DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType);
        final var defaultMapping =
            mappingService.createDefaultMappingConfiguration(DataTypeMappingDirection.EXTERNAL_TO_KNIME);

        this.m_byNameSettings = new ByNameInputMappingSettings[0];

        this.m_byTypeSettings = defaultMapping.getTypeRules().stream()
            .sorted((r1, r2) -> r1.getExternalType().getName().compareTo(r2.getExternalType().getName()))
            .map(rule -> new ByTypeInputMappingSettings(rule.getExternalType().getName(),
                String.format("%s;%s", rule.getProductionPath().getProducerFactory().getIdentifier(),
                    rule.getProductionPath().getConverterFactory().getIdentifier())))
            .toArray(ByTypeInputMappingSettings[]::new);

    }

    /**
     * @return the byNameSettings
     */
    public ByNameInputMappingSettings[] getByNameSettings() {
        return m_byNameSettings;
    }

    /**
     * @return the byTypeSettings
     */
    public ByTypeInputMappingSettings[] getByTypeSettings() {
        return m_byTypeSettings;
    }

    interface ByTypeRef extends Reference<ByTypeInputMappingSettings[]> {
    }

    /**
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    public static final class ByNameInputMappingSettings implements WidgetGroup, PersistableSettings {

        ByNameInputMappingSettings() {

        }

        public ByNameInputMappingSettings(final FilterType filterType, final String fromColName,
            final String fromColType, final String toColType) {
            this.m_filterType = filterType;
            this.m_fromColName = fromColName;
            this.m_fromColType = fromColType;
            this.m_toColType = toColType;
        }

        @Widget(title = "Column selection type", description = "") //TODO add description
        @ValueSwitchWidget
        FilterType m_filterType = FilterType.MANUAL;

        @Widget(title = "Column name", description = "") //TODO add description
        @TextInputWidget
        String m_fromColName = "";

        @Widget(title = "Database type", description = "") //TODO add description
        @ChoicesProvider(SQLTypeChoicesProvider.class)
        @ValueReference(ByNameInputMappingSettings.FromColTypeRef.class)
        String m_fromColType;

        @Widget(title = "Mapping to", description = "") //TODO add description
        @ChoicesProvider(ToKnimeTypeByNameChoicesProvider.class)
        @ValueProvider(value = ByNameInputToColTypeValueProvider.class)
        @Persistor(ProductionPathPersistor.class)
        String m_toColType;

        interface FromColTypeRef extends Reference<String> {
        }

        /**
         * @return the filterType
         */
        public FilterType getFilterType() {
            return m_filterType;
        }

        /**
         * @return the fromColName
         */
        public String getFromColName() {
            return m_fromColName;
        }

        /**
         * @return the fromColType
         */
        public String getFromColType() {
            return m_fromColType;
        }

        /**
         * @return the toColType
         */
        public String getToColType() {
            return m_toColType;
        }

    }

    /**
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    public static final class ByTypeInputMappingSettings implements WidgetGroup, PersistableSettings {

        ByTypeInputMappingSettings() {

        }

        public ByTypeInputMappingSettings(final String fromType, final String toType) {
            this.m_fromType = fromType;
            this.m_toType = toType;
        }

        @Widget(title = "From type", description = "") //TODO add description
        @ChoicesProvider(DynamicSQLTypeChoicesProvider.class)
        @ValueReference(ByTypeInputMappingSettings.FromColTypeRef.class)
        String m_fromType;

        @Widget(title = "To type", description = "") //TODO add description
        @ChoicesProvider(ToKnimeTypeByTypeChoicesProvider.class)
        @ValueProvider(value = ByTypeInputToColTypeValueProvider.class)
        @Persistor(ProductionPathPersistor.class)
        String m_toType;

        interface FromColTypeRef extends Reference<String> {
        }

        /**
         * @return the fromType
         */
        public String getFromType() {
            return m_fromType;
        }

        /**
         * @return the toType
         */
        public String getToType() {
            return m_toType;
        }

    }

    static final class ByNameInputToColTypeValueProvider implements NullStringProvider {

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeOnValueChange(ByNameInputMappingSettings.FromColTypeRef.class);
        }
    }

    static final class ByTypeInputToColTypeValueProvider implements NullStringProvider {

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeOnValueChange(ByTypeInputMappingSettings.FromColTypeRef.class);
        }
    }

    static class SQLTypeChoicesProvider implements StringChoicesProvider {
        protected Supplier<String> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.getValueSupplier(DBTypeRef.class);
            initializer.computeBeforeOpenDialog();
            initializer.computeOnValueChange(RefreshRef.class);
        }

        @Override
        public List<StringChoice> computeState(final DefaultNodeSettingsContext context) {
            final var dbType = DBTypeRegistry.getInstance().getRegisteredDBType(this.m_dbType.get());
            if (dbType.isEmpty()) {
                return List.of();
            }
            final var mappingService = DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType.get());
            return getSQLTypes(mappingService).sorted((t1, t2) -> t1.getName().compareTo(t2.getName()))
                .map(type -> new StringChoice(mappingService.convertExternalTypeToString(type), type.getName()))
                .toList();
        }

        protected Stream<SQLType> getSQLTypes(final DBTypeMappingService<?, ?> mappingService) {
            return mappingService.getExternalSourceTypes().stream();
        }
    }

    //TODO Should be removed when UIEXT-1596 is Done
    static final class DynamicSQLTypeChoicesProvider extends SQLTypeChoicesProvider {
        private Supplier<String> m_fromType;

        private Supplier<ByTypeInputMappingSettings[]> m_byTypeInputSettings;

        @Override
        public void init(final StateProviderInitializer initializer) {
            super.init(initializer);
            this.m_fromType = initializer.getValueSupplier(ByTypeInputMappingSettings.FromColTypeRef.class);
            this.m_byTypeInputSettings = initializer.computeFromValueSupplier(ByTypeRef.class);
        }

        @Override
        protected Stream<SQLType> getSQLTypes(final DBTypeMappingService<?, ?> mappingService) {
            final var existingTypes = Arrays.stream(this.m_byTypeInputSettings.get()).map(setting -> setting.m_fromType)
                .filter(type -> !type.equals(this.m_fromType.get())).collect(Collectors.toSet());
            return mappingService.getExternalSourceTypes().stream()
                .filter(type -> !existingTypes.contains(type.getName()));
        }
    }

    static final class ToKnimeTypeByNameChoicesProvider
        extends ToKnimeTypeChoicesProvider<ByNameInputMappingSettings.FromColTypeRef> {

        ToKnimeTypeByNameChoicesProvider() {
            super(ByNameInputMappingSettings.FromColTypeRef.class, RefreshRef.class);
        }

    }

    static final class ToKnimeTypeByTypeChoicesProvider
        extends ToKnimeTypeChoicesProvider<ByTypeInputMappingSettings.FromColTypeRef> {

        ToKnimeTypeByTypeChoicesProvider() {
            super(ByTypeInputMappingSettings.FromColTypeRef.class, RefreshRef.class);
        }

    }
}
