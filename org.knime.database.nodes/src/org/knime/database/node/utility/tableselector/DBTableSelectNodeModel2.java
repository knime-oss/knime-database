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

package org.knime.database.node.utility.tableselector;

import static org.knime.core.node.port.database.DatabaseQueryConnectionSettings.TABLE_PLACEHOLDER;

import java.sql.SQLException;
import java.sql.SQLType;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.util.flowvariable.FlowVariableProvider;
import org.knime.base.util.flowvariable.FlowVariableResolver;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.node.parameters.legacy.nodeimpl.WebUINodeConfiguration;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.model.DBColumnContainer;
import org.knime.database.model.impl.DefaultDBTable;
import org.knime.database.node.hiddentestnode.DBSessionWebUiNodeModel;
import org.knime.database.node.util.ConfigureExecutionMonitor;
import org.knime.database.node.webui.typemapping.DBInputTypeMappingParameters;
import org.knime.database.node.webui.typemapping.DBTypeMappingUtils;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBPortObject;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

/**
 * A node model for the <em>database table selector</em> node.
 *
 * @author Tobias Koetter, KNIME
 */
final class DBTableSelectNodeModel2 extends DBSessionWebUiNodeModel<DBTableSelectNodeSettings>
    implements FlowVariableProvider {

    private static final String MESSAGE_CANNOT_REPLACE_TABLE_PLACEHOLDER =
        "Cannot replace the " + TABLE_PLACEHOLDER + " placeholder. Please select a database table above or remove the "
            + TABLE_PLACEHOLDER + " from the custom query.";

    private static final String MESSAGE_QUERY_MUST_BE_ENTERED = "If Custom Query is enabled a query must be entered.";

    /**
     * Default SQL editor's text.
     */
    public static final String DEFAULT_SQL_STATEMENT = "SELECT * FROM " + TABLE_PLACEHOLDER;

    /**
     * Creates a {@code SELECT [...] FROM }<em>{@code table}</em> SQL query.
     *
     * @param custom the indicator of custom query input from the user.
     * @param container the {@link DBColumnContainer} to select
     * @param query the custom query to be used if {@code custom} is {@code true}. (Ignored if {@code custom} is
     *            {@code false}.)
     * @param session the current database session.
     * @param flowVariableProvider the access provider to flow variables.
     * @return an {@link SQLQuery} object.
     * @throws InvalidSettingsException if {@code table} is blank.
     */
    private static SQLQuery createSelectFromTableStatement(final boolean custom, final DBColumnContainer container,
        final String query, final DBSession session, final FlowVariableProvider flowVariableProvider)
        throws InvalidSettingsException {
        return custom ? generateCustomQuery(container, query, session, flowVariableProvider)
            : session.getDialect().dataManipulation().createSelectStatement(container);
    }

    private static SQLQuery generateCustomQuery(final DBColumnContainer container, final String query,
        final DBSession session, final FlowVariableProvider flowVariableProvider) throws InvalidSettingsException {
        String customQuery = query;
        if (query.contains(TABLE_PLACEHOLDER)) {
            if (StringUtils.isBlank(container.getName())) {
                throw new InvalidSettingsException(MESSAGE_CANNOT_REPLACE_TABLE_PLACEHOLDER);
            }
            customQuery =
                customQuery.trim().replaceAll(TABLE_PLACEHOLDER, session.getDialect().createFullName(container));
        }
        customQuery = FlowVariableResolver.parse(customQuery, flowVariableProvider);
        return new SQLQuery(
            customQuery.endsWith(";") ? customQuery.substring(0, customQuery.length() - 1) : customQuery);
    }

    DBTableSelectNodeModel2(final WebUINodeConfiguration config) {
        super(config, DBTableSelectNodeSettings.class);
    }

    private static DBDataPortObjectSpec createOutSpec( //
        final DBSessionPortObjectSpec sessionSpec, //
        final DataTypeMappingConfiguration<SQLType> externalToKnime, //
        final ConfigureExecutionMonitor exec, //
        final DBTableSelectNodeSettings settings, //
        final FlowVariableProvider flowVariableProvider) throws InvalidSettingsException {

        return DBDataPortObjectSpec.create( //
            exec, //
            sessionSpec.getSessionID(), //
            sessionSpec.getKnimeToExternalTypeMapping(), //
            DataTypeMappingConfigurationData.from(externalToKnime), //
            () -> createDBDataObject( //
                exec, //
                sessionSpec.getDBSession(), //
                externalToKnime, //
                settings, //
                flowVariableProvider //
            ) //
        );
    }

    @Override
    public PortObjectSpec[] configure(final DBSessionPortObjectSpec[] inSpecs, final DBTableSelectNodeSettings settings)
        throws InvalidSettingsException {
        final DBSessionPortObjectSpec sessionSpec = inSpecs[0];

        final DBSession session = sessionSpec.getDBSession();
        final ConfigureExecutionMonitor exec = new ConfigureExecutionMonitor(session);
        var externalToKnime = createExternalToKnimeTypeMapping(sessionSpec, settings);

        if (!externalToKnime.isValid()) {
            throw new InvalidSettingsException("The data type mapping configuration is not valid.");
        }

        return new PortObjectSpec[]{ //
            createOutSpec( //
                sessionSpec, //
                externalToKnime, //
                exec, //
                settings, //
                this //
            ) //
        };
    }

    @Override
    public PortObject[] execute(final DBSessionPortObject[] inObjects, final DBTableSelectNodeSettings settings,
        final ExecutionContext exec) throws Exception {
        final DBSessionPortObject portObject = inObjects[0];
        final DBSession session = portObject.getDBSession();
        var externalToKnime = createExternalToKnimeTypeMapping(portObject, settings);

        final DBDataObject data = createDBDataObject(exec, session, externalToKnime, settings, this);

        return new PortObject[]{ //
            new DBDataPortObject( //
                session.getSessionInformation(), //
                portObject.getKnimeToExternalTypeMapping(), //
                DataTypeMappingConfigurationData.from(externalToKnime), //
                data //
            ) //
        };
    }

    @Override
    protected void validateSettings(final DBTableSelectNodeSettings settings) throws InvalidSettingsException {
        if (settings.m_customQuery.isPresent()) {
            var query = settings.m_customQuery.get();
            if (StringUtils.isBlank(query)) {
                throw new InvalidSettingsException(MESSAGE_QUERY_MUST_BE_ENTERED);
            }
        } else {
            settings.m_dbTableSelection.validateSchemaAndTable();
        }

        DBInputTypeMappingParameters.validateByNameSettings(settings.m_typeMappingSettings.m_byNameSettings);
        DBInputTypeMappingParameters.validateByTypeSettings(settings.m_typeMappingSettings.m_byTypeSettings);
    }

    private static DataTypeMappingConfiguration<SQLType> createExternalToKnimeTypeMapping( //
        final DBPortObject portObject, //
        final DBTableSelectNodeSettings settings //
    ) throws InvalidSettingsException {

        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(portObject.getDBSession().getDBType());

        var typeMappingConfiguration = DBTypeMappingUtils.createInputMapping( //
            mappingService, //
            settings.m_typeMappingSettings.m_byNameSettings, //
            settings.m_typeMappingSettings.m_byTypeSettings //
        );

        return portObject.getExternalToKnimeTypeMapping() //
            .resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME) //
            .with(typeMappingConfiguration);
    }

    private static DBDataObject createDBDataObject( //
        final ExecutionMonitor exec, //
        final DBSession session, //
        final DataTypeMappingConfiguration<SQLType> externalToKnime, //
        final DBTableSelectNodeSettings settings, //
        final FlowVariableProvider flowVariableProvider)
        throws CanceledExecutionException, InvalidSettingsException, SQLException {

        var dbTable = new DefaultDBTable( //
            settings.m_dbTableSelection.getTableName(), //
            settings.m_dbTableSelection.getSchemaName(), //
            settings.m_dbTableSelection.getCatalogName()//
        );

        final SQLQuery selectTableStatement = createSelectFromTableStatement( //
            settings.m_customQuery.isPresent(), //
            dbTable, //
            settings.m_customQuery.orElse(""), //
            session, //
            flowVariableProvider //
        );

        return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, selectTableStatement, externalToKnime);
    }
}
