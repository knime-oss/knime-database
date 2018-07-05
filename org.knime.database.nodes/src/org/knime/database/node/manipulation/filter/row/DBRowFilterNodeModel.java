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

import java.util.Optional;

import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.DBDataObject;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.DBMetadataReader;
import org.knime.database.agent.rowfilter.Condition;
import org.knime.database.agent.rowfilter.DBRowFilter;
import org.knime.database.agent.rowfilter.filter.registry.DatabaseConditionFilterRegistry;
import org.knime.database.agent.rowfilter.type.validator.DatabaseTypeValidatorRegistry;
import org.knime.database.node.DBDataNodeModel;
import org.knime.database.node.manipulation.filter.row.condition.SettingsModelConditionFilter;
import org.knime.database.session.DBSession;

/**
 * Database column filter node model.
 *
 * @author Mor Kalla
 */
final class DBRowFilterNodeModel extends DBDataNodeModel {

    /**
     * Config key for conditions.
     */
    static final String CFG_CONDITIONS = "conditions";

    private final SettingsModelConditionFilter m_settings = new SettingsModelConditionFilter(CFG_CONDITIONS,
        new DatabaseConditionFilterRegistry(), new DatabaseTypeValidatorRegistry());

    @Override
    protected DBDataObject configure(final DBSession session, final DBDataObject data) throws InvalidSettingsException {

        final DBRowFilter rowFilterAgent = session.getAgent(DBRowFilter.class);
        m_settings.updateRegistries(rowFilterAgent.getConditionFilterRegistry(),
            rowFilterAgent.getTypeValidatorRegistry());

        final Optional<Condition> condition = m_settings.getElementTree();
        final ExecutionMonitor exec = new ExecutionMonitor();

        if (condition.isPresent()) {
            try {
                final SQLQuery newQuery = rowFilterAgent.createFilteredQuery(exec, data.getQuery(), condition.get());

                return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, newQuery);

            } catch (Exception e) {
                throw new InvalidSettingsException(e);
            }
        } else {
            setWarningMessage("Empty options. Will return the input query.");
            return data;
        }
    }

    @Override
    protected DBDataObject execute(final ExecutionContext exec, final DBSession session, final DBDataObject data)
        throws Exception {

        final DBRowFilter rowFilterAgent = session.getAgent(DBRowFilter.class);
        m_settings.updateRegistries(rowFilterAgent.getConditionFilterRegistry(),
            rowFilterAgent.getTypeValidatorRegistry());

        final Optional<Condition> condition = m_settings.getElementTree();

        if (condition.isPresent()) {
            final SQLQuery newQuery = rowFilterAgent.createFilteredQuery(exec, data.getQuery(), condition.get());

            return session.getAgent(DBMetadataReader.class).getDBDataObject(exec, newQuery);
        } else {
            setWarningMessage("Empty options. Will return the input query.");
            return data;
        }
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_settings.saveSettingsTo(settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_settings.validateSettings(settings);
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_settings.loadSettingsFrom(settings);
    }

}
