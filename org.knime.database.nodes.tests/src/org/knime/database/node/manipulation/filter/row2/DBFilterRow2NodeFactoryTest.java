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
 *   5 Mar 2026 (Manuel Hotz, KNIME GmbH, Konstanz, Germany): created
 */
package org.knime.database.node.manipulation.filter.row2;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.equalTo;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.knime.base.data.filter.row.dialog.component.DefaultGroupTypes;
import org.knime.base.data.filter.row.dialog.model.ColumnSpec;
import org.knime.base.data.filter.row.dialog.model.Condition;
import org.knime.base.data.filter.row.dialog.model.Group;
import org.knime.base.data.filter.row.dialog.model.Node;
import org.knime.base.data.filter.row.dialog.model.Operation;
import org.knime.base.data.filter.row.dialog.model.Operator;
import org.knime.core.data.DataType;
import org.knime.core.data.DataValue;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.LongCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.InvalidSettingsException;
import org.knime.node.parameters.experimental.dynamic.extensions.filtervalue.builtin.EqualsOperator;
import org.knime.node.parameters.experimental.dynamic.extensions.filtervalue.builtin.GreaterThanOperator;
import org.knime.database.agent.rowfilter.DBOperators;
import org.knime.database.agent.rowfilter.DBRowFilterHelper;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.node.manipulation.filter.DBFilterOperatorRegistry;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.dialect.DBSQLDialectFactoryParameters;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.node.manipulation.filter.row2.DBFilterRow2NodeParameters.Criteria;
import org.knime.database.node.manipulation.filter.row2.DBFilterRow2NodeParameters.FilterCriterion;
import org.knime.database.node.manipulation.filter.parameters.BetweenParameters;
import org.knime.database.node.manipulation.filter.parameters.DBFilterValueParameters;
import org.knime.database.node.manipulation.filter.parameters.LikeParameters;
import org.knime.database.node.manipulation.filter.parameters.LongValueParameters;
import org.knime.database.node.manipulation.filter.parameters.StringValueParameters;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionReference;

/**
 * Tests that {@link DBFilterRow2NodeFactory#convertToLegacyNode} produces the same SQL WHERE clause as a manually
 * constructed legacy {@link Node} tree would.
 *
 * @author Manuel Hotz, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("restriction") // webui
class DBFilterRow2NodeFactoryTest {

    /** SQL92 dialect backed by a minimal attribute repository (no quoting). */
    private static final DBSQLDialect DIALECT = createDialect();

    /** Default operator registry (populated by DatabasePlugin on start, or usable standalone after registration). */
    private static final DBOperatorRegistry OPERATOR_REGISTRY = DBOperatorRegistry.getDefaultInstance();

    private static DBSQLDialect createDialect() {
        final var attrs =
            AttributeValueRepository.builder().withAttributeCollection(SQL92DBSQLDialect.ATTRIBUTES).build();
        final var session = mock(DBSession.class);
        when(session.getAttributeValues()).thenReturn(attrs);
        final var sessionRef = mock(DBSessionReference.class);
        when(sessionRef.get()).thenReturn(session);
        return new SQL92DBSQLDialect.Factory().createDialect(new DBSQLDialectFactoryParameters(sessionRef));
    }

    // -- helpers --

    private static <T extends DBFilterValueParameters> T withValues(final T params, final DataValue... values) {
        params.applyStash(values);
        return params;
    }

    private static FilterCriterion criterion(final String column, final DataType type, final String uiOperatorId,
        final DBFilterValueParameters params) {
        final var c = new FilterCriterion();
        c.m_column = column;
        c.m_columnType = type;
        c.m_operator = uiOperatorId;
        c.m_parameters = params;
        return c;
    }

    private static DBFilterRow2NodeParameters single(final FilterCriterion c) {
        final var p = new DBFilterRow2NodeParameters();
        p.m_predicates = new FilterCriterion[]{c};
        return p;
    }

    private static DBFilterRow2NodeParameters multi(final Criteria match, final FilterCriterion... criteria) {
        final var p = new DBFilterRow2NodeParameters();
        p.m_matchCriteria = match;
        p.m_predicates = criteria;
        return p;
    }

    private static Node legacySingle(final String col, final DataType type, final Operator dbOp,
        final String... values) {
        final var cond = new Condition(1);
        cond.setColumnSpec(new ColumnSpec(col, type));
        cond.setOperation(new Operation(dbOp, values));
        return new Node(cond);
    }

    private static Node legacyCondNode(final int id, final String col, final DataType type, final Operator dbOp,
        final String... values) {
        final var cond = new Condition(id);
        cond.setColumnSpec(new ColumnSpec(col, type));
        cond.setOperation(new Operation(dbOp, values));
        return new Node(cond);
    }

    private static Node legacyGroup(final boolean isAnd, final Node... children) {
        final var group = new Group(0);
        group.setType(isAnd ? DefaultGroupTypes.AND : DefaultGroupTypes.OR);
        final var groupNode = new Node(group);
        for (final var child : children) {
            groupNode.addChild(child);
        }
        return groupNode;
    }

    private static String whereClause(final Node node) throws InvalidSettingsException {
        return DBRowFilterHelper.createWhereClause(node, OPERATOR_REGISTRY, DIALECT);
    }

    @Test
    void testNullNodeProducesEmptyString() throws InvalidSettingsException {
        assertThat(whereClause(null), emptyString());
    }

    @Test
    void testSingleStringEquals() throws InvalidSettingsException {
        final var params = withValues(new StringValueParameters(), new StringCell("hello"));
        final var newNode = DBFilterRow2NodeFactory
            .convertToLegacyNode(single(criterion("name", StringCell.TYPE, EqualsOperator.ID, params)));
        final var legacyNode = legacySingle("name", StringCell.TYPE, DBOperators.EQUAL, "hello");

        assertThat(whereClause(newNode), equalTo(whereClause(legacyNode)));
    }

    @Test
    void testSingleLongGreaterThan() throws InvalidSettingsException {
        final var params = withValues(new LongValueParameters(), new StringCell("42"));
        final var newNode = DBFilterRow2NodeFactory
            .convertToLegacyNode(single(criterion("age", LongCell.TYPE, GreaterThanOperator.ID, params)));
        final var legacyNode = legacySingle("age", LongCell.TYPE, DBOperators.GREATER, "42");

        assertThat(whereClause(newNode), equalTo(whereClause(legacyNode)));
    }

    @Test
    void testSingleIsNull() throws InvalidSettingsException {
        final var newNode = DBFilterRow2NodeFactory.convertToLegacyNode(single(criterion("col", StringCell.TYPE,
            DBFilterOperatorRegistry.toParamId(DBOperators.IS_NULL).orElseThrow(), null)));
        final var legacyNode = legacySingle("col", StringCell.TYPE, DBOperators.IS_NULL);

        assertThat(whereClause(newNode), equalTo(whereClause(legacyNode)));
    }

    @Test
    void testSingleIsNotNull() throws InvalidSettingsException {
        final var newNode = DBFilterRow2NodeFactory.convertToLegacyNode(single(criterion("col", StringCell.TYPE,
            DBFilterOperatorRegistry.toParamId(DBOperators.IS_NOT_NULL).orElseThrow(), null)));
        final var legacyNode = legacySingle("col", StringCell.TYPE, DBOperators.IS_NOT_NULL);

        assertThat(whereClause(newNode), equalTo(whereClause(legacyNode)));
    }

    @Test
    void testSingleLike() throws InvalidSettingsException {
        final var params = withValues(new LikeParameters(), new StringCell("foo%"));
        final var newNode = DBFilterRow2NodeFactory.convertToLegacyNode(single(criterion("label", StringCell.TYPE,
            DBFilterOperatorRegistry.toParamId(DBOperators.LIKE).orElseThrow(), params)));
        final var legacyNode = legacySingle("label", StringCell.TYPE, DBOperators.LIKE, "foo%");

        assertThat(whereClause(newNode), equalTo(whereClause(legacyNode)));
    }

    @Test
    void testSingleIntBetween() throws InvalidSettingsException {
        final var params =
            withValues(new BetweenParameters.IntParameters(), new StringCell("10"), new StringCell("20"));
        final var newNode = DBFilterRow2NodeFactory.convertToLegacyNode(single(criterion("score", IntCell.TYPE,
            DBFilterOperatorRegistry.toParamId(DBOperators.BETWEEN).orElseThrow(), params)));
        final var legacyNode = legacySingle("score", IntCell.TYPE, DBOperators.BETWEEN, "10", "20");

        assertThat(whereClause(newNode), equalTo(whereClause(legacyNode)));
    }

    @Test
    void testMultipleConditionsAnd() throws InvalidSettingsException {
        final var p1 = withValues(new StringValueParameters(), new StringCell("Alice"));
        final var p2 = withValues(new LongValueParameters(), new StringCell("30"));
        final var newNode = DBFilterRow2NodeFactory
            .convertToLegacyNode(multi(Criteria.AND, criterion("name", StringCell.TYPE, EqualsOperator.ID, p1),
                criterion("age", LongCell.TYPE, EqualsOperator.ID, p2)));
        final var legacyNode = legacyGroup(true, legacyCondNode(1, "name", StringCell.TYPE, DBOperators.EQUAL, "Alice"),
            legacyCondNode(2, "age", LongCell.TYPE, DBOperators.EQUAL, "30"));

        assertThat(whereClause(newNode), equalTo(whereClause(legacyNode)));
    }

    @Test
    void testMultipleConditionsOr() throws InvalidSettingsException {
        final var p1 = withValues(new StringValueParameters(), new StringCell("foo"));
        final var p2 = withValues(new StringValueParameters(), new StringCell("bar"));
        final var newNode = DBFilterRow2NodeFactory
            .convertToLegacyNode(multi(Criteria.OR, criterion("col", StringCell.TYPE, EqualsOperator.ID, p1),
                criterion("col", StringCell.TYPE, EqualsOperator.ID, p2)));
        final var legacyNode = legacyGroup(false, legacyCondNode(1, "col", StringCell.TYPE, DBOperators.EQUAL, "foo"),
            legacyCondNode(2, "col", StringCell.TYPE, DBOperators.EQUAL, "bar"));

        assertThat(whereClause(newNode), equalTo(whereClause(legacyNode)));
    }
}
