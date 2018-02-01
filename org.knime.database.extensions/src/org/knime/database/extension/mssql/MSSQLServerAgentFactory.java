/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.extension.mssql;

import org.knime.core.util.Version;
import org.knime.database.DBType;
import org.knime.database.agent.DBAgent;
import org.knime.database.agent.DBAgentFactory;
import org.knime.database.agent.DBAgentParameters;
import org.knime.database.agent.impl.DefaultDBAgent;
import org.knime.database.dialect.DBStatementGenerator;
import org.knime.database.dialect.DBStatementManipulator;
import org.knime.database.dialect.impl.pivot.CasePivotStatementGenerator;
import org.knime.database.dialect.pivot.PivotStatementGenerator;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class MSSQLServerAgentFactory implements DBAgentFactory {

    /**
     * {@inheritDoc}
     */
    @Override
    public DBType getDBType() {
        return DBType.MS_SQL_SERVER;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Version getSupportedDBVersion() {
        return new Version(1, 3, 0);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DBAgent createAgent(final DBAgentParameters agentParameters) {
        final DefaultDBAgent.Builder builder =
            DefaultDBAgent.builder(getDBType(), getSupportedDBVersion(), agentParameters);

        final DBStatementManipulator statementManipulator =
            new MSSQLServerStatementManipulator(agentParameters.getKnimedbProperties());
        final PivotStatementGenerator pivotStatementGenerator = new CasePivotStatementGenerator();
        final DBStatementGenerator statementGenerator =
            new MSSQLServerStatementGenerator(statementManipulator, pivotStatementGenerator);

        return builder.withDbStatementManipulator(statementManipulator).withDbStatementGenerator(statementGenerator)
            .build();
    }

}
