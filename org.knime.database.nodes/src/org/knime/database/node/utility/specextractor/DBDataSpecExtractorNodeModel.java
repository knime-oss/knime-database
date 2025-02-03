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

package org.knime.database.node.utility.specextractor;

import org.knime.core.data.DataCell;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTable;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.container.ColumnRearranger;
import org.knime.core.data.container.SingleCellFactory;
import org.knime.core.data.def.StringCell;
import org.knime.core.data.util.DataTableSpecExtractor.TypeNameFormat;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.node.DBNodeModel;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataSpecificationView;

/**
 * This is the model implementation of the "DB Data Spec Extractor" Node.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class DBDataSpecExtractorNodeModel extends DBNodeModel {

    /** Configuration key for the type name format in the output (enables backwards-compatibility). */
    static final String CFG_TYPE_NAME_FORMAT = "type_name_format";

    private TypeNameFormat m_typeNameFormat = TypeNameFormat.IDENTIFIER;

    /**
     * Constructor for {@link DBDataSpecExtractorNodeModel}.
     */
    protected DBDataSpecExtractorNodeModel() {
        super(new PortType[]{DBDataPortObject.TYPE}, new PortType[]{BufferedDataTable.TYPE});
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        final DataTableSpec tableSpec = DBDataSpecificationView.createTableSpec();
        final ColumnRearranger columnRearranger = createColumnRearranger(tableSpec);
        return new PortObjectSpec[]{columnRearranger.createSpec()};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec) throws Exception {
        final DBDataPortObject dbIn = (DBDataPortObject)inData[0];
        final DataTable outTable = DBDataSpecificationView.createDataTable(dbIn.getData(), m_typeNameFormat);
        final ColumnRearranger rearranger = createColumnRearranger(outTable.getDataTableSpec());
        final BufferedDataTable resultTable =
            exec.createColumnRearrangeTable(exec.createBufferedDataTable(outTable, exec), rearranger, exec);
        return new PortObject[]{resultTable};
    }

    private static ColumnRearranger createColumnRearranger(final DataTableSpec dataTableSpec) {
        final DataColumnSpecCreator specCreator = new DataColumnSpecCreator("Column Name", StringCell.TYPE);
        final ColumnRearranger rearranger = new ColumnRearranger(dataTableSpec);
        rearranger.insertAt(0, new SingleCellFactory(specCreator.createSpec()) {
            @Override
            public DataCell getCell(final DataRow row) {
                return new StringCell(row.getKey().getString());
            }
        });
        return rearranger;
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        settings.addString(CFG_TYPE_NAME_FORMAT, m_typeNameFormat.name());
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        if (settings.containsKey(CFG_TYPE_NAME_FORMAT)) {
            try {
                TypeNameFormat.valueOf(settings.getString(CFG_TYPE_NAME_FORMAT));
            } catch (final IllegalArgumentException e) {
                throw new InvalidSettingsException(
                    "Invalid type name format: " + settings.getString(CFG_TYPE_NAME_FORMAT));
            }
        }
    }

    @SuppressWarnings("deprecation") // backwards-compatibility
    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_typeNameFormat =
            TypeNameFormat.valueOf(settings.getString(CFG_TYPE_NAME_FORMAT, TypeNameFormat.LEGACY_DISPLAY_NAME.name()));
    }

}
