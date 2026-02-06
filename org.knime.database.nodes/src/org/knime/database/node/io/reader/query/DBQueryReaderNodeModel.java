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

package org.knime.database.node.io.reader.query;

import java.sql.SQLType;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.util.flowvariable.FlowVariableProvider;
import org.knime.base.util.flowvariable.FlowVariableResolver;
import org.knime.core.node.BufferedDataContainer;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.webui.node.dialog.defaultdialog.NodeParametersUtil;
import org.knime.database.SQLQuery;
import org.knime.database.agent.reader.DBReader;
import org.knime.database.agent.reader.FileStoreFactoryCreator;
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.node.webui.typemapping.DBInputTypeMappingParameters;
import org.knime.database.node.webui.typemapping.DBTypeMappingUtils;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 * The node model for Database Query Reader node.
 *
 * @author Gal Rubinstein
 */
final class DBQueryReaderNodeModel extends DBNodeModel implements FlowVariableProvider {

    private DBQueryReaderScriptingNodeParameters m_parameters = new DBQueryReaderScriptingNodeParameters();

    /**
     * Constructs a {@link DBQueryReaderNodeModel}.
     *
     * @see NodeModel
     */
    DBQueryReaderNodeModel() {
        super(new PortType[]{DBSessionPortObject.TYPE}, new PortType[]{BufferedDataTable.TYPE});
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        if (StringUtils.isBlank(m_parameters.m_sql_statement)) {
            throw new InvalidSettingsException("Please enter a SQL statement");
        }

        final DBSessionPortObjectSpec sessionSpec = DBNodeModelHelper.asDBSessionPortObjectSpec(inSpecs[0]);
        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(sessionSpec.getDBSession().getDBType());
        final DataTypeMappingConfiguration<SQLType> externalToKnime = sessionSpec.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME)
            .with(DBTypeMappingUtils.createInputMapping( //
                mappingService, //
                m_parameters.m_inputTypeMapping.m_byNameSettings, //
                m_parameters.m_inputTypeMapping.m_byTypeSettings //
            ));
        if (!externalToKnime.isValid()) {
            throw new InvalidSettingsException("The data type mapping configuration is not valid.");
        }

        return new PortObjectSpec[]{null};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        final DBSessionPortObject sessionSpec = (DBSessionPortObject)inObjects[0];
        final DBSession session = sessionSpec.getDBSession();

        final ReaderFunction<BufferedDataTable> function = output -> {
            exec.setMessage("Reading rows from database...");
            final BufferedDataContainer container = exec.createDataContainer(output.getKNIMETableSpec());
            long counter = 0;
            while (output.hasNext()) {
                container.addRowToTable(output.next());
                exec.setMessage(++counter + " row(s) have been read from the database.");
            }
            container.close();
            return container.getTable();
        };

        exec.setMessage("Execute query...");
        final String query = FlowVariableResolver.parse(m_parameters.m_sql_statement, this);

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        final DataTypeMappingConfiguration<SQLType> externalToKnime = sessionSpec.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME)
            .with(DBTypeMappingUtils.createInputMapping( //
                mappingService, //
                m_parameters.m_inputTypeMapping.m_byNameSettings, //
                m_parameters.m_inputTypeMapping.m_byTypeSettings //
            ));

        final BufferedDataTable table =
            session.getAgent(DBReader.class).read(exec, FileStoreFactoryCreator.createFileStoreFactoryCreator(exec),
                function, new SQLQuery(query), externalToKnime);

        return new PortObject[]{table};
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        NodeParametersUtil.saveSettings(DBQueryReaderScriptingNodeParameters.class, m_parameters, settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        var parameters = NodeParametersUtil.loadSettings(settings, DBQueryReaderScriptingNodeParameters.class);
        DBInputTypeMappingParameters.validateByNameSettings(parameters.m_inputTypeMapping.m_byNameSettings);
        DBInputTypeMappingParameters.validateByTypeSettings(parameters.m_inputTypeMapping.m_byTypeSettings);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_parameters = NodeParametersUtil.loadSettings(settings, DBQueryReaderScriptingNodeParameters.class);
    }
}
