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
 *   19 Sept 2025 (Robin Gerling): created
 */
package org.knime.database.node.utility.tablecreator3;

import java.sql.SQLType;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.utility.tablecreator.util.PatternUtil;
import org.knime.database.node.utility.tablecreator3.BaseColumnsParameters.ColumnsParameters;
import org.knime.database.node.utility.tablecreator3.BaseKeysParameters.KeysParameters;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeParameters.DynamicKeysParameters;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeParameters.RegexOrWildcard;
import org.knime.database.port.DBPortObject;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Utility class specifying common functionality used in the {@link DBTableCreate3NodeModel} and
 * {@link DBTableCreate3NodeModelParameters}.
 *
 * @author Robin Gerling
 */
final class DBTableCreate3Util {

    private DBTableCreate3Util() {
        // Util
    }

    static ColumnsParameters[] getColumns(final DataTableSpec spec, final DBPortObject dbPortObject,
        final DBTypeMappingService<?, ?> mappingService, final boolean useDynamic, final ColumnsParameters[] columns,
        final DynamicTypeParameters dynamicSettings) throws InvalidSettingsException {
        if (!useDynamic || spec == null) {
            return columns;
        }
        final List<ColumnsParameters> columnElements = new ArrayList<>();
        final var knimeToExternal = dbPortObject.getKnimeToExternalTypeMapping().resolve(mappingService,
            DataTypeMappingDirection.KNIME_TO_EXTERNAL);
        final var consumptionPaths = knimeToExternal.getConsumptionPathsFor(spec);
        for (int colIdx = 0; colIdx < spec.getNumColumns(); colIdx++) {
            final var colSpec = spec.getColumnSpec(colIdx);
            final var name = colSpec.getName();
            boolean isMatched = false;
            String sqlType = null;
            boolean notNull = false;

            for (final var elem : dynamicSettings.m_nameBasedMapping) {
                final var pattern = PatternUtil.compile(elem.m_namePattern, elem.m_filterType == RegexOrWildcard.REGEX,
                    Pattern.CASE_INSENSITIVE);
                final var matcher = pattern.matcher(name);
                if (matcher.matches()) {
                    sqlType = elem.m_sqlType;
                    notNull = elem.m_notNull;
                    isMatched = true;
                    break;
                }
            }

            if (!isMatched) { // No match on name-based mapping, try to look at Knime-based mapping
                for (final var elem : dynamicSettings.m_knimeBasedMapping) {
                    final var colType = colSpec.getType();
                    final var elementType = elem.m_knimeType;
                    if (elementType != null && elementType.equals(colType)) {
                        sqlType = elem.m_sqlType;
                        notNull = elem.m_notNull;
                        isMatched = true;
                        break;
                    }
                }
            }

            if (!isMatched) { // No match on name-based and knime-based mapping, use default value from type mapping
                final var consumptionPath = consumptionPaths[colIdx];
                sqlType =
                    mappingService.getColumnType((SQLType)consumptionPath.getConsumerFactory().getDestinationType());
            }

            final var elem = new ColumnsParameters(name, sqlType, notNull);
            columnElements.add(elem);
        }
        return columnElements.toArray(ColumnsParameters[]::new);

    }

    static KeysParameters[] getKeys(final boolean useDynamic, final KeysParameters[] keysParameters,
        final DynamicKeysParameters[] dynamicKeysParameters, final BaseColumnsParameters[] columnSettings) {
        if (!useDynamic) {
            return keysParameters;
        }
        final List<KeysParameters> keyElements = new ArrayList<>();
        for (final DynamicKeysParameters elem : dynamicKeysParameters) {
            // Looking for columns that match the search pattern
            final Set<String> columns = new HashSet<>();
            final var searchPattern = elem.m_namePattern;
            final var pattern = PatternUtil.compile(searchPattern, elem.m_filterType == RegexOrWildcard.REGEX,
                Pattern.CASE_INSENSITIVE);
            for (final var col : columnSettings) {
                final var m = pattern.matcher(col.m_columnName);
                if (m.matches()) {
                    columns.add(col.m_columnName);
                }
            }

            // Add a new key if there is at least one column that matches the search pattern
            if (!columns.isEmpty()) {
                final var newElem =
                    new KeysParameters(elem.m_keyName, columns.toArray(String[]::new), elem.m_primaryKey);
                keyElements.add(newElem);
            }
        }

        return keyElements.toArray(KeysParameters[]::new);
    }
}
