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

import java.util.Optional;
import java.util.function.Supplier;

import org.knime.core.data.DataType;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings.DefaultNodeSettingsContext;
import org.knime.core.webui.node.dialog.defaultdialog.layout.After;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Layout;
import org.knime.core.webui.node.dialog.defaultdialog.layout.Section;
import org.knime.core.webui.node.dialog.defaultdialog.layout.WidgetGroup;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.PersistableSettings;
import org.knime.core.webui.node.dialog.defaultdialog.widget.ArrayWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Widget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.StringChoicesProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Reference;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.StateProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.ValueReference;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.node.component.typemapping.DBInputTypeMapping.ByNameInputMappingSettings;
import org.knime.database.node.component.typemapping.DBInputTypeMapping.ByNameInputMappingSettings.AbstractByNameToColChoicesProvider;
import org.knime.database.node.component.typemapping.DBInputTypeMapping.ByNameInputMappingSettings.ByNameInputMappingModification;
import org.knime.database.node.component.typemapping.DBInputTypeMapping.ByTypeInputMappingSettings;
import org.knime.database.node.component.typemapping.DBInputTypeMapping.ByTypeInputMappingSettings.AbstractByTypeToColChoicesProvider;
import org.knime.database.node.component.typemapping.DBInputTypeMapping.ByTypeInputMappingSettings.ByTypeInputMappingModification;
import org.knime.database.node.component.typemapping.DBInputTypeMapping.ByTypeInputMappingSettings.DynamicSQLTypeChoicesProvider;
import org.knime.database.node.component.typemapping.DBInputTypeMapping.SQLTypeChoicesProvider;
import org.knime.database.node.connector.component.DBConnectorNodeMappingUtils.NullStringProvider;
import org.knime.database.node.connector.component.DBTypeUtils.DBTypeRef;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Input type mapping {@link WidgetGroup} that can be used to define mapping from SQL types to Knime {@link DataType}.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.6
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
    @Modification(ByNameModification.class)
    ByNameInputMappingSettings[] m_byNameSettings = new ByNameInputMappingSettings[0];

    static final class ByNameModification extends ByNameInputMappingModification {

        @Override
        protected Optional<Class<? extends StringChoicesProvider>> getFromColTypeChoicesProvider() {
            return Optional.of(RefreshSQLTypeChoicesProvider.class);
        }

        @Override
        protected Optional<Class<? extends StringChoicesProvider>> getToColTypeChoicesProvider() {
            return Optional.of(RefreshByNameToColChoicesProvider.class);
        }

        @Override
        protected Optional<Class<? extends StateProvider<String>>> getToColTypeValueProvider() {
            return Optional.of(ByNameInputToColTypeValueProvider.class);
        }

    }

    static final class RefreshByNameToColChoicesProvider extends AbstractByNameToColChoicesProvider {

        RefreshByNameToColChoicesProvider() {
            super();
        }

        private Supplier<String> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeOnValueChange(RefreshRef.class);
            this.m_dbType = initializer.getValueSupplier(DBTypeRef.class);
            super.init(initializer);
        }

        @Override
        protected Optional<DBType> getDBType(final DefaultNodeSettingsContext context) {
            return DBTypeRegistry.getInstance().getRegisteredDBType(this.m_dbType.get());
        }

    }

    @Widget(title = "Type",
        description = "Columns that match the given database type will be mapped to the specified KNIME type.")
    @ArrayWidget(addButtonText = "Add type", elementTitle = "Type")
    @Layout(DBConnectorNodeInputMapping.MappingByType.class)
    @ValueReference(ByTypeRef.class)
    @Modification(ByTypeModification.class)
    ByTypeInputMappingSettings[] m_byTypeSettings = new ByTypeInputMappingSettings[0];

    static final class ByTypeModification extends ByTypeInputMappingModification {

        @Override
        protected Optional<Class<? extends StringChoicesProvider>> getFromColTypeChoicesProvider() {
            return Optional.of(RefreshDynamicSQLTypeChoicesProvider.class);
        }

        @Override
        protected Optional<Class<? extends StringChoicesProvider>> getToColTypeChoicesProvider() {
            return Optional.of(RefreshByTypeToColChoicesProvider.class);
        }

        @Override
        protected Optional<Class<? extends StateProvider<String>>> getToColTypeValueProvider() {
            return Optional.of(ByTypeInputToColTypeValueProvider.class);
        }

    }

    static final class RefreshByTypeToColChoicesProvider extends AbstractByTypeToColChoicesProvider {

        RefreshByTypeToColChoicesProvider() {
            super();
        }

        private Supplier<String> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeOnValueChange(RefreshRef.class);
            this.m_dbType = initializer.getValueSupplier(DBTypeRef.class);
            super.init(initializer);
        }

        @Override
        protected Optional<DBType> getDBType(final DefaultNodeSettingsContext context) {
            return DBTypeRegistry.getInstance().getRegisteredDBType(this.m_dbType.get());
        }

    }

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

    /**
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    interface ByTypeRef extends Reference<ByTypeInputMappingSettings[]> {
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

    static class RefreshSQLTypeChoicesProvider extends SQLTypeChoicesProvider {

        private Supplier<String> m_dbType;

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeOnValueChange(RefreshRef.class);
            this.m_dbType = initializer.getValueSupplier(DBTypeRef.class);
            super.init(initializer);
        }

        @Override
        protected Optional<DBType> getDBType(final DefaultNodeSettingsContext context) {
            return DBTypeRegistry.getInstance().getRegisteredDBType(this.m_dbType.get());
        }
    }

    static class RefreshDynamicSQLTypeChoicesProvider extends DynamicSQLTypeChoicesProvider {

        private Supplier<String> m_dbType;

        private Supplier<ByTypeInputMappingSettings[]> m_array;

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeOnValueChange(RefreshRef.class);
            this.m_dbType = initializer.getValueSupplier(DBTypeRef.class);
            this.m_array = initializer.computeFromValueSupplier(ByTypeRef.class);
            super.init(initializer);
        }

        @Override
        protected ByTypeInputMappingSettings[] getByTypeInputSettings() {
            return this.m_array.get();
        }

        @Override
        protected Optional<DBType> getDBType(final DefaultNodeSettingsContext context) {
            return DBTypeRegistry.getInstance().getRegisteredDBType(this.m_dbType.get());
        }

    }
}
