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

package org.knime.database.node.manipulation.groupby;

import java.util.Optional;

import org.knime.base.node.preproc.groupby.common.ColumnNamePolicyParameters;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.webui.node.dialog.defaultdialog.internal.widget.PersistWithin.PersistEmbedded;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Modification;
import org.knime.database.node.manipulation.groupby.common.DataTypeAggregationParameters;
import org.knime.database.node.manipulation.groupby.common.LegacyStringFilterRef;
import org.knime.database.node.manipulation.groupby.common.ManualAggregationParameters;
import org.knime.database.node.manipulation.groupby.common.PatternAggregationParameters;
import org.knime.database.node.util.AllDBColumnsProvider;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.migration.LoadDefaultsForAbsentFields;
import org.knime.node.parameters.persistence.NodeParametersPersistor;
import org.knime.node.parameters.persistence.Persist;
import org.knime.node.parameters.persistence.Persistor;
import org.knime.node.parameters.persistence.legacy.LegacyStringFilter;
import org.knime.node.parameters.persistence.legacy.LegacyStringFilter.ColumnBasedExclListProvider;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.widget.OptionalWidget;
import org.knime.node.parameters.widget.choices.ChoicesStateProvider;
import org.knime.node.parameters.widget.choices.TypedStringChoice;
import org.knime.node.parameters.widget.message.TextMessage;
import org.knime.node.parameters.widget.message.TextMessage.MessageType;

/**
 * Node parameters for DB GroupBy.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
@LoadDefaultsForAbsentFields
final class DBGroupByNodeParameters implements NodeParameters {

    @TextMessage(NoDBSessionMessageProvider.class)
    Void m_noDBSessionMessage;

    @Persist(configKey = DBGroupByConfig.CFG_GROUP_BY_COLUMNS)
    @Modification(GroupByColumnsModification.class)
    @ValueReference(LegacyStringFilterRef.class)
    LegacyStringFilter m_groupByColumns = new LegacyStringFilter(new String[0], new String[0]);

    static final class ExclListProvider extends ColumnBasedExclListProvider {

        @Override
        public Class<? extends ChoicesStateProvider<TypedStringChoice>> getChoicesProviderClass() {
            return AllDBColumnsProvider.class;
        }

    }

    static final class GroupByColumnsModification extends LegacyStringFilter.LegacyStringFilterModification {
        GroupByColumnsModification() {
            super(false, "Group columns", """
                    Select one or more column(s) according to which the group(s)
                    is/are created.
                    """, "Group column(s)", "Available column(s)", AllDBColumnsProvider.class, ExclListProvider.class);
        }
    }

    @PersistEmbedded
    ManualAggregationParameters m_manualAggregationParameters = new ManualAggregationParameters();

    @PersistEmbedded
    PatternAggregationParameters m_patternAggregationParameters = new PatternAggregationParameters();

    @PersistEmbedded
    DataTypeAggregationParameters m_dataTypeAggregationParameters = new DataTypeAggregationParameters();

    @PersistEmbedded
    ColumnNamePolicyParameters m_columnNamePolicyParameters = new ColumnNamePolicyParameters();

    @Widget(title = "Add COUNT(*) column", description = """
            If enabled, an additional column containing the count of rows per group
            (i.e., <tt>COUNT(*)</tt>) will be added to the output table.
            """)
    @OptionalWidget(defaultProvider = DefaultCountStarProvider.class)
    @Persistor(CountStarPersistor.class)
    Optional<String> m_countStarColName = Optional.empty();

    private static final class DefaultCountStarProvider implements OptionalWidget.DefaultValueProvider<String> {

        @Override
        public String computeState(final NodeParametersInput parametersInput) {
            return "COUNT(*)";
        }
    }

    private static final class NoDBSessionMessageProvider implements StateProvider<Optional<TextMessage.Message>> {

        @Override
        public void init(final StateProviderInitializer initializer) {
            initializer.computeAfterOpenDialog();
        }

        @Override
        public Optional<TextMessage.Message> computeState(final NodeParametersInput context) {
            final var spec = context.getInPortSpec(0).orElse(null);
            // we cannot distinguish the case that there is no input connection (unconnected port)
            // and that the upstream node is not propagating a spec (e.g. because it does not know the output table spec
            // yet)
            if (spec == null) {
                return Optional.of(new TextMessage.Message("Live database connection required",
                    "To configure the node, a live database connection is required. If the input port is not already"
                        + "connected, connect a DB Table port and execute the upstream nodes to establish a "
                        + "live database connection.",
                    MessageType.WARNING));
            }
            if (spec instanceof DBDataPortObjectSpec dbSpec && !dbSpec.isSessionExists()) {
                return Optional.of(new TextMessage.Message("No live database session available",
                    "The connected database session is not available. Execute the upstream nodes.",
                    MessageType.WARNING));
            }

            // this should not happen, because incompatible ports should not be connectable
            // so we do not have to show a message
            return Optional.empty();
        }
    }

    private static final class CountStarPersistor implements NodeParametersPersistor<Optional<String>> {

        private static final String CFG_ADD_COUNT_STAR = "addCountStar";

        private static final String CFG_COUNT_STAR_COL_NAME = "countStarColName";

        @Override
        public Optional<String> load(final NodeSettingsRO settings) throws InvalidSettingsException {
            final var isAddCountStar = settings.getBoolean(CFG_ADD_COUNT_STAR);
            if (!isAddCountStar) {
                return Optional.empty();
            }
            return Optional.ofNullable(settings.getString(CFG_COUNT_STAR_COL_NAME));
        }

        @Override
        public void save(final Optional<String> colName, final NodeSettingsWO settings) {
            if (colName.isPresent()) {
                settings.addBoolean(CFG_ADD_COUNT_STAR, true);
                settings.addString(CFG_COUNT_STAR_COL_NAME, colName.get());
            } else {
                settings.addBoolean(CFG_ADD_COUNT_STAR, false);
                // the node model expects this key to be present
                settings.addString(CFG_COUNT_STAR_COL_NAME, null);
            }
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][] { new String[] { CFG_ADD_COUNT_STAR }, new String[] { CFG_COUNT_STAR_COL_NAME } };
        }

    }
}
