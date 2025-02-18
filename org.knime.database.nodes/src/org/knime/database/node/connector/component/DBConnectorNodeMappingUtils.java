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
 *   Feb 18, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.connector.component;

import java.sql.SQLType;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import org.knime.core.data.DataType;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings.DefaultNodeSettingsContext;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.NodeSettingsPersistor;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Label;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.StringChoice;
import org.knime.core.webui.node.dialog.defaultdialog.widget.choices.StringChoicesProvider;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.Reference;
import org.knime.core.webui.node.dialog.defaultdialog.widget.updates.StateProvider;
import org.knime.database.DBTypeRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.5
 */
@SuppressWarnings("restriction")
public final class DBConnectorNodeMappingUtils {

    private DBConnectorNodeMappingUtils() {
        //Utility class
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

    abstract static class ToTypeChoicesProvider<T1, T2 extends Reference<T1>> implements StringChoicesProvider {
        ToTypeChoicesProvider(final Class<T2> ref, final Class<? extends Reference<Void>> refreshRef) {
            this.m_ref = ref;
            this.m_refreshRef = refreshRef;
        }

        private Supplier<String> m_dbType;

        private Supplier<T1> m_fromColType;

        private Class<T2> m_ref;

        private Class<? extends Reference<Void>> m_refreshRef;

        @Override
        public void init(final StateProviderInitializer initializer) {
            this.m_dbType = initializer.getValueSupplier(DBTypeUtils.DBTypeRef.class);
            this.m_fromColType = initializer.computeFromValueSupplier(this.m_ref);
            initializer.computeOnValueChange(m_refreshRef);
            initializer.computeBeforeOpenDialog();
        }

        @Override
        public List<StringChoice> computeState(final DefaultNodeSettingsContext context) {
            final var dbType = DBTypeRegistry.getInstance().getRegisteredDBType(this.m_dbType.get());
            if (this.m_fromColType.get() == null || dbType.isEmpty()) {
                return List.of();
            }
            final var mappingService = DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbType.get());

            return getChoices(mappingService, this.m_fromColType.get());
        }

        protected abstract List<StringChoice> getChoices(DBTypeMappingService<?, ?> mappingService, T1 fromColType);

    }

    abstract static class ToKnimeTypeChoicesProvider<T extends Reference<String>>
        extends ToTypeChoicesProvider<String, T> {

        ToKnimeTypeChoicesProvider(final Class<T> ref, final Class<? extends Reference<Void>> refreshRef) {
            super(ref, refreshRef);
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

    abstract static class ToDBTypeChoicesProvider<T extends Reference<DataType>>
        extends ToTypeChoicesProvider<DataType, T> {

        ToDBTypeChoicesProvider(final Class<T> ref, final Class<? extends Reference<Void>> refreshRef) {
            super(ref, refreshRef);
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

    interface NullStringProvider extends StateProvider<String> {

        @Override
        default String computeState(final DefaultNodeSettingsContext context) {
            return null;
        }
    }

    abstract static class PathPersistor implements NodeSettingsPersistor<String> {

        PathPersistor(final String fromKey, final String toKey) {
            this.m_fromKey = fromKey;
            this.m_toKey = toKey;
        }

        final String m_fromKey;

        final String m_toKey;

        @Override
        public String load(final NodeSettingsRO settings) throws InvalidSettingsException {
            final var from = settings.getString(m_fromKey);
            final var to = settings.getString(m_toKey);
            return String.format("%s;%s", from, to);
        }

        @Override
        public void save(final String obj, final NodeSettingsWO settings) {
            if (obj != null && obj.contains(";")) {
                final var split = obj.split(";");
                settings.addString(m_fromKey, split[0]);
                settings.addString(m_toKey, split[1]);
            }
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{new String[]{m_fromKey}, new String[]{m_toKey}};
        }
    }

    static final class ProductionPathPersistor extends PathPersistor {

        ProductionPathPersistor() {
            super(PRODUCER_FACTORY, CONVERTER_FACTORY);
        }

        static final String PRODUCER_FACTORY = "production_path_producer";

        static final String CONVERTER_FACTORY = "production_path_converter";
    }

    static final class ConsumptionPathPersistor extends PathPersistor {

        ConsumptionPathPersistor() {
            super(CONVERTER_FACTORY, CONSUMER_FACTORY);
        }

        static final String CONSUMER_FACTORY = "consumption_path_consumer";

        static final String CONVERTER_FACTORY = "consumption_path_converter";
    }
}
