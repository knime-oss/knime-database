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
 *   Oct 7, 2017 (Tobias): created
 */
package org.knime.database.port;

import java.io.IOException;

import javax.swing.JComponent;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortObjectZipInputStream;
import org.knime.core.node.port.PortObjectZipOutputStream;
import org.knime.core.node.port.PortType;
import org.knime.core.node.port.PortTypeRegistry;
import org.knime.database.api.DBDataObject;
import org.knime.database.api.session.DBSessionID;
import org.knime.database.api.session.DBSessionInformation;

/**
 * {@link PortObject} implementation that contains {@link DBSessionInformation} to connect to a database and a
 * {@link DBDataObject} that represents a data object within the database.
 *
 * @author Tobias Koetter, KNIME
 */
public class DBDataPortObject extends DBSessionPortObject {

    /**
     * Database port type.
     */
    @SuppressWarnings("hiding")
    public static final PortType TYPE = PortTypeRegistry.getInstance().getPortType(DBDataPortObject.class);

    /**
     * Database type for optional ports.
     */
    @SuppressWarnings("hiding")
    public static final PortType TYPE_OPTIONAL =
        PortTypeRegistry.getInstance().getPortType(DBDataPortObject.class, true);

    /**
     * A serializer for {@link DBSessionPortObject}s.
     *
     * @author Tobias Koetter, KNIME
     * @noreference This class is not intended to be referenced by clients.
     */
    public static class Serializer extends PortObjectSerializer<DBDataPortObject> {

        /**
         * {@inheritDoc}
         */
        @Override
        public void savePortObject(final DBDataPortObject portObject, final PortObjectZipOutputStream out,
            final ExecutionMonitor exec) throws IOException, CanceledExecutionException {
            //nothing to save
        }

        /**
         * {@inheritDoc}
         */
        @Override
        public DBDataPortObject loadPortObject(final PortObjectZipInputStream in, final PortObjectSpec spec,
            final ExecutionMonitor exec) throws IOException, CanceledExecutionException {
            final DBDataPortObjectSpec dbSpec = (DBDataPortObjectSpec)spec;
            return new DBDataPortObject(dbSpec.getSessionID(), dbSpec.getData());
        }

    }

    /**
     *
     */
    protected final DBDataObject m_data;

    /**
     * @param sessionID {@link DBSessionID}
     * @param data {@link DBDataObject}
     */
    public DBDataPortObject(final DBSessionID sessionID, final DBDataObject data) {
        super(sessionID);
        if (data == null) {
            throw new NullPointerException("data must not be null");
        }
        m_data = data;
    }

    /**
     * @return the data
     */
    public DBDataObject getData() {
        return m_data;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getSummary() {
        return "Connection id " + getSessionInformation().getID();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PortObjectSpec getSpec() {
        return new DBDataPortObjectSpec(getSessionID(), getData());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public JComponent[] getViews() {
        return new JComponent[]{getDBSessionInfoView(), new DBDataObjectView(m_data)};
    }
}
