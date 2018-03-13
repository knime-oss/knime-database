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
 *   Oct 17, 2017 (Tobias): created
 */
package org.knime.database.node;

import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.DBDataObject;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;

/**
 * Abstract class that all db nodes that expect a {@link DBDataPortObject} as input and that return a
 * {@link DBDataPortObject} should extend.
 *
 * @author Tobias Koetter, KNIME
 */
public abstract class DBDataNodeModel extends DBNodeModel {

    /**
     * Constructor.
     */
    protected DBDataNodeModel() {
        super(new PortType[]{DBDataPortObject.TYPE}, new PortType[]{DBDataPortObject.TYPE});
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        final DBDataPortObjectSpec sessionSpec = (DBDataPortObjectSpec)inSpecs[0];
        final DBSession session = sessionSpec.getDBSession();
        final DBDataObject data = configure(session, sessionSpec.getData());
        return new PortObjectSpec[]{new DBDataPortObjectSpec(sessionSpec.getSessionID(), data)};
    }

    /**
     * @param session {@link DBSession}
     * @param dbDataObject {@link DBDataObject}
     * @return result {@link DBDataObject}
     * @throws InvalidSettingsException the {@link InvalidSettingsException}
     */
    protected abstract DBDataObject configure(DBSession session, DBDataObject dbDataObject)
        throws InvalidSettingsException;

    /**
     * {@inheritDoc}
     */
    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        final DBDataPortObject sessionSpec = (DBDataPortObject)inObjects[0];
        final DBSession session = sessionSpec.getDBSession();
        final DBDataObject data = execute(exec, session, sessionSpec.getData());
        return new PortObject[]{new DBDataPortObject(sessionSpec.getSessionID(), data)};
    }

    /**
     * @param exec {@link ExecutionContext} to provide progress
     * @param session teh {@link DBSession}
     * @param data the input {@link DBDataObject}
     * @return the output {@link DBDataObject}
     * @throws Exception the {@link Exception}
     */
    protected abstract DBDataObject execute(ExecutionContext exec, DBSession session, DBDataObject data)
        throws Exception;
}
