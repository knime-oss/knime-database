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

package org.knime.database.node.io.insert;

import java.sql.SQLType;

import org.knime.core.node.ExecutionMonitor;
import org.knime.database.agent.writer.DBWriter;
import org.knime.database.agent.writer.InputData;
import org.knime.database.agent.writer.InsertParameters;
import org.knime.database.agent.writer.UIParameters;
import org.knime.database.agent.writer.dml.DMLResult;
import org.knime.database.agent.writer.dml.DMLStatusListener;
import org.knime.database.model.DBTable;
import org.knime.database.node.io.DBManipulationConfig;
import org.knime.database.node.io.DBManipulationNodeModel;
import org.knime.database.session.DBSession;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

/**
 * Node model class for Database Writer node.
 * @deprecated
 *
 * @author Tobias Koetter, KNIME
 */
@Deprecated
public class DBInsertNodeModel extends DBManipulationNodeModel<InsertParameters> {

    /**
     * Constructor for DBInsertNodeModel.
     *
     * @param config the {@link DBManipulationConfig} validation, save and load logic
     * @param statusColumnPrefix represent a prefix for status column's title
     *
     */
    public DBInsertNodeModel(final DBManipulationConfig config, final String statusColumnPrefix) {
        super(config, statusColumnPrefix);
    }

    @Override
    protected InsertParameters createParameters(final UIParameters uiParameters, final InputData inputData,
        final String[] setColumns, final String[] whereColumns,
        final DataTypeMappingConfiguration<SQLType> knimeToExternal, final DMLStatusListener statusListener) {
        return statusListener == null // Forced line break.
            ? new InsertParameters(uiParameters, inputData, setColumns, knimeToExternal)
            : new InsertParameters(uiParameters, inputData, setColumns, knimeToExternal, statusListener);
    }

    @Override
    protected DMLResult executeWriter(final ExecutionMonitor exec, final DBSession session, final DBWriter writer,
        final InsertParameters params, final DBTable table) throws Exception {
        return writer.insert(exec, table, params);
    }

}
