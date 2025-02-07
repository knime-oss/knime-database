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

package org.knime.database.node.manipulation.binning.apply;

import org.dmg.pmml.DerivedFieldDocument.DerivedField;
import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.port.pmml.PMMLPortObject;
import org.knime.database.DBDataObject;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.manipulation.binning.AbstractDBBinnerNodeModel;
import org.knime.database.port.DBDataPortObject;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * Node model class for database apply-binner node.
 *
 * @author Mor Kalla
 */
public final class DBBinnerApplyNodeModel extends AbstractDBBinnerNodeModel {

    /**
     * Constructor for DBBinnerApplyNodeModel.
     */
    DBBinnerApplyNodeModel() {
        super(new PortType[]{PMMLPortObject.TYPE, DBDataPortObject.TYPE}, new PortType[]{DBDataPortObject.TYPE});
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        return new PortObjectSpec[]{null};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec)
        throws CanceledExecutionException, Exception {
        final PMMLPortObject pmmlPortObject = (PMMLPortObject)inData[0];

        final DBDataPortObject dbSpec = (DBDataPortObject)inData[1];

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbSpec.getDBSession().getDBType());
        final DBDataObject newData = createDBDataObject(exec, dbSpec.getDBSession(), dbSpec.getData(), pmmlPortObject,
            dbSpec.getExternalToKnimeTypeMapping().resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME));

        return new PortObject[]{new DBDataPortObject(dbSpec, newData)};
    }

    @Override
    protected String[] getIncludeColumns(final DataTableSpec dataTableSpec, final PMMLPortObject pmmlPortObject)
        throws InvalidSettingsException {
        final DerivedField[] derivedFields = pmmlPortObject.getDerivedFields();
        final DataTableSpec pmmlInputSpec = pmmlPortObject.getSpec().getDataTableSpec();
        final String[] includeCols = new String[derivedFields.length];

        for (int i = 0; i < pmmlPortObject.getDerivedFields().length; i++) {
            final String fieldName = derivedFields[i].getDiscretize().getField();
            validateFieldName(dataTableSpec, pmmlInputSpec, fieldName);
            includeCols[i] = fieldName;
        }

        return includeCols;
    }

    private static void validateFieldName(final DataTableSpec dataTableSpec, final DataTableSpec pmmlInputSpec,
        final String fieldName) throws InvalidSettingsException {
        final DataColumnSpec colSpec = dataTableSpec.getColumnSpec(fieldName);
        if (colSpec == null) {
            throw new InvalidSettingsException("Column '" + fieldName + "' not found in input table");
        }

        final DataColumnSpec pmmlInputColSpec = pmmlInputSpec.getColumnSpec(fieldName);
        assert (pmmlInputColSpec != null) : "Column '" + fieldName
            + "' from derived fields not found in PMML model spec";

        final DataType knimeType = pmmlInputColSpec.getType();
        if (!colSpec.getType().isCompatible(knimeType.getPreferredValueClass())) {
            throw new InvalidSettingsException(
                "Date type of column '" + fieldName + "' is not compatible with PMML model: expected '" + knimeType
                    + "' but is '" + colSpec.getType() + "'");
        }
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        //nothing to do
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        //nothing to do
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        //nothing to do
    }

}
