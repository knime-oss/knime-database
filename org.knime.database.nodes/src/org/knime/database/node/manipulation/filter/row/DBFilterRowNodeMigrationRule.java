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

package org.knime.database.node.manipulation.filter.row;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.knime.base.data.filter.row.dialog.model.Operator;
import org.knime.core.data.DataType;
import org.knime.core.data.def.DoubleCell;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.config.Config;
import org.knime.database.DBType;
import org.knime.database.agent.rowfilter.DBOperators;
import org.knime.workflow.migration.MigrationException;
import org.knime.workflow.migration.MigrationMessage.Severity;
import org.knime.workflow.migration.MigrationNodeMatchResult;
import org.knime.workflow.migration.NodeMigrationAction;
import org.knime.workflow.migration.NodeMigrationRule;
import org.knime.workflow.migration.NodeSettingsMigrationManager;
import org.knime.workflow.migration.model.MigrationNode;

/**
 * Node migration rule for the <em>Database Row Filter</em> node.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class DBFilterRowNodeMigrationRule extends NodeMigrationRule {

    private static final String COLUMN_TYPE_STRING = "Filter column data type was guessed to be string.";

    private static final String COLUMN_TYPE_GUESSED = "Filter column data type was guessed based on filter value.";

    /**Pattern to get the left and right value of a BETWEEN operator.*/
    public static final Pattern AND_PATTERN = Pattern.compile("(.+) AND (.+)", Pattern.CASE_INSENSITIVE);

    @Override
    protected Class<? extends NodeFactory<?>> getReplacementNodeFactoryClass(final MigrationNode migrationNode,
        final MigrationNodeMatchResult matchResult) {
        return DBFilterRowNodeFactory.class;
    }

    @Override
    protected MigrationNodeMatchResult match(final MigrationNode migrationNode) {
        return MigrationNodeMatchResult.of(migrationNode, "org.knime.base.node.io.database.DBRowFilterNodeFactory"
            .equals(migrationNode.getOriginalNodeFactoryClassName()) ? NodeMigrationAction.REPLACE : null);
    }

    @Override
    protected void migrate(final MigrationNode migrationNode, final MigrationNodeMatchResult matchResult)
        throws MigrationException {
        // Ports
        associateEveryOriginalPortWithNew(migrationNode);

        // Settings
        final NodeSettingsMigrationManager settingsManager = createSettingsManager(migrationNode);

        //convert the model settings
        final StringBuilder buf = new StringBuilder("Please validate the node settings before execution. ");
        try {
            final NodeSettingsRO sourceSettings = settingsManager.getSourceModelSettings();
            final String colName = sourceSettings.getString("column");
            final String operator = sourceSettings.getString("operator");
            final String value = sourceSettings.getString("value", "").trim();

            final String[] outValues;
            final DataType outType;
            final Operator outOperator;
            switch (operator) {
                case "=":
                    buf.append(COLUMN_TYPE_GUESSED);
                    outType = guessDataType(value);
                    outValues = new String[] {getOutValue(outType, value)};
                    outOperator = DBOperators.EQUAL;
                    break;
                case "!=":
                case "<>":
                    buf.append(COLUMN_TYPE_GUESSED);
                    outType = guessDataType(value);
                    outValues = new String[] {getOutValue(outType, value)};
                    outOperator = DBOperators.NOT_EQUAL;
                    break;
                case ">":
                    buf.append(COLUMN_TYPE_GUESSED);
                    outType = guessDataType(value);
                    outValues = new String[] {getOutValue(outType, value)};
                    outOperator = DBOperators.GREATER;
                    break;
                case "<":
                    buf.append(COLUMN_TYPE_GUESSED);
                    outType = guessDataType(value);
                    outValues = new String[] {getOutValue(outType, value)};
                    outOperator = DBOperators.LESS;
                    break;
                case ">=":
                    buf.append(COLUMN_TYPE_GUESSED);
                    outType = guessDataType(value);
                    outValues = new String[] {getOutValue(outType, value)};
                    outOperator = DBOperators.GREATER_OR_EQUAL;
                    break;
                case "<=":
                    buf.append(COLUMN_TYPE_GUESSED);
                    outType = guessDataType(value);
                    outValues = new String[] {getOutValue(outType, value)};
                    outOperator = DBOperators.LESS_OR_EQUAL;
                    break;
                case "BETWEEN":
                    buf.append("Filter column data type was guessed based on the two filter values.");
                    final Matcher matcher = AND_PATTERN.matcher(value);
                    if (matcher.matches()) {
                        final String leftValue = matcher.group(1).trim();
                        final String rightValue = matcher.group(2).trim();
                        final DataType leftType = guessDataType(leftValue);
                        final DataType rightType = guessDataType(rightValue);
                        outType = DataType.getCommonSuperType(leftType, rightType);
                        outValues = new String[] {getOutValue(leftType, leftValue), getOutValue(rightType, rightValue)};
                    } else {
                        outType = StringCell.TYPE;
                        outValues = new String[] {value, ""};
                    }
                    outOperator = DBOperators.BETWEEN;
                    break;
                case "LIKE":
                    buf.append(COLUMN_TYPE_STRING);
                    outType = StringCell.TYPE;
                    outValues = new String[] {removeQuotes(value)};
                    outOperator = DBOperators.LIKE;
                    break;
                case "IN":
                    buf.append("In operator not supported and was replaced with equal.");
                    outType = StringCell.TYPE;
                    outValues = new String[] {removeQuotes(value)};
                    outOperator = DBOperators.EQUAL;
                    break;
                case "IS NULL":
                    buf.append(COLUMN_TYPE_STRING);
                    outType = StringCell.TYPE;
                    outValues = new String[0];
                    outOperator = DBOperators.IS_NULL;
                    break;
                case "IS NOT NULL":
                    buf.append(COLUMN_TYPE_STRING);
                    outType = StringCell.TYPE;
                    outValues = new String[0];
                    outOperator = DBOperators.IS_NOT_NULL;
                    break;
                default:
                    throw new IllegalArgumentException("Unknown operator: " + operator);
            }
            final NodeSettingsWO destSettings = settingsManager.getDestinationModelSettings();
            destSettings.addString("dbType", DBType.DEFAULT.getId());
            final Config c1 = destSettings.addConfig("conditions").addConfig("condition_1");
            c1.addInt("id", 1);

            final Config cSpec = c1.addConfig("columnSpec");
            cSpec.addString("name", colName);
            cSpec.addDataType("dataType", outType);

            final Config op = c1.addConfig("operation");
            op.addStringArray("values", outValues);
            final Config opOp = op.addConfig("operator");
            opOp.addString("id", outOperator.getId());
            opOp.addString("name", outOperator.getName());

        } catch (Exception ex) {
            migrationNode.addMessage(Severity.WARNING,
                "Settings could not be migrated: " + ex.getMessage());
            return;
        }

        // Miscellaneous settings
        settingsManager.copyAllMiscellaneousSettings().toIdentical();
        migrationNode.addMessage(Severity.WARNING, buf.toString());
    }

    private DataType guessDataType(final String value) {
        if (isQuoted(value)) {
            return StringCell.TYPE;
        }
        try {
            Integer.parseInt(value);
            return IntCell.TYPE;
        } catch (NumberFormatException e) {
            try {
                Long.parseLong(value);
                return LongCell.TYPE;
            } catch (NumberFormatException ex) {
                try {
                    Double.parseDouble(value);
                    return DoubleCell.TYPE;
                } catch (NumberFormatException exx) {
                    //fallback is string cell
                    return StringCell.TYPE;
                }
            }
        }
    }

    private boolean isQuoted(final String value) {
        return (value.startsWith("'") && value.endsWith("'"))
                || value.startsWith("\"") && value.endsWith("\"");
    }

    private String removeQuotes(final String value) {
        if (isQuoted(value)) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    private String getOutValue(final DataType type, final String value) {
        if (type.equals(StringCell.TYPE)) {
            return removeQuotes(value);
        }
        return value;
    }
}
