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
 *   17.04.2017 (koetter): created
 */
package org.knime.database.types.registry;

import java.sql.ResultSetMetaData;
import java.sql.SQLException;

import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.node.port.database.DatabaseConnectionSettings;
import org.knime.database.types.DB2KNIMETypeConverter;
import org.knime.database.types.KNIME2DBTypeConverter;

/**
 *
 * @noextend Pending API.
 * @noimplement Pending API.
 * @author Tobias Koetter, KNIME.com
 */
public interface DBTypeConverterRegistry {

    /**
     * @param con {@link DatabaseConnectionSettings} that contains additional information  about the db session the
     * converter will be used in
     * @param cellFactory the {@link BinaryObjectCellFactory} to use to create large binary cells
     * @param meta {@link ResultSetMetaData}
     * @param colIdx the index of the column to get the converter for starting at 1!
     * @return the {@link DB2KNIMETypeConverter}
     * @throws SQLException if an exception occurs
     */
    public DB2KNIMETypeConverter getConverter(DatabaseConnectionSettings con, BinaryObjectCellFactory cellFactory,
        ResultSetMetaData meta, int colIdx) throws SQLException;

    /**
     * @param con {@link DatabaseConnectionSettings} that contains additional information  about the db session the
     * converter will be used in
     * @param knimeType the KNIME {@link DataType} to get the converter for
     * @return the {@link DB2KNIMETypeConverter}
     */
    public KNIME2DBTypeConverter getConverter(DatabaseConnectionSettings con, DataType knimeType);

    /**
     * @param con {@link DatabaseConnectionSettings} that contains additional information  about the db session the
     * converter will be used in
     * @param dataTableSpec {@link DataTableSpec} to get the converter for
     * @param dbSchema the database schema name to write to. Might be <code>null</code>.
     * @param dbTable the database table name to write to
     * @return {@link KNIME2DBTypeConverter} for the given {@link DataTableSpec}
     */
    public KNIME2DBTypeConverter[] getConverter(DatabaseConnectionSettings con, DataTableSpec dataTableSpec,
        final String dbSchema, final String dbTable);
}
