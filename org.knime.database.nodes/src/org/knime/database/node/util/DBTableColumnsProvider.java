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
 *   2025 (KNIME AG): created
 */
package org.knime.database.node.util;

import java.sql.SQLException;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.StreamSupport;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.node.webui.dbtableselection.DBTableSelection.SchemaNameValueRef;
import org.knime.database.node.webui.dbtableselection.DBTableSelection.TableNameValueRef;
import org.knime.database.node.webui.dbtableselection.DBTableSelectionWidgetUtil;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.widget.choices.ColumnChoicesProvider;

/**
 * A {@link ColumnChoicesProvider} that fetches columns from the database for the table currently selected in a
 * {@link org.knime.database.node.webui.dbtableselection.DBTableSelection} widget. Returns an empty list when no valid
 * session is connected or no table has been selected yet.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 *
 * @since 5.12
 */
public final class DBTableColumnsProvider implements ColumnChoicesProvider {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBTableColumnsProvider.class);

    private Supplier<String> m_tableName;

    private Supplier<String> m_schemaName;

    @Override
    public void init(final StateProviderInitializer initializer) {
        initializer.computeBeforeOpenDialog();
        m_tableName = initializer.computeFromValueSupplier(TableNameValueRef.class);
        m_schemaName = initializer.computeFromValueSupplier(SchemaNameValueRef.class);
    }

    @Override
    public List<DataColumnSpec> columnChoices(final NodeParametersInput context) {
        final var inSpecs = context.getInPortSpecs();
        final var dbPortOpt = DBTableSelectionWidgetUtil.findDBInSpec(inSpecs);
        if (dbPortOpt.isEmpty() || !dbPortOpt.get().isSessionExists()) {
            return List.of();
        }

        final var tableName = m_tableName.get();
        if (tableName == null || tableName.isBlank()) {
            return List.of();
        }

        final var dbPort = dbPortOpt.get();
        final var session = dbPort.getDBSession();
        final var schemaName = m_schemaName.get();
        final var effectiveSchema = (schemaName == null || schemaName.isBlank()) ? null : schemaName;

        try {
            final var table = new DefaultDBTable(tableName, effectiveSchema);
            final var query = session.getDialect().dataManipulation().createSelectStatement(table);
            final var mappingService = DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
            final var externalToKnime = dbPort.getExternalToKnimeTypeMapping().resolve(mappingService,
                DataTypeMappingDirection.EXTERNAL_TO_KNIME);
            final var dataObject = session.getAgent(org.knime.database.agent.metadata.DBMetadataReader.class)
                .getDBDataObject(new ExecutionMonitor(), query, externalToKnime);
            return StreamSupport.stream(dataObject.getKNIMETableSpec().spliterator(), false).toList();
        } catch (final CanceledExecutionException | InvalidSettingsException | SQLException e) {
            LOGGER.debug("Could not fetch columns for table " + tableName, e);
            return List.of();
        }
    }
}
