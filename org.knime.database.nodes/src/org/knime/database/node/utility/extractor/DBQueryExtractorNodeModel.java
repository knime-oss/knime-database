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
 *   16.07.2018 Gal Rubinstein: created
 */
package org.knime.database.node.utility.extractor;

import org.knime.core.data.DataColumnSpec;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.RowKey;
import org.knime.core.data.container.DataContainer;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.port.flowvariable.FlowVariablePortObject;
import org.knime.core.node.port.flowvariable.FlowVariablePortObjectSpec;
import org.knime.database.node.DBNodeModel;
import org.knime.database.port.DBDataPortObject;

/**
 * This is the model implementation of SQLExtract.
 *
 * @author Gal Rubinstein
 */
public class DBQueryExtractorNodeModel extends DBNodeModel {

    private static final String CFG_FLOW_VAR = "flowVarName";

    private SettingsModelString m_flowVariableName = createFlowVariableNameSettingsModel();

    /**
     * Creates a settings model for the flow variable which contains the SQL.
     *
     * @return the settings model
     */
    static SettingsModelString createFlowVariableNameSettingsModel() {
        return new SettingsModelString(CFG_FLOW_VAR, "sql");
    }

    /**
     * Constructor for {@link DBQueryExtractorNodeModel}.
     */
    protected DBQueryExtractorNodeModel() {
        super(new PortType[]{DBDataPortObject.TYPE},
            new PortType[]{FlowVariablePortObject.TYPE, BufferedDataTable.TYPE});
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec) throws Exception {

        final DBDataPortObject dbIn = (DBDataPortObject)inData[0];
        final String query = dbIn.getData().getQuery().getQuery();

        final String flowVarName = m_flowVariableName.getStringValue();
        pushFlowVariableString(flowVarName, query);

        // Create a table with the SQL query in a StringCell
        final DataContainer container = exec.createDataContainer(createSpec(flowVarName));
        container.addRowToTable(new DefaultRow(RowKey.createRowKey(0L), new StringCell(query)));
        container.close();
        final BufferedDataTable outTable = (BufferedDataTable)container.getTable();

        return new PortObject[]{FlowVariablePortObject.INSTANCE, outTable};
    }

    private static DataTableSpec createSpec(final String name) {
        final DataColumnSpec colSpec = new DataColumnSpecCreator(name, StringCell.TYPE).createSpec();
        return new DataTableSpec(colSpec);
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        final String flowVarName = m_flowVariableName.getStringValue();
        pushFlowVariableString(flowVarName, "");
        return new PortObjectSpec[]{FlowVariablePortObjectSpec.INSTANCE, createSpec(flowVarName)};
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_flowVariableName.saveSettingsTo(settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_flowVariableName.validateSettings(settings);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_flowVariableName.loadSettingsFrom(settings);
    }

}
