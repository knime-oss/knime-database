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

package org.knime.database.node.manipulation.executor;

import java.util.Arrays;
import java.util.NoSuchElementException;

import org.apache.commons.lang3.StringUtils;
import org.knime.base.util.flowvariable.FlowVariableProvider;
import org.knime.base.util.flowvariable.FlowVariableResolver;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelBoolean;
import org.knime.core.node.defaultnodesettings.SettingsModelString;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.SQLCommand;
import org.knime.database.agent.ddl.DBStructureManipulator;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.util.DBNodeModelHelper;
import org.knime.database.port.DBSessionPortObject;

/**
 * Node model class for database sql executor node.
 *
 * @author Mor Kalla
 */
final class DBExecutorNodeModel extends DBNodeModel implements FlowVariableProvider {

    private static final String INVALID_STMT_EXCEPTION = "Please provide a SQL statement";

    /**
     * Config key for multiple statement option.
     */
    static final String CFG_MULTIPLE_STATEMENT = "multipleStatement";

    /**
     * Config key for multiple statement separator option.
     */
    static final String CFG_STATEMENT_SEPARATOR = "statementSeparator";

    /**
     * Config key for statement option.
     */
    static final String CFG_STATEMENT = "statement";

    /**
     * Default value for multiple statement option.
     */
    static final boolean DEFAULT_VALUE_MULTIPLE_STATEMENT = false;

    /**
     * Default value for multiple statement separator option.
     */
    static final String DEFAULT_VALUE_STATEMENT_SEPARATOR = ";";

    /**
     * Default value for statement option.
     */
    static final String DEFAULT_VALUE_STATEMENT = "";

    private final SettingsModelBoolean m_multipleStatement = createMultipleStatementModel();

    private final SettingsModelString m_statementSeparator = createStatementSeparatorModel();

    private final SettingsModelString m_statement = createStatementModel();

    /**
     * Creates a new settings model for multiple statement option.
     *
     * @return the {@link SettingsModelBoolean} object
     */
    static SettingsModelBoolean createMultipleStatementModel() {
        return new SettingsModelBoolean(CFG_MULTIPLE_STATEMENT, DEFAULT_VALUE_MULTIPLE_STATEMENT);
    }

    /**
     * Creates a new settings model for statement separator option.
     *
     * @return the {@link SettingsModelString} object
     */
    private static SettingsModelString createStatementSeparatorModel() {
        return new SettingsModelString(CFG_STATEMENT_SEPARATOR, DEFAULT_VALUE_STATEMENT_SEPARATOR);
    }

    /**
     * Creates a new settings model for the statement.
     *
     * @return the {@link SettingsModelString} object
     */
    private static SettingsModelString createStatementModel() {
        return new SettingsModelString(CFG_STATEMENT, DEFAULT_VALUE_STATEMENT);
    }

    /**
     * Constructor for DBExecutorNodeModel.
     */
    DBExecutorNodeModel() {
        super(new PortType[]{DBSessionPortObject.TYPE}, new PortType[]{DBSessionPortObject.TYPE});
    }

    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        //check that the connection is available and valid
        DBNodeModelHelper.asDBSessionPortObjectSpec(inSpecs[0]);
        parseStatementAndReplaceVariables();
        return inSpecs;
    }

    @Override
    protected PortObject[] execute(final PortObject[] inData, final ExecutionContext exec)
        throws CanceledExecutionException, Exception {
        final DBSessionPortObject sessionPortObject = (DBSessionPortObject)inData[0];

        final SQLCommand[] statements = Arrays.stream(getStatements()).filter(s -> !StringUtils.isBlank(s))
            .map(SQLCommand::new).toArray(SQLCommand[]::new);

        sessionPortObject.getDBSession().getAgent(DBStructureManipulator.class).executeStatements(exec, statements);
        return inData;
    }

    private String[] getStatements() throws InvalidSettingsException {
        final String statement = parseStatementAndReplaceVariables();
        return m_multipleStatement.getBooleanValue()
            ? statement.split(m_statementSeparator.getJavaUnescapedStringValue()) : new String[]{statement};
    }

    private String parseStatementAndReplaceVariables() throws InvalidSettingsException {
        final String stmt = m_statement.getStringValue();
        if (stmt == null || stmt.trim().isEmpty()) {
            throw new InvalidSettingsException(INVALID_STMT_EXCEPTION);
        }
        try {
            return FlowVariableResolver.parse(stmt, this);
        } catch (NoSuchElementException nse) {
            throw new InvalidSettingsException(nse.getMessage(), nse);
        }
    }

    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_multipleStatement.saveSettingsTo(settings);
        m_statementSeparator.saveSettingsTo(settings);
        m_statement.saveSettingsTo(settings);
    }

    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_multipleStatement.validateSettings(settings);
        m_statementSeparator.validateSettings(settings);
        m_statement.validateSettings(settings);
        final String stmt = ((SettingsModelString)m_statement.createCloneWithValidatedValue(settings)).getStringValue();
        if (stmt == null || stmt.trim().isEmpty()) {
            throw new InvalidSettingsException(INVALID_STMT_EXCEPTION);
        }
    }

    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_multipleStatement.loadSettingsFrom(settings);
        m_statementSeparator.loadSettingsFrom(settings);
        m_statement.loadSettingsFrom(settings);
    }

}
