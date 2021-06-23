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
package org.knime.database.node.transaction.end;

import static org.knime.database.node.util.DBNodeModelHelper.asDBSessionPortObjectSpec;

import java.io.File;
import java.io.IOException;
import java.util.Optional;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.port.flowvariable.FlowVariablePortObject;
import org.knime.core.node.port.inactive.InactiveBranchConsumer;
import org.knime.core.node.port.inactive.InactiveBranchPortObject;
import org.knime.core.node.port.inactive.InactiveBranchPortObjectSpec;
import org.knime.core.node.workflow.FlowTryCatchContext;
import org.knime.core.node.workflow.ScopeEndNode;
import org.knime.database.connection.transaction.TransactionManagingConnection;
import org.knime.database.port.AbstractDBPortObject;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionCache;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
import org.knime.database.session.impl.DefaultDBSessionSummary;

/**
 * Node model for the <em>DB Transaction End</em> node.
 *
 * @author Noemi Balassa
 */
public class DBTransactionEndNodeModel extends NodeModel
    implements InactiveBranchConsumer, ScopeEndNode<FlowTryCatchContext> {

    private static void validateSessionIds(final AbstractDBPortObject first, final AbstractDBPortObject second)
        throws InvalidSettingsException {
        if (!first.getSessionID().equals(second.getSessionID())) {
            throw new InvalidSettingsException("The two inputs must contain the same database connection!");
        }
    }

    /**
     * Constructs a {@link DBTransactionEndNodeModel} object.
     */
    protected DBTransactionEndNodeModel() {
        super(new PortType[] {DBSessionPortObject.TYPE, DBSessionPortObject.TYPE}, new PortType[] {
            DBSessionPortObject.TYPE, FlowVariablePortObject.TYPE, FlowVariablePortObject.TYPE});
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        final PortObjectSpec firstPortObjectSpec = inSpecs[0];
        final PortObjectSpec secondPortObjectSpec = inSpecs[1];
        if (firstPortObjectSpec instanceof InactiveBranchPortObjectSpec) {
            if (!(secondPortObjectSpec instanceof InactiveBranchPortObjectSpec)) {
                asDBSessionPortObjectSpec(secondPortObjectSpec);
            }
            //otherwise both branches are inactive see AP-16395
        } else {
            validateSessionIds(// Forced line break.
                asDBSessionPortObjectSpec(firstPortObjectSpec), // Forced line break.
                asDBSessionPortObjectSpec(secondPortObjectSpec));
        }
        return new PortObjectSpec[] {null, null, null};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        final PortObject firstPortObject = inObjects[0];
        final DBSessionPortObject secondPortObject = (DBSessionPortObject)inObjects[1];
        final boolean failed = firstPortObject instanceof InactiveBranchPortObject;
        if (!failed) {
            final DBSessionPortObject firstSessionPortObject = (DBSessionPortObject)firstPortObject;
            validateSessionIds(firstSessionPortObject, secondPortObject);
            try (TransactionManagingConnection connection =
                firstSessionPortObject.getDBSession().getConnectionProvider().getConnection(exec)) {
                connection.getTransaction()
                    .orElseThrow(
                        () -> new InvalidSettingsException("There is no transaction associated with the connection."))
                    .commit();
            }
        }
        final DBSession session = secondPortObject.getDBSession();
        final Optional<DBSessionID> parentSessionId = session.getParentId();
        if (!parentSessionId.isPresent()) {
            throw new InvalidSettingsException("There is no transaction associated with the connection.");
        }
        DBSessionCache.getInstance().destroy(secondPortObject.getSessionID());
        final DBSessionInformation sessionInfo = session.getSessionInformation();
        final DefaultDBSessionSummary parentSessionSummary = new DefaultDBSessionSummary(parentSessionId.get(),
            session.getDBType(), sessionInfo.getDialectId(), sessionInfo.getDriverDefinition(),
            sessionInfo.getAttributeValues());
        final DBSessionPortObject resultPO = new DBSessionPortObject(parentSessionSummary,
            secondPortObject.getKnimeToExternalTypeMapping(), secondPortObject.getExternalToKnimeTypeMapping());
        // push error reasons on stack (they come from the ScopeObject
        // which will we removed after this node, closing the scope).
        final FlowTryCatchContext ftcc = getFlowContext();
        if (ftcc != null && ftcc.hasErrorCaught()) {
            pushFlowVariableString("FailingNode", ftcc.getNode());
            pushFlowVariableString("FailingNodeMessage", ftcc.getReason());
            pushFlowVariableString("FailingNodeStackTrace", ftcc.getStacktrace());
        }
        return failed ? new PortObject[]{resultPO, InactiveBranchPortObject.INSTANCE, FlowVariablePortObject.INSTANCE}
            : new PortObject[]{resultPO, FlowVariablePortObject.INSTANCE, InactiveBranchPortObject.INSTANCE};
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
    protected void reset() {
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
