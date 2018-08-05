package org.knime.database.node.utility.injector;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Field;

import org.hamcrest.Matchers;
import org.junit.Test;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.flowvariable.FlowVariablePortObject;
import org.knime.core.node.port.flowvariable.FlowVariablePortObjectSpec;
import org.knime.core.node.workflow.FlowObjectStack;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.node.testing.framework.DBNodeModelTest;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSession;

@SuppressWarnings("javadoc")
public class DBQueryInjectorNodeModelTest extends DBNodeModelTest<DBQueryInjectorNodeModel> {

    private static final String SELECT_FROM_TESTTABLE = "SELECT * FROM ";

    @Override
    protected NodeFactory<DBQueryInjectorNodeModel> createNodeFactory() {
        return new DBQueryInjectorNodeFactory();
    }

    @Test
    public void canConnectToInPort() throws Throwable {
        // given
        registerDBSession();
        createNodeWithInputPorts();

        // when
        final PortObjectSpec[] portObjectSpec =
            connectToInPorts(new PortObjectSpec[]{getSessionPortObjectSpec(), FlowVariablePortObjectSpec.INSTANCE});

        // then
        assertThat(portObjectSpec, Matchers.arrayWithSize(1));
        assertThat(portObjectSpec[0], nullValue());
    }
    
    @Test
    public void canConfigureNode() throws Throwable {
        // given
        canConnectToInPort();
        final DBSessionPortObjectSpec sessionPortObjectSpec = getSessionPortObjectSpec();
        final NodeSettings settings = new NodeSettings("node_settings");
        addFlowVariable(sessionPortObjectSpec.getDBSession().getDialect());
        openConfigureDialog(settings);

        // when
        updateDialogSettings(settings);
        final PortObjectSpec[] portObjectSpec =
                closeConfiureDialog(settings, new PortObjectSpec[]{sessionPortObjectSpec, FlowVariablePortObjectSpec.INSTANCE});
        
        // then
        assertThat(portObjectSpec, Matchers.arrayWithSize(1));
        assertThat(portObjectSpec[0], nullValue());
    }
    
    @Test
    public void canExecuteNode() throws Throwable {
        // given
        canConfigureNode();
        final DBSessionPortObject sessionPortObject = getSessionPortObject();
        final DBSession session = sessionPortObject.getDBSession();
        
        DBHelper.execute(String.format("CREATE TABLE %s (userid INTEGER, username varchar(20))", 
            session.getDialect().createFullName("", "user_table")));
        assertTrue(DBHelper.hasDbTable("user_table"));
        
        // when
        final PortObject[] portObjects =
            executeNode(new PortObject[]{sessionPortObject, FlowVariablePortObject.INSTANCE});
        
        // then
        assertThat(portObjects, Matchers.arrayWithSize(1));
        assertThat(portObjects[0],  Matchers.instanceOf(DBDataPortObject.class));
        
        DBDataPortObject dbPortObject = (DBDataPortObject)portObjects[0];
        assertThat(dbPortObject.getData().getQuery().getQuery(), is(createQuery(session.getDialect())));
        
    }

    private void updateDialogSettings(final NodeSettings settings) {
        settings.addString(DBQueryInjectorNodeModel.CFG_FLOW_VAR, "sql");
    }

    private DBSessionPortObjectSpec getSessionPortObjectSpec() {
        return new DBSessionPortObjectSpec(getSessionID());
    }
    
    private DBSessionPortObject getSessionPortObject() {
        return new DBSessionPortObject(getSessionID());
    }
    
    private void addFlowVariable(final DBSQLDialect dialect) throws Exception {
        NodeModel nm = getNodeModel();
        try { 
            Field flowObjectField = NodeModel.class.getDeclaredField("m_flowObjectStack");
            flowObjectField.setAccessible(true);
            FlowObjectStack stack = (FlowObjectStack)flowObjectField.get(nm);
            stack.push(new FlowVariable("sql", createQuery(dialect)));
        } catch (NoSuchFieldException | SecurityException e) {
            throw new Exception("Unable to add flow variable", e);
        } 
    }
    
    private static String createQuery(final DBSQLDialect dialect) {
        return SELECT_FROM_TESTTABLE + dialect.createFullName("", "user_table");
    }
}
