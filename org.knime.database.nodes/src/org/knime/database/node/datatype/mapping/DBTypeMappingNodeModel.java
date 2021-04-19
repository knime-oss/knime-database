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

package org.knime.database.node.datatype.mapping;

import java.sql.SQLType;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.DBDataObject;
import org.knime.database.agent.metadata.DBMetaDataHelper;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionInformation;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

/**
 * Node model class for the database type mapping node.
 *
 * @author Mor Kalla
 */
public class DBTypeMappingNodeModel extends DBNodeModel {

    /**
     * Constructs a {@link DBTypeMappingNodeModel} object.
     */
    protected DBTypeMappingNodeModel() {
        super(new PortType[]{DBDataPortObject.TYPE}, new PortType[]{DBDataPortObject.TYPE});
    }

    private final SettingsModelDatabaseDataTypeMapping m_config = new SettingsModelDatabaseDataTypeMapping(
        "external_to_knime_mapping", DataTypeMappingDirection.EXTERNAL_TO_KNIME);

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {

        final DBDataPortObjectSpec dbPortSpec = DBNodeModelHelper.asDBDataPortObjectSpec(inSpecs[0]);

        final DBSession session = dbPortSpec.getDBSession();

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        final DataTypeMappingConfiguration<SQLType> outputConfiguration = dbPortSpec.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME)
            .with(m_config.getDataTypeMappingConfiguration(mappingService));

        if (!outputConfiguration.isValid()) {
            throw new InvalidSettingsException("The data type mapping configuration is not valid.");
        }

        final DBDataObject newDBDataObject = applyMappingToInputData(dbPortSpec, outputConfiguration);

        return new PortObjectSpec[]{
            DBDataPortObjectSpec.create(null, session.getID(), dbPortSpec.getKnimeToExternalTypeMapping(),
                DataTypeMappingConfigurationData.from(outputConfiguration), () -> newDBDataObject)};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        final DBDataPortObject dbPortObject = (DBDataPortObject)inObjects[0];

        final DBSessionInformation dbSessionInfo = dbPortObject.getDBSession().getSessionInformation();
        final DBTypeMappingService<? extends DBSource, ? extends DBDestination> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbSessionInfo.getDBType());
        final DataTypeMappingConfiguration<SQLType> outputConfiguration = dbPortObject.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME)
            .with(m_config.getDataTypeMappingConfiguration(mappingService));

        final DBDataObject newDBDataObject = applyMappingToInputData(dbPortObject.getSpec(), outputConfiguration);

        return new PortObject[]{
            new DBDataPortObject(dbSessionInfo, dbPortObject.getKnimeToExternalTypeMapping(),
                DataTypeMappingConfigurationData.from(outputConfiguration), newDBDataObject)};
    }

    private static DBDataObject applyMappingToInputData(final DBDataPortObjectSpec dbPortSpec,
        final DataTypeMappingConfiguration<SQLType> outputConfiguration) throws InvalidSettingsException {
        final DBDataObject dataObject = dbPortSpec.getData();
        final DataTableSpec newKnimeSpec = DBMetaDataHelper.createKNIMETableSpec(dataObject.getDBTableSpec(),
            outputConfiguration.getProductionPathsFor(dataObject.getDBTableSpec().toExternalDataTableSpec()));

        return new DBDataObject(dataObject.getQuery(), newKnimeSpec, dataObject.getDBTableSpec());
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_config.saveSettingsTo(settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.validateSettings(settings);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.loadSettingsFrom(settings);
    }

}
