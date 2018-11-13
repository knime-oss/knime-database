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
 * -------------------------------------------------------------------
 *
 * History
 *   Jun 11, 2018 (Mor Kalla): created
 *
 */
package org.knime.database.node.manipulation.filter.row;

import org.knime.core.data.DataTableSpec;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.rowfilter.component.RowFilterConfig;
import org.knime.core.node.rowfilter.model.GroupType;
import org.knime.core.node.rowfilter.model.Node;
import org.knime.database.DBDataObject;
import org.knime.database.DBType;
import org.knime.database.DBTypeRegistry;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.rowfilter.DBGroupTypes;
import org.knime.database.agent.rowfilter.DBRowFilter;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.DBDataNodeModel;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

/**
 * Database column filter node model.
 *
 * @author Mor Kalla
 */
final class DBFilterRowNodeModel extends DBDataNodeModel {

    /**
     * Configuration key for conditions.
     */
    static final String CFG_CONDITIONS = "conditions";

    /**
     * Configuration key for database type.
     */
    static final String KEY_DB_TYPE = "dbType";

    /**
     * Available {@link GroupType}s for the database Row Filter.
     */
    static final GroupType[] GROUP_TYPES = new GroupType[]{DBGroupTypes.AND, DBGroupTypes.OR};

    private final RowFilterConfig m_config = new RowFilterConfig(CFG_CONDITIONS, GROUP_TYPES);

    private DBType m_dbType;

    private DataTableSpec m_dataTableSpec;

    @Override
    protected DBDataPortObjectSpec configure(final DBDataPortObjectSpec portSpec) throws InvalidSettingsException {

        m_dbType = portSpec.getDBSession().getDBType();

        m_dataTableSpec = portSpec.getData().getKNIMETableSpec();

        m_config.validate(m_dataTableSpec, DBOperatorRegistry.getInstance(m_dbType));

        return super.configure(portSpec);
    }

    @Override
    protected DBDataObject createDataObject(final ExecutionMonitor exec, final DBSession session,
        final DBDataObject data, final DataTypeMappingConfigurationData externalToKnime) throws Exception {

        final DBRowFilter rowFilterAgent = session.getAgent(DBRowFilter.class);

        final Node root = m_config.getRoot();
        if (root != null) {
            final DBOperatorRegistry operatorRegistry = DBOperatorRegistry.getInstance(m_dbType);

            final SQLQuery newQuery = rowFilterAgent.createFilteredQuery(data.getQuery(), root, operatorRegistry);

            final DBTypeMappingService<?, ?> mappingService =
                DBTypeMappingRegistry.getInstance().getDBTypeMappingService(session.getDBType());
            return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, newQuery,
                externalToKnime.resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME));
        } else {
            setWarningMessage("Filters were not specified. Returning an original query.");
            return data;
        }
    }

    @Override
    protected void resetInternal() {
        m_dbType = null;
        m_dataTableSpec = null;
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        settings.addString(KEY_DB_TYPE, m_dbType.getId());
        m_config.saveSettingsTo(settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        final DBType dbType =
            DBTypeRegistry.getInstance().getRegisteredDBType(settings.getString(KEY_DB_TYPE)).orElse(null);
        m_config.validateSettings(settings, m_dataTableSpec, DBOperatorRegistry.getInstance(dbType));
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_dbType = DBTypeRegistry.getInstance().getRegisteredDBType(settings.getString(KEY_DB_TYPE)).orElse(null);
        m_config.loadValidatedSettingsFrom(settings);
    }

}
