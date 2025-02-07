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

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortObjectSpecZipInputStream;
import org.knime.core.node.port.PortObjectSpecZipOutputStream;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
import org.knime.database.session.DBSessionSummary;
import org.knime.database.session.impl.DefaultDBSessionSummary;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

/**
 * {@link PortObjectSpec} implementation that contains {@link DBSessionInformation} to connect to a database.
 *
 * @author Tobias Koetter, KNIME
 */
public class DBSessionPortObjectSpec extends AbstractDBPortObject implements PortObjectSpec {

    /**
     * A serializer for {@link DBSessionPortObjectSpec}s.
     *
     * @author Tobias Koetter, KNIME
     * @noreference This class is not intended to be referenced by clients.
     */
    public static class Serializer extends PortObjectSpecSerializer<DBSessionPortObjectSpec> {

        @Override
        public DBSessionPortObjectSpec loadPortObjectSpec(final PortObjectSpecZipInputStream in) throws IOException {
            return DBPortSerializer.loadPortObject(in, (model, inputMapping, outputMapping) -> {
                try {
                    final DBSessionPortObjectSpec result;
                    if (model.containsKey(DBSessionSummarySerializer.CONFIG_SESSION_INFO)) {
                        final DefaultDBSessionSummary sessionSummary =
                                DBSessionSummarySerializer.loadFromConfigRO(model);
                        result = new DBSessionPortObjectSpec(sessionSummary, inputMapping, outputMapping);
                    } else {
                        final DBSessionID sessionID = DBSessionID.fromConfigRO(model);
                        result = new DBSessionPortObjectSpec(sessionID, inputMapping, outputMapping);
                    }
                    return result;
                } catch (InvalidSettingsException e) {
                    throw new IOException(e);
                }
            });
        }

        @Override
        public void savePortObjectSpec(final DBSessionPortObjectSpec portObjectSpec,
            final PortObjectSpecZipOutputStream out) throws IOException {

            DBPortSerializer.savePortObject(portObjectSpec, out,
                model -> {
                    DBSessionSummarySerializer.saveToConfigWO(model, portObjectSpec);
                });
        }
    }

    /**
     * Constructs a {@link DBSessionPortObjectSpec}.
     *
     * @param sessionID the unique {@linkplain DBSessionID database session ID}
     * @param knimeToExternal configuration that contains the KNIME to external data type mapping rules
     * @param externalToKnime configuration that contains the external to KNIME data type mapping rules
     * @deprecated use {@link #DBSessionPortObjectSpec(DBSessionSummary, DataTypeMappingConfigurationData,
        DataTypeMappingConfigurationData)} instead
     */
    @Deprecated
    public DBSessionPortObjectSpec(final DBSessionID sessionID, final DataTypeMappingConfigurationData knimeToExternal,
        final DataTypeMappingConfigurationData externalToKnime) {
        super(sessionID, knimeToExternal, externalToKnime);
    }

    /**
     *
     * Constructs an new {@link AbstractDBPortObject} object by copying data from another.
     *
     * @param portObject the {@link DBPortObject} object to copy data
     * @since 4.4
     */
    public DBSessionPortObjectSpec(final DBPortObject portObject) {
        super(portObject);
    }

    /**
     * Constructs a {@link DBSessionPortObjectSpec}.
     *
     * @param sessionInfo the {@link DBSessionSummary}
     * @param knimeToExternal configuration that contains the KNIME to external data type mapping rules
     * @param externalToKnime configuration that contains the external to KNIME data type mapping rules
     * @since 4.4
     */
    public DBSessionPortObjectSpec(final DBSessionSummary sessionInfo,
        final DataTypeMappingConfigurationData knimeToExternal,
        final DataTypeMappingConfigurationData externalToKnime) {
        super(sessionInfo, knimeToExternal, externalToKnime);
    }

    @Override
    public JComponent[] getViews() {
        return new JComponent[]{getDBSessionInfoView()};
    }
}
