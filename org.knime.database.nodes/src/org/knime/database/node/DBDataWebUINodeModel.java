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
 *   Mar 20, 2025 (david): created
 */
package org.knime.database.node;

import java.sql.SQLType;
import java.util.Arrays;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeConfiguration;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeModel;
import org.knime.database.DBDataObject;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.util.ConfigureExecutionMonitor;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.parameters.NodeParameters;

/**
 * Abstract base class for DBData nodes that are also WebUINodeModel.
 *
 * @author David Hickey, TNG Technology Consulting GmbH
 * @param <S> the settings class
 * @since 5.5
 */
@SuppressWarnings({"restriction", "deprecation"})
public abstract class DBDataWebUINodeModel<S extends NodeParameters> extends WebUINodeModel<S> {

    private DBDataObject m_dataObject;

    /**
     * Constructor for the DBDataWebUINodeModel..
     *
     * @param configuration
     * @param modelSettingsClass
     */
    protected DBDataWebUINodeModel(final WebUINodeConfiguration configuration, final Class<S> modelSettingsClass) {
        super(configuration, modelSettingsClass);
    }

    @Override
    protected final DataTableSpec[] configure(final DataTableSpec[] inSpecs, final S modelSettings)
        throws InvalidSettingsException {
        // should never be called
        throw new UnsupportedOperationException("Not supported.");
    }

    @Override
    protected final BufferedDataTable[] execute(final BufferedDataTable[] inData, final ExecutionContext exec,
        final S modelSettings) throws Exception {
        // should never be called
        throw new UnsupportedOperationException("Not supported.");
    }

    @Override
    protected final BufferedDataTable[] execute(final BufferedDataTable[] inObjects, final ExecutionContext exec)
        throws Exception {
        // should never be called
        throw new UnsupportedOperationException("Not supported.");
    }

    @Override
    protected final PortObjectSpec[] configure(final PortObjectSpec[] inSpecs, final S modelSettings)
        throws InvalidSettingsException {
        // defer to the DBDataPortObject version of configure
        DBDataPortObjectSpec[] dbSpecs = new DBDataPortObjectSpec[inSpecs.length];
        for (int i = 0; i < inSpecs.length; i++) {
            dbSpecs[i] = DBNodeModelHelper.asDBDataPortObjectSpec(inSpecs[i]);
        }

        return configure(dbSpecs, modelSettings);
    }

    @Override
    protected final PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec,
        final S modelSettings) throws Exception {
        // defer to the DBDataPortObject version of execute
        var castInObjects = Arrays.stream(inObjects) //
            .map(DBDataPortObject.class::cast) //
            .toArray(DBDataPortObject[]::new);

        return execute(castInObjects, exec, modelSettings);
    }

    /**
     * Execute the node model. See {@link DBDataNodeModel#execute(PortObject[], ExecutionContext)} for more details.
     * Note that while child classes may override this method, in most cases it should not be necessary.
     *
     * @param inData the input data to process
     * @param exec Execution context for the execution
     * @param settings the settings for the node
     * @return the output
     * @throws Exception
     * @since 5.6
     */
    protected DBDataPortObject[] execute(final DBDataPortObject[] inData, final ExecutionContext exec,
        final S settings) throws Exception {
        var portObject = inData[0];
        final DBSession session = portObject.getDBSession();

        final DBTypeMappingService<?, ?> mappingService = makeMappingService(session);
        DataTypeMappingConfiguration<SQLType> mapping =
            getExternalToKnimeTypeMapping(portObject.getSpec(), mappingService);

        final DBDataObject data = m_dataObject == null
                ? createDataObject(exec, session, portObject.getData(), mapping, settings)
                : m_dataObject;

        return new DBDataPortObject[]{ //
            new DBDataPortObject(portObject, data) //
        };
    }

    /**
<<<<<<< HEAD
     * Configure the node model. See {@link DBDataWebUINodeModel#configure(PortObjectSpec[], DefaultNodeSettings)}
     * for more details. Note that while child classes may override this method, in most cases it should not
     * be necessary.
=======
     * Configure the node model. See {@link DBDataNodeModel#configure(PortObjectSpec[], NodeParameters)} for more
     * details. Note that while child classes may override this method, in most cases it should not be necessary.
>>>>>>> 14b101e4 (Move to-be-published API to org.knime.node)
     *
     * @param inSpecs the input specs
     * @param settings the settings for the node
     * @return the output specs
     * @throws InvalidSettingsException
     */
    protected DBDataPortObjectSpec[] configure(final DBDataPortObjectSpec[] inSpecs, final S settings)
        throws InvalidSettingsException {

        var portSpec = inSpecs[0];
        var session = portSpec.getDBSession();

        DBTypeMappingService<?, ?> mappingService = makeMappingService(session);
        DataTypeMappingConfiguration<SQLType> mapping = getExternalToKnimeTypeMapping(portSpec, mappingService);

        var exec = new ConfigureExecutionMonitor(session);

        var newPortSpec = DBDataPortObjectSpec.create(exec, portSpec,
            () -> createDataObject(exec, session, portSpec.getData(), mapping, settings));

        m_dataObject = newPortSpec == null ? null : newPortSpec.getData();

        return new DBDataPortObjectSpec[]{newPortSpec};
    }

    /**
     * Create a new data object based on the input data object and the settings.
     *
     * @param exec an execution context for the execution
     * @param session the current database session
     * @param data the input data object to process
     * @param externalToKnime the type mapping from external datatypes to KNIME datatypes
     * @param settings the model settings
     * @return a new data object
     * @throws Exception
     * @since 5.6
     */
    protected abstract DBDataObject createDataObject(ExecutionMonitor exec, DBSession session, DBDataObject data,
        DataTypeMappingConfiguration<SQLType> externalToKnime, S settings) throws Exception;

    private static DBTypeMappingService<?, ?> makeMappingService(final DBSession session) {
        return DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
    }

    private static DataTypeMappingConfiguration<SQLType> getExternalToKnimeTypeMapping(
        final DBDataPortObjectSpec portSpec, final DBTypeMappingService<?, ?> mappingService)
        throws InvalidSettingsException {
        return portSpec.getExternalToKnimeTypeMapping().resolve(mappingService,
            DataTypeMappingDirection.EXTERNAL_TO_KNIME);
    }

    @Override
    protected void reset() {
        m_dataObject = null;
    }
}
