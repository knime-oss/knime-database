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
 *   Apr 24, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.manipulation.sampling.sampling;

import java.sql.SQLType;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeConfiguration;
import org.knime.database.DBDataObject;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.sampling.DBSamplingResult;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.manipulation.sampling.AbstractDBSamplingNodeModel;
import org.knime.database.node.manipulation.sampling.AbstractDBSamplingNodeSettings.SamplingMode;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
final class DBSampleNodeModel extends AbstractDBSamplingNodeModel<DBSampleNodeSettings> {

    DBSampleNodeModel(final WebUINodeConfiguration configuration) {
        super(configuration, DBSampleNodeSettings.class);
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs, final DBSampleNodeSettings modelSettings)
        throws InvalidSettingsException {

        final DBDataPortObjectSpec dbPortSpec = DBNodeModelHelper.asDBDataPortObjectSpec(inSpecs[0]);

        return new PortObjectSpec[]{configure(dbPortSpec, modelSettings)};
    }

    protected DBDataPortObjectSpec configure(final DBDataPortObjectSpec portSpec,
        final DBSampleNodeSettings modelSettings) throws InvalidSettingsException {
        if (modelSettings.m_mode == SamplingMode.STRATIFIED) {
            final DataTableSpec tableSpec = portSpec.getData().getKNIMETableSpec();
            if (!tableSpec.containsName(modelSettings.m_classColumn)) {
                throw new InvalidSettingsException("Please choose a suitable column for stratified sampling.");
            }
        }
        return portSpec;
    }

    protected DBDataObject createDataObject(final ExecutionMonitor exec, final DBSession session,
        final DBDataObject data, final DataTypeMappingConfiguration<SQLType> externalToKnime,
        final DBSampleNodeSettings modelSettings) throws Exception {
        final DBSamplingResult result = createSampling(exec, session, data, externalToKnime, modelSettings);
        result.getWarningMessage().ifPresent(this::setWarningMessage);

        exec.setMessage("Retrieving result specification.");

        return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, result.getQuery(), externalToKnime);
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec,
        final DBSampleNodeSettings modelSettings) throws Exception {

        final DBDataPortObject portObject = (DBDataPortObject)inObjects[0];

        return new PortObject[]{execute(portObject, exec, modelSettings)};
    }

    protected DBDataPortObject execute(final DBDataPortObject portObject, final ExecutionContext exec,
        final DBSampleNodeSettings modelSettings) throws Exception {
        final DBSession session = portObject.getDBSession();
        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        final DBDataObject data =
            createDataObject(exec, session, portObject.getData(), portObject.getExternalToKnimeTypeMapping()
                .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME), modelSettings);

        return new DBDataPortObject(portObject, data);
    }

}
