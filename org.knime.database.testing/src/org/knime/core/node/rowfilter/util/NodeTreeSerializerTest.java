package org.knime.core.node.rowfilter.util;

import java.io.IOException;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.rowfilter.model.ColumnSpec;
import org.knime.core.node.rowfilter.model.Condition;
import org.knime.core.node.rowfilter.model.Group;
import org.knime.core.node.rowfilter.model.GroupType;
import org.knime.core.node.rowfilter.model.Node;
import org.knime.core.node.rowfilter.model.Operation;
import org.knime.core.node.rowfilter.model.Operator;

@SuppressWarnings("javadoc")
public class NodeTreeSerializerTest {

    private NodeSettings m_config;

    @Before
    public void setUp() throws IOException {
        m_config = new NodeSettings("row_filter");
    }

    @Test
    public void canSaveAndLoadOneCondition() throws Exception {
        // given
        final Condition condition = new Condition(1);
        final ColumnSpec columnSpec = new ColumnSpec("column_1", IntCell.TYPE);
        condition.setColumnSpec(columnSpec);
        final Operator operator = new Operator("equal", " = ");
        final String[] values = new String[]{"100"};
        final Operation operation = new Operation(operator, values);

        condition.setOperation(operation);

        final Node root = new Node(condition);

        // when
        NodeTreeSerializer.saveNodeToConfig(m_config, root);

        final Node actualNode = NodeTreeSerializer.loadNodeFromConfig(m_config);

        // then
        Assert.assertNotNull(actualNode);

        final Condition actualCondition = (Condition)actualNode.getElement();
        final ColumnSpec actualColumnSpec = actualCondition.getColumnSpec();
        final Operation actualOperation = actualCondition.getOperation();
        final Operator actualOperator = actualOperation.getOperator();
        final String[] actualValues = actualOperation.getValues();

        Assert.assertThat(actualValues, Matchers.equalTo(values));
        Assert.assertThat(actualOperator, Matchers.equalTo(operator));
        Assert.assertThat(operation, Matchers.equalTo(actualOperation));
        Assert.assertThat(columnSpec, Matchers.equalTo(actualColumnSpec));
        Assert.assertThat(actualCondition, Matchers.equalTo(condition));
        Assert.assertThat(actualNode, Matchers.equalTo(root));
    }

    @Test
    public void canSaveAndLoadOneGroup() throws Exception {
        // given

        final Group group = new Group(1);
        group.setType(new GroupType("or", "OR"));

        // Condition 1
        final Condition condition1 = new Condition(1);
        final ColumnSpec columnSpec1 = new ColumnSpec("column_name", StringCell.TYPE);
        condition1.setColumnSpec(columnSpec1);
        final Operator operator1 = new Operator("equal", " = ");
        final Operation operation1 = new Operation(operator1, new String[]{"John"});
        condition1.setOperation(operation1);

        // Condition 2
        final Condition condition2 = new Condition(2);
        final ColumnSpec columnSpec2 = new ColumnSpec("column_age", IntCell.TYPE);
        condition2.setColumnSpec(columnSpec2);
        final Operator operator2 = new Operator("between", "BETWEEN");
        final Operation operation2 = new Operation(operator2, new String[]{"50", "150"});
        condition2.setOperation(operation2);

        final Node root = new Node(group);
        final Node conditionNode1 = new Node(condition1);
        root.addChild(conditionNode1);
        final Node conditionNode2 = new Node(condition2);
        root.addChild(conditionNode2);

        // when
        NodeTreeSerializer.saveNodeToConfig(m_config, root);

        final Node actualNode = NodeTreeSerializer.loadNodeFromConfig(m_config);

        // then
        Assert.assertNotNull(root);

        final Group actualGroup = (Group)actualNode.getElement();
        final Condition actualCondition1 = (Condition)actualNode.getChildren().get(0).getElement();
        final Condition actualCondition2 = (Condition)actualNode.getChildren().get(1).getElement();

        Assert.assertThat(actualCondition1, Matchers.equalTo(condition1));
        Assert.assertThat(actualCondition2, Matchers.equalTo(condition2));
        Assert.assertThat(actualGroup, Matchers.equalTo(group));
        Assert.assertThat(actualNode, Matchers.equalTo(root));
    }

}
