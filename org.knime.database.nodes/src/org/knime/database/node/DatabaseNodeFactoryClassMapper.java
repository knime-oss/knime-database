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
 *   Oct 12, 2018 (Mor Kalla): created
 */
package org.knime.database.node;

import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeFactoryClassMapper;
import org.knime.core.node.NodeModel;
import org.knime.database.node.io.insert.DBInsertNodeFactory;
import org.knime.database.node.io.parameterizedquery.ParameterizedDBSQLQueryNodeFactory;
import org.knime.database.node.io.reader.DBReadNodeFactory;
import org.knime.database.node.io.update.DBUpdateNodeFactory;
import org.knime.database.node.manipulation.binning.apply.DBBinnerApplyNodeFactory;
import org.knime.database.node.manipulation.binning.auto.DBBinnerAutoNodeFactory;
import org.knime.database.node.manipulation.binning.numeric.DBBinnerNumericNodeFactory;
import org.knime.database.node.manipulation.columnrename.DBRenameColumnNodeFactory;
import org.knime.database.node.manipulation.columnrename.regex.DBRenameColumnRegexNodeFactory;
import org.knime.database.node.manipulation.executor.DBExecutorNodeFactory;
import org.knime.database.node.manipulation.filter.column.DBFilterColumnNodeFactory;
import org.knime.database.node.manipulation.filter.row.DBFilterRowNodeFactory;
import org.knime.database.node.manipulation.groupby.DBGroupByNodeFactory;
import org.knime.database.node.manipulation.joiner.DBJoinNodeFactory;
import org.knime.database.node.manipulation.pivot.DBPivotNodeFactory;
import org.knime.database.node.manipulation.query.DBSQLQueryNodeFactory;
import org.knime.database.node.manipulation.sampling.sampling.DBSampleNodeFactory;
import org.knime.database.node.manipulation.sorter.DBSortNodeFactory;
import org.knime.database.node.utility.droptable.DBTableDropNodeFactory;
import org.knime.database.node.utility.tablecreator.DBTableCreateNodeFactory;
import org.knime.database.node.utility.tableselector.DBTableSelectNodeFactory;

/**
 * Implementation of {@link NodeFactoryClassMapper} for database nodes.
 *
 * @author Mor Kalla
 */
public class DatabaseNodeFactoryClassMapper extends NodeFactoryClassMapper {

    private static final String NODE_PACKAGE_BASE = "org.knime.database.node.";

    private static final String NODE_PACKAGE_MANIPULATION = NODE_PACKAGE_BASE + "manipulation.";

    private static final String NODE_PACKAGE_IO = NODE_PACKAGE_BASE + "io.";

    private static final String NODE_PACKAGE_UTILITY = NODE_PACKAGE_BASE + "utility.";

    @Override
    public NodeFactory<? extends NodeModel> mapFactoryClassName(final String factoryClassName) {

        NodeFactory<? extends NodeModel> factory = null;
        switch (factoryClassName) {
            case NODE_PACKAGE_MANIPULATION + "binning.apply.DBApplyBinnerNodeFactory":
                factory = new DBBinnerApplyNodeFactory();
                break;
            case NODE_PACKAGE_MANIPULATION + "binning.auto.DBAutoBinnerNodeFactory":
                factory = new DBBinnerAutoNodeFactory();
                break;
            case NODE_PACKAGE_MANIPULATION + "binning.numeric.DBNumericBinnerNodeFactory":
                factory = new DBBinnerNumericNodeFactory();
                break;
            case NODE_PACKAGE_MANIPULATION + "filter.column.DBColumnFilterNodeFactory":
                factory = new DBFilterColumnNodeFactory();
                break;
            case NODE_PACKAGE_MANIPULATION + "filter.row.DBRowFilterNodeFactory":
                factory = new DBFilterRowNodeFactory();
                break;
            case NODE_PACKAGE_MANIPULATION + "columnrename.DBColumnRenameNodeFactory":
                factory = new DBRenameColumnNodeFactory();
                break;
            case NODE_PACKAGE_MANIPULATION + "columnrename.regex.DBColumnRenameRegexNodeFactory":
                factory = new DBRenameColumnRegexNodeFactory();
                break;
            case NODE_PACKAGE_MANIPULATION + "query.DBQueryNodeFactory":
                factory = new DBSQLQueryNodeFactory();
                break;
            case NODE_PACKAGE_MANIPULATION + "sampling.sampling.DBSamplingNodeFactory":
                factory = new DBSampleNodeFactory();
                break;
            case NODE_PACKAGE_MANIPULATION + "sorter.DBSorterNodeFactory":
                factory = new DBSortNodeFactory();
                break;
            case NODE_PACKAGE_MANIPULATION + "joiner.DBJoinerNodeFactory":
                factory = new DBJoinNodeFactory();
                break;
            case NODE_PACKAGE_MANIPULATION + "groupby.DBGroupByNodeFactory":
                factory = new DBGroupByNodeFactory();
                break;
            case NODE_PACKAGE_MANIPULATION + "pivot.DBPivotNodeFactory":
                factory = new DBPivotNodeFactory();
                break;
            case NODE_PACKAGE_MANIPULATION + "executor.DBSQLExecutorNodeFactory":
                factory = new DBExecutorNodeFactory();
                break;
            case NODE_PACKAGE_IO + "update.DBUpdateNodeFactory":
                factory = new DBUpdateNodeFactory();
                break;
            case NODE_PACKAGE_IO + "writer.DBWriterNodeFactory":
                factory = new DBInsertNodeFactory();
                break;
            case NODE_PACKAGE_IO + "reader.DBReaderNodeFactory":
                factory = new DBReadNodeFactory();
                break;
            case NODE_PACKAGE_IO + "parameterizedquery.ParameterizedDBQueryNodeFactory":
                factory = new ParameterizedDBSQLQueryNodeFactory();
                break;
            case NODE_PACKAGE_UTILITY + "tableselector.DBTableSelectorNodeFactory":
                factory = new DBTableSelectNodeFactory();
                break;
            case NODE_PACKAGE_UTILITY + "droptable.DBDropTableNodeFactory":
                factory = new DBTableDropNodeFactory();
                break;
            case NODE_PACKAGE_UTILITY + "tablecreator.DBTableCreatorNodeFactory":
                factory = new DBTableCreateNodeFactory();
                break;
        }

        return factory;
    }

}
