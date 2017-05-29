/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   01.05.2017 (koetter): created
 */
package org.knime.database.types.converter;

import java.sql.JDBCType;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataType;
import org.knime.core.data.DataValue;
import org.knime.core.node.port.database.DatabaseConnectionSettings;
import org.knime.database.types.DBTypeConverterFactory;
import org.knime.database.types.KNIME2DBTypeConverter;
import org.knime.database.types.converter.helper.AbstractKNIME2DBTypeConverter;

/**
 *
 * @author Tobias Koetter, KNIME.com
 */
public class DefaultKNIME2DBTypeConverter extends AbstractKNIME2DBTypeConverter<DataValue> {

    /**Default instance.*/
    public static final DefaultKNIME2DBTypeConverter INSTANCE = new DefaultKNIME2DBTypeConverter();

    /**
     * Constructor.
     */
    public DefaultKNIME2DBTypeConverter() {
        super("Default converter (legacy)", DBTypeConverterFactory.V_3_3_0, DataType.getType(DataCell.class),
            JDBCType.VARCHAR);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public KNIME2DBTypeConverter getConverter(final DatabaseConnectionSettings con, final DataType knimeType) {
        return super.getConverter(con, knimeType);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void writeNonNullValue(final PreparedStatement stmt, final int parameterIndex, final DataValue value) throws SQLException {
        stmt.setObject(parameterIndex, value.toString());
    }
}
