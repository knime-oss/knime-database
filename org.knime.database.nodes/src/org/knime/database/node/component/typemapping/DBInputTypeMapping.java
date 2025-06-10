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
package org.knime.database.node.component.typemapping;

import java.sql.SQLType;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings.DefaultNodeSettingsContext;
import org.knime.core.webui.node.dialog.defaultdialog.layout.WidgetGroup;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.PersistableSettings;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.Persistor;
import org.knime.core.webui.node.dialog.defaultdialog.widget.TextInputWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.ValueSwitchWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Widget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.ChoicesProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.StringChoice;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.StringChoicesProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Reference;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.StateProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.ValueProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.ValueReference;
import org.knime.database.DBType;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.component.typemapping.DBTypeMappingPersistorUtils.ProductionPathPersistor;
import org.knime.database.node.component.typemapping.DBTypeMappingUtils.FilterType;
import org.knime.database.node.component.typemapping.DBTypeMappingUtils.ToKnimeTypeChoicesProvider;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
public final class DBInputTypeMapping {

    private DBInputTypeMapping() {
        // Utility class
    }



    /**
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    public abstract static class SQLTypeChoicesProvider implements StringChoicesProvider {

        @Override
        public List<StringChoice> computeState(final DefaultNodeSettingsContext context) {
            final var dbType = getDBType(context);
            if (dbType.isEmpty()) {
                return List.of();
            }
            final var mappingService = DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType.get());
            return getSQLTypes(mappingService).sorted((t1, t2) -> t1.getName().compareTo(t2.getName()))
                .map(type -> new StringChoice(mappingService.convertExternalTypeToString(type), type.getName()))
                .toList();
        }

        /**
         * @param context
         * @return the DB type optionally.
         */
        protected abstract Optional<DBType> getDBType(DefaultNodeSettingsContext context);

        /**
         * @param mappingService
         * @return a stream of SQL types.
         */
        protected Stream<SQLType> getSQLTypes(final DBTypeMappingService<?, ?> mappingService) {
            return mappingService.getExternalSourceTypes().stream();
        }
    }

    interface InputMappingSettings extends WidgetGroup, PersistableSettings {
        /**
         * @return the fromType
         */
        String getFromType();

        /**
         * @return the toType
         */
        String getToType();

        /**
         * @param mappingService
         * @return a production path from this mapping.
         * @throws InvalidSettingsException
         */
        default ProductionPath
            getProductionPath(final DBTypeMappingService<? extends DBSource, ? extends DBDestination> mappingService)
                throws InvalidSettingsException {
            return mappingService.getProductionPathsFor(mappingService.convertStringToExternalType(getFromType()))
                .stream()
                .filter(cpath -> String.format("%s;%s", cpath.getProducerFactory().getIdentifier(),
                    cpath.getConverterFactory().getIdentifier()).equals(getToType()))
                .findFirst().orElseThrow(
                    () -> new InvalidSettingsException(String.format("No production path found for %s", getToType())));
        }
    }

    /**
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    public static final class ByNameInputMappingSettings implements InputMappingSettings {

        ByNameInputMappingSettings() {

        }

        /**
         * @param filterType
         * @param fromColName
         * @param fromColType
         * @param toColType
         */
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
        @ValueReference(FromColRef.class)
        String m_fromColName = "";

        @Widget(title = "Database type", description = "") //TODO add description
        @Modification.WidgetReference(FromColTypeRef.class)
        @ValueReference(FromColTypeRef.class)
        String m_fromColType;

        @Widget(title = "Mapping to", description = "") //TODO add description
        @Modification.WidgetReference(ToColTypeRef.class)
        @Persistor(ProductionPathPersistor.class)
        String m_toColType;

        /**
         *
         * @author Martin Sillye, TNG Technology Consulting GmbH
         */
        public interface FromColTypeRef extends Reference<String>, Modification.Reference {
        }

        /**
         *
         * @author Martin Sillye, TNG Technology Consulting GmbH
         */
        public interface FromColRef extends Reference<String> {

        }

        /**
         *
         * @author Martin Sillye, TNG Technology Consulting GmbH
         */
        public interface ToColTypeRef extends Modification.Reference {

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
        @Override
        public String getFromType() {
            return m_fromColType;
        }

        /**
         * @return the toColType
         */
        @Override
        public String getToType() {
            return m_toColType;
        }

        /**
         * Use this Modifier to set up the ByNameInputMappingSettings.
         *
         * @author Martin Sillye, TNG Technology Consulting GmbH
         */
        public abstract static class ByNameInputMappingModification implements WidgetGroup.Modifier {

            @Override
            public void modify(final WidgetGroupModifier group) {
                final var fromChoices = getFromColTypeChoicesProvider();
                if (fromChoices.isPresent()) {
                    group.find(FromColTypeRef.class).addAnnotation(ChoicesProvider.class).withValue(fromChoices.get())
                        .modify();
                }
                final var toChoices = getToColTypeChoicesProvider();
                if (toChoices.isPresent()) {
                    group.find(ToColTypeRef.class).addAnnotation(ChoicesProvider.class).withValue(toChoices.get())
                        .modify();
                }
                final var toValue = getToColTypeValueProvider();
                if (toValue.isPresent()) {
                    group.find(ToColTypeRef.class).addAnnotation(ValueProvider.class).withValue(toValue.get()).modify();
                }
            }

            /**
             * @return optionally a StringChoicesProvider to the Database type (fromColType) field.
             */
            protected abstract Optional<Class<? extends StringChoicesProvider>> getFromColTypeChoicesProvider();

            /**
             * @return optionally a StringChoicesProvider to the Mapping to (toColType) field.
             */
            protected abstract Optional<Class<? extends StringChoicesProvider>> getToColTypeChoicesProvider();

            /**
             * @return optionally a StateProvider to be used as ValueProvider on the Mapping to (toColType) field.
             */
            protected abstract Optional<Class<? extends StateProvider<String>>> getToColTypeValueProvider();

        }

        /**
         *
         * @author Martin Sillye, TNG Technology Consulting GmbH
         */
        public abstract static class AbstractByNameToColChoicesProvider
            extends ToKnimeTypeChoicesProvider<ByNameInputMappingSettings.FromColTypeRef> {

            /**
             *
             */
            protected AbstractByNameToColChoicesProvider() {
                super(FromColTypeRef.class);
            }

        }

    }

    /**
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    public static final class ByTypeInputMappingSettings implements InputMappingSettings {

        ByTypeInputMappingSettings() {

        }

        /**
         * @param fromType
         * @param toType
         */
        public ByTypeInputMappingSettings(final String fromType, final String toType) {
            this.m_fromType = fromType;
            this.m_toType = toType;
        }

        @Widget(title = "From type", description = "") //TODO add description
        @ValueReference(FromColTypeRef.class)
        @Modification.WidgetReference(FromColTypeRef.class)
        String m_fromType;

        @Widget(title = "To type", description = "") //TODO add description
        @Persistor(ProductionPathPersistor.class)
        @Modification.WidgetReference(ToColTypeRef.class)
        String m_toType;

        /**
         *
         * @author Martin Sillye, TNG Technology Consulting GmbH
         */
        public interface FromColTypeRef extends Reference<String>, Modification.Reference {
        }

        /**
         *
         * @author Martin Sillye, TNG Technology Consulting GmbH
         */
        public interface ToColTypeRef extends Modification.Reference {
        }

        /**
         * @return the fromType
         */
        @Override
        public String getFromType() {
            return m_fromType;
        }

        /**
         * @return the toType
         */
        @Override
        public String getToType() {
            return m_toType;
        }

        /**
         * Use this Modifier to set up the ByTypeInputMappingSettings.
         *
         * @author Martin Sillye, TNG Technology Consulting GmbH
         */
        public abstract static class ByTypeInputMappingModification implements WidgetGroup.Modifier {

            @Override
            public void modify(final WidgetGroupModifier group) {
                final var fromChoices = getFromColTypeChoicesProvider();
                if (fromChoices.isPresent()) {
                    group.find(FromColTypeRef.class).addAnnotation(ChoicesProvider.class).withValue(fromChoices.get())
                        .modify();
                }
                final var toChoices = getToColTypeChoicesProvider();
                if (toChoices.isPresent()) {
                    group.find(ToColTypeRef.class).addAnnotation(ChoicesProvider.class).withValue(toChoices.get())
                        .modify();
                }
                final var toValue = getToColTypeValueProvider();
                if (toValue.isPresent()) {
                    group.find(ToColTypeRef.class).addAnnotation(ValueProvider.class).withValue(toValue.get()).modify();
                }
            }

            /**
             * @return optionally a StringChoicesProvider to the From type (fromType) field.
             */
            protected abstract Optional<Class<? extends StringChoicesProvider>> getFromColTypeChoicesProvider();

            /**
             * @return optionally a StringChoicesProvider to the To type (toType) field.
             */
            protected abstract Optional<Class<? extends StringChoicesProvider>> getToColTypeChoicesProvider();

            /**
             * @return optionally a StateProvider to be used as ValueProvider on the To type (toType) field.
             */
            protected abstract Optional<Class<? extends StateProvider<String>>> getToColTypeValueProvider();

        }

        /**
         *
         * @author Martin Sillye, TNG Technology Consulting GmbH
         */
        public abstract static class AbstractByTypeToColChoicesProvider
            extends ToKnimeTypeChoicesProvider<ByTypeInputMappingSettings.FromColTypeRef> {

            protected AbstractByTypeToColChoicesProvider() {
                super(FromColTypeRef.class);
            }

        }

        //TODO Should be removed when UIEXT-1596 is Done
        /**
         *
         * @author Martin Sillye, TNG Technology Consulting GmbH
         */
        public abstract static class DynamicSQLTypeChoicesProvider extends SQLTypeChoicesProvider {

            private Supplier<String> m_currentValue;

            @Override
            public void init(final StateProviderInitializer initializer) {
                this.m_currentValue = initializer.getValueSupplier(FromColTypeRef.class);
                super.init(initializer);
            }

            @Override
            protected Stream<SQLType> getSQLTypes(final DBTypeMappingService<?, ?> mappingService) {
                final var existingTypes = Arrays.stream(getByTypeInputSettings()).map(setting -> setting.getFromType())
                    .filter(type -> type != null && !type.equals(this.m_currentValue.get()))
                    .collect(Collectors.toSet());
                return mappingService.getExternalSourceTypes().stream()
                    .filter(type -> !existingTypes.contains(type.getName()));
            }

            /**
             * @return an array of ByTypeInputMappingSettings
             */
            protected abstract ByTypeInputMappingSettings[] getByTypeInputSettings();
        }
    }
}
