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
 *   17.04.2017 (koetter): created
 */
package org.knime.database.datatype.converter.impl.helper;

import java.io.IOException;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLType;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataType;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.datatype.converter.DB2KNIMETypeConverter;
import org.knime.database.datatype.converter.DB2KNIMETypeConverterFactory;

/**
 * Abstract implementation of the {@link DB2KNIMETypeConverter} interface for one to one converter e.g. converters that
 * convert between a single KNIME and database type.
 *
 * @author Tobias Koetter, KNIME.com
 * @param <C> the {@link DataCell} type this converter supports
 * @param <O> the Object type this converter supports
 */
public abstract class AbstractDB2KNIMETypeConverter<C extends DataCell, O extends Object>
    extends AbstractDBTypeConverterFactory implements DB2KNIMETypeConverter, DB2KNIMETypeConverterFactory {

    private final DataType m_knimeType;

    private final SQLType m_sqlType;

    /**
     * @param id the unique ID of the factory
     * @param name the name of the converter
     * @param knimeType the preferred KNIME type of the converter. This the type of the {@link DataCell} returned by the
     *            {@link #readValue(java.sql.ResultSet, int)} method database table that contains a column that should
     *            store the type this converter supports
     * @param sqlType the {@link SQLType} value of the preferred DB type
     */
    public AbstractDB2KNIMETypeConverter(final String id, final String name, final DataType knimeType,
        final SQLType sqlType) {
        this(id, name, DBTypeConverterUtils.createDescription(knimeType, sqlType), knimeType, sqlType);
    }

    /**
     * @param id the unique ID of the factory
     * @param name the name of the converter
     * @param description the description that could be shown in a pop up
     * @param knimeType the preferred KNIME type of the converter. This the type of the {@link DataCell} returned by the
     *            {@link #readValue(java.sql.ResultSet, int)} method database table that contains a column that should
     *            store the type this converter supports
     * @param sqlType the {@link SQLType} value of the preferred DB type
     */
    public AbstractDB2KNIMETypeConverter(final String id, final String name, final String description,
        final DataType knimeType, final SQLType sqlType) {
        this(id, name, description, knimeType, sqlType, 0);
    }

    /**
     * @param id the unique ID of the factory
     * @param name the name of the converter
     * @param description the description that could be shown in a pop up
     * @param knimeType the preferred KNIME type of the converter. This the type of the {@link DataCell} returned by the
     *            {@link #readValue(java.sql.ResultSet, int)} method database table that contains a column that should
     *            store the type this converter supports
     * @param sqlType the {@link SQLType} value of the preferred DB type
     * @param priority factory priority. Default is 0.
     */
    public AbstractDB2KNIMETypeConverter(final String id, final String name, final String description,
        final DataType knimeType, final SQLType sqlType, final int priority) {
        this(id, name, description, knimeType, sqlType, priority, false);
    }

    /**
     * @param id the unique ID of the factory
     * @param name the name of the converter
     * @param description the description that could be shown in a pop up
     * @param knimeType the preferred KNIME type of the converter. This the type of the {@link DataCell} returned by the
     *            {@link #readValue(java.sql.ResultSet, int)} method database table that contains a column that should
     *            store the type this converter supports
     * @param sqlType the {@link SQLType} value of the preferred DB type
     * @param priority factory priority. Default is 0.
     * @param deprecated <code>true</code> if the converter should not be available for selection any more. Default is
     *            <code>false</code>
     */
    public AbstractDB2KNIMETypeConverter(final String id, final String name, final String description,
        final DataType knimeType, final SQLType sqlType, final int priority, final boolean deprecated) {
        super(id, name, description, priority, deprecated);
        m_knimeType = knimeType;
        m_sqlType = sqlType;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DB2KNIMETypeConverter getConverter(final AttributeValueRepository attributeValues,
        final BinaryObjectCellFactory cellFactory, final ResultSetMetaData meta, final int colIdx) throws SQLException {
        return this;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DataType getKNIMEType() {
        return m_knimeType;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLType getSupportedSQLType() {
        return m_sqlType;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DataCell readValue(final ResultSet rs, final int idx) throws SQLException, IOException {
        final O o = readObject(rs, idx);
        if (rs.wasNull() || o == null) {
            return DataType.getMissingCell();
        }
        return convertValue(o);
    }

    /**
     * @param rs {@link ResultSet} to read from
     * @param columnIndex the index of the column to read starting with 1
     * @return the object which might be <code>null</code>
     * @throws SQLException if an exception occurs
     * @throws IOException if an exception occurs
     */
    protected abstract O readObject(ResultSet rs, int columnIndex) throws SQLException, IOException;

    /**
     * @param o the none null
     * @return the {@link DataCell} representation of the read db object
     * @throws SQLException if an exception occurs
     * @throws IOException if an exception occurs
     */
    protected abstract C convertValue(O o) throws SQLException, IOException;
}
