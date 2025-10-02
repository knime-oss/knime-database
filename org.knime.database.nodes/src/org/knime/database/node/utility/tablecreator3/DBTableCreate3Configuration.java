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
 *   Oct 6, 2025 (Paul Baernreuther): created
 */
package org.knime.database.node.utility.tablecreator3;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.InvalidSettingsException;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.utility.tablecreator3.BaseColumnsParameters.ColumnsParameters;
import org.knime.database.node.utility.tablecreator3.BaseKeysParameters.KeysParameters;
import org.knime.database.node.utility.tablecreator3.DBTableCreate3NodeParameters.DynamicKeysParameters;
import org.knime.database.port.DBPortObject;

/**
 * Caches computed columns and keys for given configuration within the {@link DBTableCreate3NodeModel} .
 *
 * @author Paul Baernreuther
 */
class DBTableCreate3Configuration {

    private final DataTableSpec m_tableSpec;

    private final DBPortObject m_dbPortObject;

    private final DBTypeMappingService<?, ?> m_mappingService;

    private final boolean m_useDynamic;

    private final ColumnsParameters[] m_columns;

    private final DynamicTypeParameters m_dynamicTypeParameters;

    private final KeysParameters[] m_keys;

    private final DynamicKeysParameters[] m_dynamicKeysParameters;

    private ColumnsParameters[] m_cachedColumns;

    private KeysParameters[] m_cachedKeys;

    DBTableCreate3Configuration(final DataTableSpec tableSpec, final DBPortObject dbPortObject,
        final DBTypeMappingService<?, ?> mappingService, final boolean useDynamic, final ColumnsParameters[] columns,
        final DynamicTypeParameters dynamicTypeParameters, final KeysParameters[] keys,
        final DynamicKeysParameters[] dynamicKeysParameters) {
        m_tableSpec = tableSpec;
        m_dbPortObject = dbPortObject;
        m_mappingService = mappingService;
        m_useDynamic = useDynamic;
        m_columns = columns;
        m_dynamicTypeParameters = dynamicTypeParameters;
        m_keys = keys;
        m_dynamicKeysParameters = dynamicKeysParameters;
    }

    ColumnsParameters[] getColumns() throws InvalidSettingsException {
        if (m_cachedColumns == null) {
            m_cachedColumns = DBTableCreate3Util.getColumns(m_tableSpec, m_dbPortObject, m_mappingService, m_useDynamic,
                m_columns, m_dynamicTypeParameters);
        }
        return m_cachedColumns;
    }

    KeysParameters[] getKeys() throws InvalidSettingsException {
        if (m_cachedKeys == null) {
            m_cachedKeys = DBTableCreate3Util.getKeys(m_useDynamic, m_keys, m_dynamicKeysParameters, getColumns());
        }
        return m_cachedKeys;
    }

}
