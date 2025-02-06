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

package org.knime.database.util.query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.knime.core.node.NodeLogger;
import org.knime.database.DBType;
import org.knime.database.SQLQuery;

import net.sf.jsqlparser.expression.Alias;
import net.sf.jsqlparser.expression.DoubleValue;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import net.sf.jsqlparser.expression.MySQLIndexHint;
import net.sf.jsqlparser.expression.Parenthesis;
import net.sf.jsqlparser.expression.SQLServerHints;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.expression.operators.conditional.OrExpression;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.select.AllColumns;
import net.sf.jsqlparser.statement.select.AllTableColumns;
import net.sf.jsqlparser.statement.select.Distinct;
import net.sf.jsqlparser.statement.select.Fetch;
import net.sf.jsqlparser.statement.select.First;
import net.sf.jsqlparser.statement.select.FromItem;
import net.sf.jsqlparser.statement.select.GroupByElement;
import net.sf.jsqlparser.statement.select.Join;
import net.sf.jsqlparser.statement.select.KSQLWindow;
import net.sf.jsqlparser.statement.select.Limit;
import net.sf.jsqlparser.statement.select.Offset;
import net.sf.jsqlparser.statement.select.OrderByElement;
import net.sf.jsqlparser.statement.select.Pivot;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.SelectBody;
import net.sf.jsqlparser.statement.select.SelectExpressionItem;
import net.sf.jsqlparser.statement.select.SelectItem;
import net.sf.jsqlparser.statement.select.SetOperationList;
import net.sf.jsqlparser.statement.select.SubSelect;
import net.sf.jsqlparser.statement.select.Top;
import net.sf.jsqlparser.statement.select.UnPivot;
import net.sf.jsqlparser.util.cnfexpression.MultipleExpression;
import net.sf.jsqlparser.util.validation.Validation;
import net.sf.jsqlparser.util.validation.ValidationError;
import net.sf.jsqlparser.util.validation.feature.DatabaseType;

/**
 * Utility class that tries to flatten a SQL query with a single sub select e.g. SELECT * FROM (SELECT * FROM T).
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class SQLQueryFlattener {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(SQLQueryFlattener.class);

    private final SQLQuery m_sqlQuery;

    private SQLQuery m_optSQL;

    //Maps the name or alias of the inner column to its item
    private final Map<String, SelectExpressionItem> m_innerColMap = new HashMap<>();

    //Maps the alias used in the inner statement to the element in the outer statement
    private final Map<String, SelectItem> m_innerToOuterMap = new HashMap<>();

    /**
     * Constructor.
     *
     * @param sqlQuery the SQL statement to optimize
     */
    public SQLQueryFlattener(final SQLQuery sqlQuery) {
        m_sqlQuery = sqlQuery;
    }

    /**
     * Returns the optimized SQL statement if supported otherwise it returns the original query.
     *
     * @return the optimized SQL statement if supported otherwise it returns the original query
     * @see #optimized()
     */
    public SQLQuery getOptimizedQuery() {
        if (m_optSQL == null) {
            final SQLQuery optSQL = parseAndFlatten(m_sqlQuery);
            m_optSQL = optSQL;
        }
        return m_optSQL;
    }

    /**
     * Returns <code>true</code> if the query was optimized otherwise <code>false</code>.
     *
     * @return <code>true</code> if the query was optimized
     * @see #getOptimizedQuery()
     */
    public boolean optimized() {
        return !m_sqlQuery.equals(getOptimizedQuery());
    }

    /**
     * Validates the given SQL query.
     *
     * @param sql the sql string to validate
     * @param dbType the {@link DBType} this query is intended for
     * @return <code>true</code> if the string is valid
     */
    public static boolean valid(final String sql, final DBType dbType) {
        final Validation validation = new Validation(List.of(getDatabaseType(dbType)), sql);
        final List<ValidationError> errors = validation.validate();
        for (ValidationError validationError : errors) {
            LOGGER.debug(validationError.getErrors());
        }
        return errors.isEmpty();
    }

    private static DatabaseType getDatabaseType(final DBType dbType) {
        switch (dbType.getId()) {
            case "oracle":
                return DatabaseType.ORACLE;
            case "mysql":
                return DatabaseType.MYSQL;
            case "mssqlserver":
                return DatabaseType.SQLSERVER;
            case "postgres":
                return DatabaseType.POSTGRESQL;
            case "h2":
                return DatabaseType.H2;
            default:
                return DatabaseType.ANSI_SQL;
        }
    }

    private SQLQuery parseAndFlatten(final SQLQuery sqlQuery) {
        //Keep outer columns and expressions as they are e.g. maintain table and column aliases
        //so we have to adapt the inner column and table aliases to the outer aliases!!!
        final SQLQuery optSQL;
        try {
            final Select select = (Select)CCJSqlParserUtil.parse(sqlQuery.getQuery());
            final SelectBody selectBody = select.getSelectBody();
            if (selectBody instanceof PlainSelect) {
                flattenPlainSelect((PlainSelect)selectBody);
                optSQL = new SQLQuery(select.toString());
            } else if (selectBody instanceof SetOperationList) {
                //this is the case for a UNION query
                final SetOperationList selectList = (SetOperationList)selectBody;
                final List<SelectBody> selects = selectList.getSelects();
                for (SelectBody unionSelectBody : selects) {
                    //loop over all inner selects and flatten them if they are PlainSelects otherwise ignore them
                    if (unionSelectBody instanceof PlainSelect) {
                        flattenPlainSelect((PlainSelect)unionSelectBody);
                    }
                }
                optSQL = new SQLQuery(select.toString());
            } else {
                throw new UnsupportedOperationException();
            }
        } catch (UnsupportedOperationException ex) {
            //we couldn't optimize the statement
            return sqlQuery;
        } catch (Exception ex) {
            LOGGER.debug("Exception parsing query: " + sqlQuery + ex);
            return sqlQuery;
        }
        return optSQL;
    }

    /**
     * Supports flattening simple single queries e.g. SELECT * FROM (SELECT * FROM tabl1) as t. Flattens the query in
     * place!!!
     *
     * @param plainSelect the select statement to flatten. Flattens the query in place!!!
     * @throws UnsupportedOperationException if the query can not be optimized
     */
    private void flattenPlainSelect(final PlainSelect plainSelect) throws UnsupportedOperationException {
        supported(plainSelect, false, false, false, false, false, true);
        final Alias outerTableAlias = plainSelect.getFromItem().getAlias();
        final FromItem fromItem = plainSelect.getFromItem();
        final PlainSelect innerPlainSelect;
        if ((fromItem instanceof SubSelect)) {
            final SubSelect subSelect = (SubSelect)fromItem;
            final SelectBody innerSelectBody = subSelect.getSelectBody();
            //supports only queries with a plain sub-select
            if (innerSelectBody instanceof PlainSelect) {
                innerPlainSelect = (PlainSelect)innerSelectBody;
            } else {
                throw new UnsupportedOperationException();
            }
        } else {
            //either a table and does not need any optimization or to complex for us
            throw new UnsupportedOperationException();
        }
        supported(innerPlainSelect, false, false, false, false, false, true);

        final List<SelectItem> combinedSelectItems =
            handleSelectColumns(outerTableAlias, innerPlainSelect, plainSelect);
        //in-place replacement of optimized SELECT clause
        plainSelect.withSelectItems(combinedSelectItems);

        //in-place replacement of LIMIT and TOP
        final Limit limit = handleLimit(innerPlainSelect, plainSelect);
        plainSelect.setLimit(limit);
        final Top top = handleTop(innerPlainSelect, plainSelect);
        plainSelect.setTop(top);

        //in-place replacement of optimized WHERE clause
        final Expression combinedWhere =
            handleWhere(outerTableAlias, innerPlainSelect.getWhere(), plainSelect.getWhere());
        plainSelect.withWhere(combinedWhere);

        //in-place replacement of the FROM clause
        final FromItem innerFromItem = innerPlainSelect.getFromItem();
        //this is a single table in the FROM clause
        if (innerFromItem instanceof Table) {
            final Table innerTable = (Table)innerFromItem;
            supported(innerTable);
            //use the outer alias for the inner table even if it does not exist
            innerTable.withAlias(outerTableAlias);
            plainSelect.withFromItem(innerTable);
        } else {
            throw new UnsupportedOperationException();
        }

        final List<OrderByElement> orderBy =
            handleOrderBy(outerTableAlias, innerPlainSelect.getOrderByElements(), plainSelect.getOrderByElements());
        //check if order by is
        plainSelect.withOrderByElements(orderBy);

        //in-place replacement of JOIN clause if it exists
        flattenJoin(plainSelect);
    }

    private List<SelectItem> handleSelectColumns(final Alias outerTableAlias, final PlainSelect innerPlainSelect,
        final PlainSelect outerPlainSelect) throws UnsupportedOperationException {
        final List<SelectItem> innerSelectItems = innerPlainSelect.getSelectItems();
        final List<SelectItem> outerSelectItems = outerPlainSelect.getSelectItems();
        if (isSelectAllColumn(innerSelectItems)) {
            //inner select returns all column so we can use the outer columns
            return outerSelectItems;
        }
        //replace
        final InnerColumnTableReplaceVisitor expressionVisitor = new InnerColumnTableReplaceVisitor(outerTableAlias);
        innerSelectItems.forEach(i -> i.accept(expressionVisitor));
        //loop over all inner select items and create the inner column map which maps the column alias and name
        //to the inner SelectExpressionItem
        for (SelectItem selectItem : innerSelectItems) {
            if (selectItem instanceof SelectExpressionItem) {
                final SelectExpressionItem item = (SelectExpressionItem)selectItem;
                final Expression expression = item.getExpression();
                final Alias alias = item.getAlias();
                if (alias == null) {
                    if (expression instanceof Column) {
                        //It's a column so we can use the column name in outer statement to reference it
                        final Column col = (Column)expression;
                        m_innerColMap.put(col.getColumnName(), item);
                    } else {
                        //it is not a column but has no alias to reference it outside of the inner statement
                        //-> no idea what to do
                        throw new UnsupportedOperationException();
                    }
                } else {
                    m_innerColMap.put(alias.getName(), item);
                }
            } else {
                throw new UnsupportedOperationException();
            }
        }

        final List<SelectItem> result = new ArrayList<>();
        for (SelectItem outerSelectItem : outerSelectItems) {
            if (outerSelectItem instanceof SelectExpressionItem) {
                final SelectExpressionItem outerItem = (SelectExpressionItem)outerSelectItem;
                final Expression outerExpression = outerItem.getExpression();
                if (!(outerExpression instanceof Column)) {
                    //we only support columns as outer expression
                    throw new UnsupportedOperationException();
                }
                final Column outerCol = (Column)outerExpression;
                final SelectExpressionItem innerItem = m_innerColMap.get(outerCol.getColumnName());
                if (innerItem == null) {
                    //no match found do not flatten
                    throw new UnsupportedOperationException();
                }
                final SelectExpressionItem resultItem;
                final Alias outerAlias = outerItem.getAlias();
                if (outerAlias != null) {
                    final SelectExpressionItem selectInnerItem = innerItem;
                    final SelectExpressionItem tempItem = new SelectExpressionItem(selectInnerItem.getExpression());
                    tempItem.setAlias(outerAlias);
                    resultItem = tempItem;
                } else {
                    resultItem = innerItem;
                }
                final Table table = outerCol.getTable();
                if (table != null) {
                    //restore the outer table name prefix for the replaced columns
                    final Expression resultExp = resultItem.getExpression();
                    if (resultExp instanceof Column) {
                        ((Column)resultExp).withTable(table);
                    }
                }
                final Alias alias = innerItem.getAlias();
                if (alias != null) {
                    //map the inner column alias to the outer result item for the where clause matching
                    m_innerToOuterMap.put(alias.getName(), resultItem);
                }
                result.add(resultItem);
            } else if (outerSelectItem instanceof AllColumns) {
                result.addAll(innerSelectItems);
            } else if (outerSelectItem instanceof AllTableColumns) {
                result.addAll(innerSelectItems);
            } else {
                throw new UnsupportedOperationException();
            }
        }

        return result;
    }

    private Expression handleWhere(final Alias outerFromAlias, final Expression innerWhere, final Expression outerWhere)
        throws UnsupportedOperationException {
        //we need to rewrite the outer where column names if they use an alias from the inner where statement
        //https://dba.stackexchange.com/questions/225874/using-column-alias-in-a-where-clause-doesnt-work
        if (outerWhere != null) {
            outerWhere.accept(new OuterWhereColumnRenameExpressionVisitor(outerFromAlias, m_innerColMap));
        }
        if (innerWhere == null) {
            return outerWhere;
        }
        //we might need to rewrite the column names from the inner where to the aliases of the outer columns
        innerWhere.accept(new InnerColumnTableReplaceVisitor(outerFromAlias));
        if (outerWhere == null) {
            return innerWhere;
        }
        //combine inner and adapted inner where and make sure the put the inner where into parenthesis
        final Expression rightWhere;
        if (multiExpression(innerWhere)) {
            //put multi expressions into parenthesis
            rightWhere = new Parenthesis(innerWhere);
        } else {
            rightWhere = innerWhere;
        }
        final Expression leftWhere;
        if (multiExpression(outerWhere)) {
            //put multi expressions into parenthesis
            leftWhere = new Parenthesis(outerWhere);
        } else {
            leftWhere = outerWhere;
        }
        return new AndExpression(leftWhere, rightWhere);
    }

    private static boolean multiExpression(final Expression exp) {
        return (exp instanceof MultipleExpression) || (exp instanceof AndExpression) || (exp instanceof OrExpression);
    }

    private List<OrderByElement> handleOrderBy(final Alias outerFromAlias, final List<OrderByElement> innerElements,
        final List<OrderByElement> outerElements) {
        if (outerElements != null && !outerElements.isEmpty()) {
            //the outer order by is always used since it overwrites any inner sorting
            return outerElements;
        }
        if (innerElements == null || innerElements.isEmpty()) {
            return innerElements;
        }
        //we might need to rewrite the column names from the inner where to the aliases of the outer columns
        final InnerWhereColumnRenameExpressionVisitor expressionVisitor =
            new InnerWhereColumnRenameExpressionVisitor(outerFromAlias, m_innerToOuterMap);
        for (OrderByElement e : innerElements) {
            final Expression expression = e.getExpression();
            if (expression != null) {
                expression.accept(expressionVisitor);
            }
        }
        return innerElements;
    }

    private static void flattenJoin(final PlainSelect plainSelect) throws UnsupportedOperationException {
        final List<Join> joins = plainSelect.getJoins();
        if (joins == null || joins.isEmpty()) {
            //nothing to do
            return;
        }
        if (joins.size() != 1) {
            //we only support single join queries
            throw new UnsupportedOperationException();
        }
        final Join join = joins.get(0);
        if (join.getJoinWindow() != null) {
            throw new UnsupportedOperationException();
        }
        if (join.getUsingColumns() != null && !join.getUsingColumns().isEmpty()) {
            throw new UnsupportedOperationException();
        }
        final FromItem rightItem = join.getRightItem();
        if (rightItem instanceof SubSelect) {
            final SubSelect rightSubSelect = (SubSelect)rightItem;
            final SelectBody rightSelectBody = rightSubSelect.getSelectBody();
            if (rightSelectBody instanceof PlainSelect) {
                final PlainSelect rightSelect = (PlainSelect)rightSelectBody;
                supported(rightSelect, true, true, true, true, true, true);
                final FromItem fromItem = rightSelect.getFromItem();
                if (fromItem instanceof Table) {
                    final Table rightTable = (Table)fromItem;
                    if (!isSelectAllColumn(rightSelect.getSelectItems())) {
                        throw new UnsupportedOperationException();
                    }
                    //set the table alias to the outer alias
                    rightTable.setAlias(rightItem.getAlias());
                    //replace SELECT * FROM TABLE with TABLE
                    join.setRightItem(rightTable);
                } else {
                    throw new UnsupportedOperationException();
                }
            } else {

                throw new UnsupportedOperationException();
            }
        } else if (rightItem instanceof Table) {
            //nothing to do
        } else {
            //no idea what to do with the other items
            throw new UnsupportedOperationException();
        }
        //We do not need to do anything with the expressions since the aliases of the subqueries will remain the same
        //final Collection<Expression> onExpressions = join.getOnExpressions();
        //["t1"."Universe_0_0" = "t2"."Universe_0_0" AND "t1"."myid" = "t2"."myid"]
    }

    @SuppressWarnings("deprecation")
    private static Limit handleLimit(final PlainSelect innerPlainSelect, final PlainSelect outerPlainSelect)
        throws UnsupportedOperationException {
        final Limit inner = innerPlainSelect.getLimit();
        final Limit outer = outerPlainSelect.getLimit();
        if (inner == null || inner.isLimitAll()) {
            return outer;
        }
        if (outer == null || outer.isLimitAll()) {
            return inner;
        }
        final long innerVal = checkAndGetLimitValue(inner);
        final long outerVal = checkAndGetLimitValue(outer);
        if (innerVal < outerVal) {
            return inner;
        }
        return outer;
    }

    private static long checkAndGetLimitValue(final Limit limit) throws UnsupportedOperationException {
        if (limit.getOffset() != null) {
            throw new UnsupportedOperationException();
        }
        final Expression rowCount = limit.getRowCount();
        if (rowCount instanceof LongValue) {
            return ((LongValue)rowCount).getValue();
        }
        throw new UnsupportedOperationException();
    }

    private static Top handleTop(final PlainSelect innerPlainSelect, final PlainSelect outerPlainSelect) {
        final Top inner = innerPlainSelect.getTop();
        final Top outer = outerPlainSelect.getTop();
        if (inner == null) {
            return outer;
        }
        if (outer == null) {
            return inner;
        }
        final Number innerVal = checkAndGetLongValue(inner);
        final Number outerVal = checkAndGetLongValue(outer);
        if (innerVal.doubleValue() < outerVal.doubleValue()) {
            return inner;
        }
        return outer;
    }

    private static Number checkAndGetLongValue(final Top top) throws UnsupportedOperationException {
        if (top.isWithTies()) {
            throw new UnsupportedOperationException();
        }
        final Expression rowCount = top.getExpression();
        if (rowCount instanceof LongValue) {
            return ((LongValue)rowCount).getValue();
        }
        if (rowCount instanceof DoubleValue) {
            return ((DoubleValue)rowCount).getValue();
        }
        throw new UnsupportedOperationException();
    }

    private static boolean isSelectAllColumn(final List<SelectItem> selectItems) {
        return selectItems.size() == 1
            && ((selectItems.get(0) instanceof AllColumns) || (selectItems.get(0) instanceof AllTableColumns));
    }

    private static void supported(final Table t) throws UnsupportedOperationException {
        final MySQLIndexHint indexHint = t.getIndexHint();
        if (indexHint != null) {
            throw new UnsupportedOperationException();
        }
        final Pivot pivot = t.getPivot();
        if (pivot != null) {
            throw new UnsupportedOperationException();
        }
        final SQLServerHints sqlServerHints = t.getSqlServerHints();
        if (sqlServerHints != null) {
            throw new UnsupportedOperationException();
        }
        final UnPivot unPivot = t.getUnPivot();
        if (unPivot != null) {
            throw new UnsupportedOperationException();
        }
    }

    private static void supported(final PlainSelect plainSelect, final boolean noLimit, final boolean noTop,
        final boolean noWhere, final boolean noJoin, final boolean noOrderBy, final boolean noGroupBy)
                throws UnsupportedOperationException {
        final Distinct distinct = plainSelect.getDistinct();
        if (distinct != null) {
            throw new UnsupportedOperationException();
        }
        final Fetch fetch = plainSelect.getFetch();
        if (fetch != null) {
            throw new UnsupportedOperationException();
        }
        final First first = plainSelect.getFirst();
        if (first != null) {
            throw new UnsupportedOperationException();
        }
        final GroupByElement groupBy = plainSelect.getGroupBy();
        if (noGroupBy && groupBy != null) {
            throw new UnsupportedOperationException();
        }
        final Expression having = plainSelect.getHaving();
        if (having != null) {
            throw new UnsupportedOperationException();
        }
        final List<Join> joins = plainSelect.getJoins();
        if (noJoin && joins != null) {
            throw new UnsupportedOperationException();
        }
        final KSQLWindow ksqlWindow = plainSelect.getKsqlWindow();
        if (ksqlWindow != null) {
            throw new UnsupportedOperationException();
        }
        final Limit limit = plainSelect.getLimit();
        if (noLimit && limit != null) {
            throw new UnsupportedOperationException();
        }
        final Offset offset = plainSelect.getOffset();
        if (offset != null) {
            throw new UnsupportedOperationException();
        }
        final List<OrderByElement> orderByElements = plainSelect.getOrderByElements();
        if (noOrderBy && (orderByElements != null && !orderByElements.isEmpty())) {
            throw new UnsupportedOperationException();
        }
        final Top top = plainSelect.getTop();
        if (noTop && top != null) {
            throw new UnsupportedOperationException();
        }
        final Expression where = plainSelect.getWhere();
        if (noWhere && where != null) {
            throw new UnsupportedOperationException();
        }
    }

}
