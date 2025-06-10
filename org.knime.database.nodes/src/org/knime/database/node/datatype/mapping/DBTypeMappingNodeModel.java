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
 *   Jun 5, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.datatype.mapping;

import java.sql.SQLType;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.data.DataTableSpec;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.webui.node.impl.WebUINodeConfiguration;
import org.knime.core.webui.node.impl.WebUINodeModel;
import org.knime.database.DBDataObject;
import org.knime.database.agent.metadata.DBMetaDataHelper;
import org.knime.database.datatype.mapping.DBDestination;
import org.knime.database.datatype.mapping.DBSource;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.component.typemapping.DBTypeMappingUtils.FilterType;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionInformation;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
final class DBTypeMappingNodeModel extends WebUINodeModel<DBTypeMappingNodeSettings> {

    DBTypeMappingNodeModel(final WebUINodeConfiguration configuration) {
        super(configuration, DBTypeMappingNodeSettings.class);
    }

    @Override
    protected void validateSettings(final DBTypeMappingNodeSettings settings) throws InvalidSettingsException {
        final var nameSettings = settings.m_byNameSettings;
        for (int i = 0; i < nameSettings.length; i++) {
            final var nameSetting = nameSettings[i];
            if (StringUtils.isBlank(nameSetting.getFromType())) {
                throw new InvalidSettingsException("Database type cannot be empty");
            }
            if (StringUtils.isBlank(nameSetting.getToType())) {
                throw new InvalidSettingsException("Mapping to cannot be empty");
            }
        }
        final var typeSettings = settings.m_byTypeSettings;
        for (int i = 0; i < typeSettings.length; i++) {
            final var typeSetting = typeSettings[i];
            if (StringUtils.isBlank(typeSetting.getFromType())) {
                throw new InvalidSettingsException("From type cannot be empty");
            }
            if (StringUtils.isBlank(typeSetting.getToType())) {
                throw new InvalidSettingsException("To type cannot be empty");
            }
        }
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs, final DBTypeMappingNodeSettings modelSettings)
        throws InvalidSettingsException {
        final DBDataPortObjectSpec dbPortSpec = DBNodeModelHelper.asDBDataPortObjectSpec(inSpecs[0]);

        final DBSession session = dbPortSpec.getDBSession();

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());

        final DataTypeMappingConfiguration<SQLType> outputConfiguration = dbPortSpec.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME)
            .with(createInputMapping(mappingService, modelSettings));

        if (!outputConfiguration.isValid()) {
            throw new InvalidSettingsException("The data type mapping configuration is not valid.");
        }

        final DBDataObject newDBDataObject = applyMappingToInputData(dbPortSpec, outputConfiguration);

        return new PortObjectSpec[]{
            DBDataPortObjectSpec.create(null, session.getID(), dbPortSpec.getKnimeToExternalTypeMapping(),
                DataTypeMappingConfigurationData.from(outputConfiguration), () -> newDBDataObject)};
    }

    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec,
        final DBTypeMappingNodeSettings modelSettings) throws Exception {
        final DBDataPortObject dbPortObject = (DBDataPortObject)inObjects[0];

        final DBSessionInformation dbSessionInfo = dbPortObject.getDBSession().getSessionInformation();
        final DBTypeMappingService<? extends DBSource, ? extends DBDestination> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(dbSessionInfo.getDBType());
        final DataTypeMappingConfiguration<SQLType> outputConfiguration = dbPortObject.getExternalToKnimeTypeMapping()
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME)
            .with(createInputMapping(mappingService, modelSettings));

        final DBDataObject newDBDataObject = applyMappingToInputData(dbPortObject.getSpec(), outputConfiguration);

        return new PortObject[]{new DBDataPortObject(dbSessionInfo, dbPortObject.getKnimeToExternalTypeMapping(),
            DataTypeMappingConfigurationData.from(outputConfiguration), newDBDataObject)};
    }

    private DataTypeMappingConfiguration<SQLType> createInputMapping(
        final DBTypeMappingService<? extends DBSource, ? extends DBDestination> mappingService,
        final DBTypeMappingNodeSettings modelSettings) throws InvalidSettingsException {
        final var mapping = mappingService.createMappingConfiguration(DataTypeMappingDirection.EXTERNAL_TO_KNIME);
        final var nameSettings = modelSettings.m_byNameSettings;
        for (int i = 0; i < nameSettings.length; i++) {
            mapping.addRule(nameSettings[i].getFromColName(), nameSettings[i].getFilterType() == FilterType.REGEX,
                    nameSettings[i].getProductionPath(mappingService));
        }
        final var typeSettings = modelSettings.m_byTypeSettings;
        for (int i = 0; i < typeSettings.length; i++) {
            mapping.addRule(typeSettings[i].getProductionPath(mappingService));
        }
        return mapping;
    }

    private static DBDataObject applyMappingToInputData(final DBDataPortObjectSpec dbPortSpec,
        final DataTypeMappingConfiguration<SQLType> outputConfiguration) throws InvalidSettingsException {
        final DBDataObject dataObject = dbPortSpec.getData();
        final DataTableSpec newKnimeSpec = DBMetaDataHelper.createKNIMETableSpec(dataObject.getDBTableSpec(),
            outputConfiguration.getProductionPathsFor(dataObject.getDBTableSpec().toExternalDataTableSpec()));

        return new DBDataObject(dataObject.getQuery(), newKnimeSpec, dataObject.getDBTableSpec());
    }
}
