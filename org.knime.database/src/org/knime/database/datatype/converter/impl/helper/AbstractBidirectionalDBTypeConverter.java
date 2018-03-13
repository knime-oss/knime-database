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

import java.sql.PreparedStatement;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLType;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataType;
import org.knime.core.data.DataValue;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.datatype.converter.DB2KNIMETypeConverter;
import org.knime.database.datatype.converter.KNIME2DBTypeConverter;
import org.knime.database.datatype.converter.KNIME2DBTypeConverterFactory;

/**
 * Abstract implementation of the {@link DB2KNIMETypeConverter} interface for converter that convert between a KNIME and
 * database type and vice versa.
 *
 * @author Tobias Koetter, KNIME.com
 * @param <V> the {@link DataValue} type this converter supports
 * @param <C> the {@link DataCell} type this converter supports
 * @param <O> the Object type this converter supports
 */
public abstract class AbstractBidirectionalDBTypeConverter<V extends DataValue, C extends DataCell, O extends Object>
    extends AbstractDB2KNIMETypeConverter<C, O> implements KNIME2DBTypeConverter, KNIME2DBTypeConverterFactory {

    /**
     * @param id the unique ID of the factory
     * @param name the name of the converter
     * @param knimeType the preferred KNIME type of the converter. This the type of the {@link DataCell} returned by the
     *            {@link #readValue(java.sql.ResultSet, int)} method database table that contains a column that should
     *            store the type this converter supports
     * @param sqlType the {@link SQLType} value of the preferred DB type
     */
    public AbstractBidirectionalDBTypeConverter(final String id, final String name, final DataType knimeType,
        final SQLType sqlType) {
        this(id, name, DBTypeConverterUtils.createDescription(knimeType, sqlType), knimeType, sqlType, 0);
    }

    /**
     * @param id the unique ID of the factory
     * @param name the name of the converter
     * @param knimeType the preferred KNIME type of the converter. This the type of the {@link DataCell} returned by the
     *            {@link #readValue(java.sql.ResultSet, int)} method database table that contains a column that should
     *            store the type this converter supports
     * @param sqlType the {@link SQLType} value of the preferred DB type
     * @param priority factory priority. Default is 0.
     */
    public AbstractBidirectionalDBTypeConverter(final String id, final String name, final DataType knimeType,
        final SQLType sqlType, final int priority) {
        this(id, name, DBTypeConverterUtils.createDescription(knimeType, sqlType), knimeType, sqlType, priority);
    }

    /**
     * @param id the unique ID of the factory
     * @param name the name of the converter
     * @param knimeType the preferred KNIME type of the converter. This the type of the {@link DataCell} returned by the
     *            {@link #readValue(java.sql.ResultSet, int)} method database table that contains a column that should
     *            store the type this converter supports
     * @param sqlType the {@link SQLType} value of the preferred DB type
     * @param priority factory priority. Default is 0.
     * @param deprecated <code>true</code> if the converter should not be available for selection any more. Default is
     *            <code>false</code>
     */
    public AbstractBidirectionalDBTypeConverter(final String id, final String name, final DataType knimeType,
        final SQLType sqlType, final int priority, final boolean deprecated) {
        this(id, name, DBTypeConverterUtils.createDescription(knimeType, sqlType), knimeType, sqlType, priority,
            deprecated);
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
    public AbstractBidirectionalDBTypeConverter(final String id, final String name, final String description,
        final DataType knimeType, final SQLType sqlType) {
        this(id, name, description, knimeType, sqlType, 0, false);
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
    public AbstractBidirectionalDBTypeConverter(final String id, final String name, final String description,
        final DataType knimeType, final SQLType sqlType, final int priority) {
        super(id, name, description, knimeType, sqlType, priority);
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
    public AbstractBidirectionalDBTypeConverter(final String id, final String name, final String description,
        final DataType knimeType, final SQLType sqlType, final int priority, final boolean deprecated) {
        super(id, name, description, knimeType, sqlType, priority, deprecated);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public KNIME2DBTypeConverter getConverter(final AttributeValueRepository attributeValues,
        final DataType knimeType) {
        return this;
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
    public DataType getSupportedKNIMEType() {
        return super.getKNIMEType();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLType getSQLType() {
        return super.getSupportedSQLType();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void writeValue(final PreparedStatement stmt, final int parameterIndex, final DataCell cell)
        throws SQLException {
        if (cell == null || cell.isMissing()) {
            stmt.setNull(parameterIndex, getSQLType().getVendorTypeNumber());
            return;
        }
        @SuppressWarnings("unchecked")
        V value = (V)cell;
        writeNonNullValue(stmt, parameterIndex, value);
    }

    /**
     * @param stmt the {@link PreparedStatement} to write to
     * @param parameterIndex the db index to write to starting with 1
     * @param value the {@link DataValue} to write
     * @throws SQLException if an exception occurs
     */
    protected abstract void writeNonNullValue(PreparedStatement stmt, int parameterIndex, V value) throws SQLException;

}
