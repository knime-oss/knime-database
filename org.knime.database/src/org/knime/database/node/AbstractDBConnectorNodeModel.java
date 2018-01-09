/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *   Oct 9, 2017 (Tobias): created
 */
package org.knime.database.node;

import java.io.File;
import java.io.IOException;
import java.util.Objects;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.agent.session.DBSessionCache;
import org.knime.database.api.agent.session.DBSession;
import org.knime.database.api.agent.session.DBSessionID;
import org.knime.database.api.agent.session.DBSessionInformation;
import org.knime.database.port.DBSessionPortObject;

/**
 * Abstract class that all db connector nodes should implement.
 *
 * @author Tobias Koetter, KNIME
 */
public abstract class AbstractDBConnectorNodeModel extends DBNodeModel {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(AbstractDBConnectorNodeModel.class);

    private static final DBSessionInternalsSerializer DB_SESSION_SERIALIZER = new DBSessionInternalsSerializer();

    private DBSessionInformation m_sessionInfo;

    /**
     * Constructor.
     */
    protected AbstractDBConnectorNodeModel() {
        super(new PortType[]{}, new PortType[]{DBSessionPortObject.TYPE});
    }

    /**
     * @return {@link DBSessionInformation}
     * @throws InvalidSettingsException when data are invalid to create {@link DBSessionInformation}
     */
    abstract protected DBSessionInformation createSessionInfo() throws InvalidSettingsException;

    /**
     * {@inheritDoc}
     */
    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        //        m_sessionInfo = configure();
        //        cacheSession();
        //        return new PortObjectSpec[] {new DBSessionPortObjectSpec(m_sessionInfo.getID())};
        return null;
    }

    //    /**
    //     * @return {@link DBSessionInformation} of the db session that this node will create
    //     * @throws InvalidSettingsException if the settings are invalid
    //     */
    //    protected abstract DBSessionInformation configure() throws InvalidSettingsException;

    /**
     * {@inheritDoc}
     */
    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        //        m_sessionInfo = execute(exec);
        //        cacheSession();
        //        return new PortObject[] {new DBSessionPortObject(m_sessionInfo.getID())};
        if (m_sessionInfo == null) {
            m_sessionInfo = createSessionInfo();
        }
        final DBSessionID sessionID = registerSession();
        return new PortObject[]{new DBSessionPortObject(sessionID)};
    }

    //    /**
    //     * @param exec {@link ExecutionContext}
    //     * @return {@link DBSessionInformation} to use in subsequent nodes
    //     * @throws Exception if an exception occurs
    //     */
    //    protected abstract DBSessionInformation execute(final ExecutionContext exec) throws Exception;

    /**
     * {@inheritDoc}
     */
    @Override
    protected final void resetInternal() {
        destroySession();
    }

    @Override
    protected void saveAdditionalInternals(final File nodeInternDir, final ExecutionMonitor exec)
        throws IOException, CanceledExecutionException {
        if (m_sessionInfo != null) {
            DB_SESSION_SERIALIZER.saveToInternals(m_sessionInfo, nodeInternDir);
        }
    }

    @Override
    protected void loadAdditionalInternals(final File nodeInternDir, final ExecutionMonitor exec)
        throws IOException, CanceledExecutionException {
        m_sessionInfo = DB_SESSION_SERIALIZER.loadFromInternals(nodeInternDir);
        registerSession();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected final void onDispose() {
        destroySession();
    }

    /**
     * @return {@link DBSessionID}
     */
    protected DBSessionID registerSession() {
        Objects.requireNonNull(m_sessionInfo, "m_sessionInfo must not be null");
        final DBSession dbSession = DBSessionCache.getInstance().getOrCreate(m_sessionInfo);
        dbSession.validate();

        return dbSession.getID();
    }

    private void destroySession() {
        if (m_sessionInfo != null) {
            DBSessionCache.getInstance().destroy(m_sessionInfo.getID());
            m_sessionInfo = null;
        }
    }

}
