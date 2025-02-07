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
package org.knime.database.node.transaction.start;

import java.io.File;
import java.io.IOException;
import java.util.Optional;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.workflow.FlowTryCatchContext;
import org.knime.core.node.workflow.ScopeStartNode;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSessionCache;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionSummary;
import org.knime.database.session.impl.DefaultDBSessionSummary;

/**
 * Node model for the <em>DB Transaction Start</em> node.
 *
 * @author Noemi Balassa
 */
public class DBTransactionStartNodeModel extends NodeModel implements ScopeStartNode<FlowTryCatchContext> {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBTransactionStartNodeModel.class);

    private static final PortObjectSpec[] NO_OUTPUT_PORT_OBJECT_SPECIFICATION = {null};

    private static final PortType[] PORT_TYPES = {DBSessionPortObject.TYPE};

    private DBSessionID m_transactionSessionId;

    /**
     * Constructs a {@link DBTransactionStartNodeModel} object.
     */
    protected DBTransactionStartNodeModel() {
        super(PORT_TYPES, PORT_TYPES);
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        //check that the connection is available and valid
        DBNodeModelHelper.asDBSessionPortObjectSpec(inSpecs[0]);
        return NO_OUTPUT_PORT_OBJECT_SPECIFICATION;
    }

    @SuppressWarnings("deprecation")
    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        final DBSessionPortObject sessionPortObject = (DBSessionPortObject)inObjects[0];
        m_transactionSessionId =
            DBSessionCache.getInstance().addTransactionTo(sessionPortObject.getSessionID(), exec);
        //create a result port object with the same information except for the new session id!
        final Optional<DBSessionSummary> sessionOpt = sessionPortObject.getSessionSummary();
        final DBSessionPortObject resultObject;
        if (sessionOpt.isPresent()) {
            final DBSessionSummary sessionSummary = sessionOpt.get();
            final DBSessionSummary resultSessionSummary = new DefaultDBSessionSummary(m_transactionSessionId,
                sessionSummary.getDBType(), sessionSummary.getDialectId(), sessionSummary.getDriverDefinition(),
                sessionSummary.getAttributeValues());
            resultObject = new DBSessionPortObject(resultSessionSummary,
                sessionPortObject.getKnimeToExternalTypeMapping(), sessionPortObject.getExternalToKnimeTypeMapping());
        } else {
            resultObject = new DBSessionPortObject(m_transactionSessionId,
                sessionPortObject.getKnimeToExternalTypeMapping(),
                sessionPortObject.getExternalToKnimeTypeMapping());
        }
        return new PortObject[]{resultObject};
    }

    @Override
    protected void reset() {
        if (m_transactionSessionId != null) {
            try {
                DBSessionCache.getInstance().destroy(m_transactionSessionId);
            } catch (final Throwable throwable) {
                LOGGER.error("The session associated with the transaction could not be destroyed.", throwable);
            } finally {
                m_transactionSessionId = null;
            }
        }
    }

    @Override
    protected final void onDispose() {
        //destroy the session when the workflow is closed
        reset();
    }

    @Override
    protected void loadInternals(final File nodeInternDir, final ExecutionMonitor exec)
        throws IOException, CanceledExecutionException {
        //nothing to do
    }

    @Override
    protected void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        //nothing to do
    }

    @Override
    protected void saveInternals(final File nodeInternDir, final ExecutionMonitor exec)
        throws IOException, CanceledExecutionException {
        //nothing to do
    }

    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) {
        //nothing to do
    }

    @Override
    protected void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        //nothing to do
    }

}
