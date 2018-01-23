/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   Oct 24, 2017 (Viktor_Buria): created
 */
package org.knime.database.extension.db2;

import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.impl.model.DBTableName;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.api.statement.pivot.PivotStatementGenerator;
import org.knime.database.statement.DefaultDBStatementGenerator;

/**
 *
 * @author Viktor Buria, KNIME
 */
public class DB2StatementGenerator extends DefaultDBStatementGenerator {

    /**
     * @param statementManipulator
     * @param pivotStatementGenerator
     */
    public DB2StatementGenerator(final DBStatementManipulator statementManipulator,
        final PivotStatementGenerator pivotStatementGenerator) {
        super(statementManipulator, pivotStatementGenerator);
    }

    @Override
    public SQLQuery getDropTableStatement(final DBTableName table, final boolean cascade) {
        // DB2 does not support the cascade option
        return super.getDropTableStatement(table, false);
    }

    @Override
    public SQLQuery[] getCreateTableAsSelectStatement(final DBTableName table, final SQLQuery sql) {
        return new SQLQuery[]{
            new SQLQuery(String.format("CREATE TABLE %s AS (%s) WITH NO DATA",
                m_statementManipulator.getSQLTableName(table), sql.getQuery())),
            new SQLQuery(
                String.format("INSERT INTO %s (%s)", m_statementManipulator.getSQLTableName(table), sql.getQuery()))};
    }

}
