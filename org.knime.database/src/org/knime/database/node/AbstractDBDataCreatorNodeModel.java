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

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.api.DBDataObject;
import org.knime.database.api.session.DBSession;
import org.knime.database.port.AbstractDBSessionPortObject;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;

/**
 * Abstract class that expects a {@link DBSessionPortObject} and returns a {@link DBDataPortObject}.
 *
 * @author Tobias Koetter, KNIME
 */
public abstract class AbstractDBDataCreatorNodeModel extends DBNodeModel {

    /**
     *
     */
    protected AbstractDBDataCreatorNodeModel() {
        super(new PortType[]{DBSessionPortObject.TYPE}, new PortType[]{DBDataPortObject.TYPE});
    }

    /**
     * {@inheritDoc}
     */
    @SuppressWarnings("resource")
    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        final DBSessionPortObjectSpec sessionSpec = (DBSessionPortObjectSpec)inSpecs[0];
        final DBSession session = sessionSpec.getDBSession();
        final DBDataObject data = configure(session);
        return new PortObjectSpec[]{new DBDataPortObjectSpec(session.getID(), data)};
    }

    /**
     * @param session {@link DBSession} to use
     * @return {@link DBDataObject} or <code>null</code> if not available
     * @throws InvalidSettingsException if the settings are invalid
     */
    protected abstract DBDataObject configure(DBSession session) throws InvalidSettingsException;

    /**
     * {@inheritDoc}
     */
    @SuppressWarnings("resource")
    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        final AbstractDBSessionPortObject sessionPortObject = (AbstractDBSessionPortObject)inObjects[0];
        final DBSession session = sessionPortObject.getDBSession();
        final DBDataObject data = execute(exec, session);
        return new PortObject[]{new DBDataPortObject(session.getID(), data)};
    }

    /**
     * @param exec {@link ExecutionContext} to provide progress
     * @param session {@link DBSession} to use
     * @return {@link DBDataObject} representing the result of the db query
     * @throws Exception if an exception occurs
     */
    protected abstract DBDataObject execute(final ExecutionContext exec, DBSession session) throws Exception;

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadAdditionalInternals(final File nodeInternDir, final ExecutionMonitor exec)
        throws IOException, CanceledExecutionException {
        // TK_TODO load the session

    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveAdditionalInternals(final File nodeInternDir, final ExecutionMonitor exec)
        throws IOException, CanceledExecutionException {
        // TK_TODO save the session
    }
}
