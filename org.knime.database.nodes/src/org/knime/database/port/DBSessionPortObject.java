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
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
import org.knime.database.session.DBSessionSummary;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

/**
 * {@link PortObject} implementation that contains {@link DBSessionInformation} to connect to a database.
 *
 * @author Tobias Koetter
 */
public class DBSessionPortObject extends AbstractDBPortObject implements PortObject {
    /**
     * Database port type.
     */
    public static final PortType TYPE = PortTypeRegistry.getInstance().getPortType(DBSessionPortObject.class);

    /**
     * Database type for optional ports.
     */
    public static final PortType TYPE_OPTIONAL =
        PortTypeRegistry.getInstance().getPortType(DBSessionPortObject.class, true);

    /**
     * A writer and loader of serialized {@link DBSessionPortObject} instances.
     *
     * @author Tobias Koetter
     * @noreference This class is not intended to be referenced by clients.
     */
    public static class Serializer extends PortObjectSerializer<DBSessionPortObject> {
        @Override
        public void savePortObject(final DBSessionPortObject portObject, final PortObjectZipOutputStream out,
            final ExecutionMonitor exec) throws IOException, CanceledExecutionException {
            //nothing to save
        }

        @Override
        public DBSessionPortObject loadPortObject(final PortObjectZipInputStream in, final PortObjectSpec spec,
            final ExecutionMonitor exec) throws IOException, CanceledExecutionException {
            return new DBSessionPortObject((DBSessionPortObjectSpec)spec);
        }

    }

    /**
     * Constructs a {@link DBSessionPortObject}.
     *
     * @param dbPortObject {@link DBPortObject} that contains all required the session info
     * @since 4.3
     */
    public DBSessionPortObject(final DBPortObject dbPortObject) {
        super(dbPortObject);
    }

    /**
     * Constructs a {@link DBSessionPortObject}.
     *
     * @param session the session summary.
     * @param knimeToExternal configuration that contains the KNIME to external data type mapping rules
     * @param externalToKnime configuration that contains the external to KNIME data type mapping rules
     * @since 4.4
     */
    public DBSessionPortObject(final DBSessionSummary session, final DataTypeMappingConfigurationData knimeToExternal,
        final DataTypeMappingConfigurationData externalToKnime) {
        super(session, knimeToExternal, externalToKnime);
    }

    /**
     * Constructs a {@link DBSessionPortObject}.
     *
     * @param sessionID the ID of the session.
     * @param knimeToExternal configuration that contains the KNIME to external data type mapping rules
     * @param externalToKnime configuration that contains the external to KNIME data type mapping rules
     * @deprecated use {@link #DBSessionPortObject(DBSessionSummary, DataTypeMappingConfigurationData,
     * DataTypeMappingConfigurationData)} instead if possible
     */
    @Deprecated
    public DBSessionPortObject(final DBSessionID sessionID, final DataTypeMappingConfigurationData knimeToExternal,
        final DataTypeMappingConfigurationData externalToKnime) {
        super(sessionID, knimeToExternal, externalToKnime);
    }

    @Override
    public DBSessionPortObjectSpec getSpec() {
        return new DBSessionPortObjectSpec(this);
    }

    @Override
    public JComponent[] getViews() {
        return new JComponent[]{getDBSessionInfoView()};
    }
}
