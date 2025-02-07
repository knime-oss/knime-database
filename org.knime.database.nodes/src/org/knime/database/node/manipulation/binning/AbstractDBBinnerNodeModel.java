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
 */

package org.knime.database.node.manipulation.binning;

import java.sql.SQLException;
import java.sql.SQLType;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.LongCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortType;
import org.knime.core.node.port.pmml.PMMLPortObject;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.binning.DBBinner;
import org.knime.database.agent.binning.DBBinnerParameters;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.node.DBNodeModel;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Abstract class for database binner nodes.
 *
 * @author Mor Kalla
 */
public abstract class AbstractDBBinnerNodeModel extends DBNodeModel {

    /**
     * Constructor for AbstractDBBinnerNodeModel.
     *
     * @param inPortTypes the input port types
     * @param outPortTypes the output port types
     */
    protected AbstractDBBinnerNodeModel(final PortType[] inPortTypes, final PortType[] outPortTypes) {
        super(inPortTypes, outPortTypes);
    }

    /**
     * Creates the output database data object.
     *
     * @param exec the {@link ExecutionMonitor} object
     * @param session the {@link DBSession} object
     * @param data the {@link DBDataObject} object
     * @param pmmlPortObject the output {@link PMMLPortObject} object
     * @param externalToKnime the configuration that contains the data type mapping rules
     * @return the output {@link DBDataObject} object
     * @throws InvalidSettingsException if settings are invalid
     * @throws CanceledExecutionException if user cancel the execution
     */
    protected DBDataObject createDBDataObject(final ExecutionMonitor exec, final DBSession session,
        final DBDataObject data, final PMMLPortObject pmmlPortObject,
        final DataTypeMappingConfiguration<SQLType> externalToKnime)
        throws InvalidSettingsException, CanceledExecutionException {

        final DataTableSpec dataTableSpec = data.getKNIMETableSpec();

        final DBBinner binnerAgent = session.getAgent(DBBinner.class);
        final String[] includeCols = getIncludeColumns(dataTableSpec, pmmlPortObject);
        final String[] allColumns = dataTableSpec.getColumnNames();
        final String[] additionalCols = getNotIncludedColumns(includeCols, allColumns);

        final SQLQuery newQuery = binnerAgent.createBinnerQuery(
            new DBBinnerParameters(data.getQuery(), includeCols, additionalCols, dataTableSpec, pmmlPortObject));

        try {
            return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, newQuery, externalToKnime);
        } catch (SQLException e) {
            throw new InvalidSettingsException("Failure during query generation. Error: " + e.getMessage(), e);
        }
    }

    /**
     * Validates the selected columns while checking if database supports CASE or not.
     *
     * @param session the {@link DBSession} object.
     * @param multipleColumns {@code true} if the multiple columns are selected
     * @throws InvalidSettingsException if multiple columns selected and database doesn't support CASE
     */
    protected void validateSupportsCase(final DBSession session, final boolean multipleColumns)
        throws InvalidSettingsException {
        final boolean supportsCase =
            session.getAttributeValues().get(SQL92DBSQLDialect.ATTRIBUTE_CAPABILITY_EXPRESSION_CASE);
        if (!supportsCase && multipleColumns) {
            throw new InvalidSettingsException("Database does not support \"CASE\". Please choose only one column.");
        }
    }

    /**
     * Checks if the selected bin columns are of type long and if this is the case issues a warning.
     *
     * @param knimeTableSpec {@link DataTableSpec}
     * @param binColumns binning column names
     * @throws InvalidSettingsException if one of the columns is not present in the {@link DataTableSpec}
     */
    protected void checkLongBinColumns(final DataTableSpec knimeTableSpec, final Collection<String> binColumns)
            throws InvalidSettingsException {
        for (String colNam : binColumns) {
            final DataColumnSpec colSpec = knimeTableSpec.getColumnSpec(colNam);
            if (colSpec == null) {
                throw new InvalidSettingsException("Binning column '" + colNam + "' not found");
            }
            if (colSpec.getType().equals(LongCell.TYPE)) {
                setWarningMessage("Binning column '" + colNam
                    + "' is of type long which might result in loss of precision for very large bin intervals due to "
                    + " double representation");
            }
        }

    }

    /**
     * Gets the included columns for binning.
     *
     * @param dataTableSpec the {@link DataTableSpec} object
     * @param pmmlPortObject the {@link PMMLPortObject} object
     * @return the included columns
     * @throws InvalidSettingsException if settings are invalid
     */
    protected abstract String[] getIncludeColumns(DataTableSpec dataTableSpec, PMMLPortObject pmmlPortObject)
        throws InvalidSettingsException;

    private static String[] getNotIncludedColumns(final String[] includeCols, final String[] allColumns) {
        final Set<String> allCols = new LinkedHashSet<>(Arrays.asList(allColumns));
        allCols.removeAll(Arrays.asList(includeCols));
        return allCols.toArray(new String[0]);
    }

}
