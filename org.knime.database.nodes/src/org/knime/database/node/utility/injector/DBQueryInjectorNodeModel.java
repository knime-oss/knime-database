/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.node.utility.injector;

import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.port.flowvariable.FlowVariablePortObject;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * This is the model implementation of "SQL Inject" node.
 *
 * @author Gal Rubinstein
 *
 */
public class DBQueryInjectorNodeModel extends DBNodeModel {

    /**
     * key for storing flow variable in use.
     */
    static final String CFG_FLOW_VAR = "flowVarName";

    /**
     * Constructor for the node model.
     */
    protected DBQueryInjectorNodeModel() {
        super(new PortType[]{DBSessionPortObject.TYPE, FlowVariablePortObject.TYPE},
            new PortType[]{DBDataPortObject.TYPE});
    }

    /**
     * Creates a settings model for the flow variable which contains the SQL.
     *
     * @return the settings model
     */
    static SettingsModelString createFlowVariableNameSettingsModel() {
        return new SettingsModelString(CFG_FLOW_VAR, null);
    }

    private SettingsModelString m_flowVariableName = createFlowVariableNameSettingsModel();

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        // We do not know the SQL query yet, so we cannot retrieve the DataTableSpec and therefore cannot
        // produce a DatabasePortObjectSpec
        //check that the connection is available and valid
        DBNodeModelHelper.asDBSessionPortObjectSpec(inSpecs[0]);
        return new PortObjectSpec[]{null};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec) throws Exception {
        exec.setMessage("Retrieving metadata from database");

        final String varName = m_flowVariableName.getStringValue();
        if (varName == null) {
            throw new InvalidSettingsException("No flow variable for the SQL statement selected");
        }

        final String sql = peekFlowVariableString(varName);
        if (sql == null) {
            throw new InvalidSettingsException("The selected flow variable is not assigned");
        }

        final DBSessionPortObject sessionSpec = (DBSessionPortObject)inData[0];
        final DBSession session = sessionSpec.getDBSession();
        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
        // Attach the SQL query
        final DBDataObject data =
            session.getAgent(DBMetadataReader.class).getDBDataObject(exec, new SQLQuery(sql), sessionSpec
                .getExternalToKnimeTypeMapping().resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME));

        return new PortObject[]{new DBDataPortObject(sessionSpec, data)};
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
