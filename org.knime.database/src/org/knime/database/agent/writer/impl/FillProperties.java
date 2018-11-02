/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.agent.writer.impl;

import java.sql.SQLType;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.streamable.RowInput;
import org.knime.database.agent.impl.DataRowMappingConfiguration;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBParameter;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.datatype.mapping.DefaultDBTypeMappingProvider;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * This is a container for filling statements DBWriter.
 *
 * @author Mor Kalla
 */
public class FillProperties extends DataRowMappingConfiguration {

    private final AttributeValueRepository m_attributeValues;

    private final DBParameter<DBDestination, DBSource>[] m_dataTypeMappingParameters;

    private final RowInput m_rowInput;

    private final long m_rowCount;

    /**
     * Constructs a {@link FillProperties} object with empty converters and columns.
     *
     * @param attributeValues {@link AttributeValueRepository} object for the session
     * @param rowInput {@link RowInput} object
     * @param rowCount the size of the rows
     * @throws InvalidSettingsException if there is no data type mapping for any of the parameter columns
     */
    public FillProperties(final AttributeValueRepository attributeValues, final RowInput rowInput, final long rowCount)
        throws InvalidSettingsException {
        this(attributeValues, rowInput, rowCount, null,
            DefaultDBTypeMappingProvider.getInstance().newDefaultKnimeToExternalMappingConfiguration());
    }

    /**
     * Constructs a {@link FillProperties} object.
     *
     * @param attributeValues {@link AttributeValueRepository} object for the session
     * @param rowInput {@link RowInput} object
     * @param rowCount the size of the rows
     * @param columns the columns to work with
     * @param dataTypeMappingConfiguration the configuration that contains the data type mapping rules
     * @throws InvalidSettingsException if there is no data type mapping for any of the parameter columns
     */
    public FillProperties(final AttributeValueRepository attributeValues, final RowInput rowInput, final long rowCount,
        final String[] columns, final DataTypeMappingConfiguration<SQLType> dataTypeMappingConfiguration)
        throws InvalidSettingsException {
        super(rowInput.getDataTableSpec(), columns, dataTypeMappingConfiguration);
        m_attributeValues = attributeValues;
        m_rowInput = rowInput;
        m_rowCount = rowCount;
        // Create the parameters for the mapped columns
        m_dataTypeMappingParameters = DBParameter.createDefault(getConsumptionPaths().length);
    }

    /**
     * Gets the parameters for the consumption paths obtained from {@link #getConsumptionPaths()}.
     *
     * @return the array of data type mapping parameters for the consumption paths of this {@link FillProperties}.
     */
    public DBParameter<DBDestination, DBSource>[] getDataTypeMappingParameters() {
        return m_dataTypeMappingParameters;
    }

    /**
     * Gets the row input.
     *
     * @return the {@link RowInput} object.
     */
    public RowInput getRowInput() {
        return m_rowInput;
    }

    /**
     * Gets the row count.
     *
     * @return the row count
     */
    public long getRowCount() {
        return m_rowCount;
    }

}
