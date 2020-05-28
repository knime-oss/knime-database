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

package org.knime.database.datatype.mapping;

import static org.junit.Assert.assertEquals;
import static org.knime.database.testing.framework.DatabaseRegistry.getH2Builder;

import java.io.Writer;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.JDBCType;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLType;
import java.sql.Statement;
import java.util.Collection;
import java.util.List;

import org.junit.Ignore;
import org.junit.Test;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.RowKey;
import org.knime.core.data.container.DataContainer;
import org.knime.core.data.convert.datacell.JavaToDataCellConverterRegistry;
import org.knime.core.data.convert.java.DataCellToJavaConverterRegistry;
import org.knime.core.data.convert.map.CellValueConsumerFactory;
import org.knime.core.data.convert.map.CellValueProducerFactory;
import org.knime.core.data.convert.map.ConsumerRegistry;
import org.knime.core.data.convert.map.ConsumptionPath;
import org.knime.core.data.convert.map.MappingFramework;
import org.knime.core.data.convert.map.ProducerRegistry;
import org.knime.core.data.convert.map.ProductionPath;
import org.knime.core.data.convert.util.SerializeUtil;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.data.def.IntCell;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.config.Config;
import org.knime.database.session.DBSession;
import org.knime.database.testing.framework.AbstractDBTest;
import org.knime.database.testing.framework.util.DBTestHelper;
import org.mockito.Mock;

/**
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings({"javadoc", "deprecation"})
public class DBMappingTest extends AbstractDBTest {

    @Mock
    private DBSession m_session;

    @SuppressWarnings("unchecked")
    @Test
    @Ignore
    public void testConsumer() throws Exception {
        //create consumer

        final DBCellValueConsumerFactory<String, DBDestination, DBSource> stringConsumer =
            new DBCellValueConsumerFactory<>(String.class, JDBCType.VARCHAR, (ps, parameters, v) -> {
                ps.setString(parameters.getColumnIndex(), v);
            });

        final DBCellValueConsumerFactory<Object, DBDestination, DBSource> fallbackConsumer =
            new DBCellValueConsumerFactory<>(Object.class, JDBCType.VARCHAR, (ps, parameters, v) -> {
                ps.setString(parameters.getColumnIndex(), v.toString());
            });

        final DBCellValueConsumerFactory<String, DBDestination, DBSource> clobConsumer =
            new DBCellValueConsumerFactory<>(String.class, JDBCType.CLOB, (ps, parameters, v) -> {
                final Clob clob = ps.getConnection().createClob();
                try (Writer clobWriter = clob.setCharacterStream(1)) {
                    clobWriter.write(v);
                    ps.setClob(parameters.getColumnIndex(), clob);
                }
            });
        final DBCellValueConsumerFactory<Integer, DBDestination, DBSource> intConsumer =
            new DBCellValueConsumerFactory<>(Integer.class, JDBCType.INTEGER, (ps, parameters, v) -> {
                ps.setInt(parameters.getColumnIndex(), v);
            });

        //register consumer
        final ConsumerRegistry<SQLType, DBDestination> mf = MappingFramework.forDestinationType(DBDestination.class);
        mf //
            .unregisterAllConsumers() //
            .register(stringConsumer) //
            .register(fallbackConsumer) //
            .register(clobConsumer) //
            .register(intConsumer);

        //get consumer
        Collection<CellValueConsumerFactory<DBDestination, ?, SQLType, ?>> consumer =
            mf.getFactoriesForSourceType(String.class);
        assertEquals(consumer.size(), 2);
        consumer = mf.getFactoriesForSourceType(Integer.class);
        assertEquals(consumer.size(), 1);
        consumer = mf.getFactoriesForSourceType(Double.class);
        assertEquals(consumer.size(), 0);

        //test writing;
        final DataContainer container = new DataContainer(
            new DataTableSpec(new String[]{"String", "Int"}, new DataType[]{StringCell.TYPE, IntCell.TYPE}));
        container.addRowToTable(new DefaultRow(RowKey.createRowKey(0L), new StringCell("KNIME"), new IntCell(42)));
        container.addRowToTable(
            new DefaultRow(RowKey.createRowKey(0L), DataType.getMissingCell(), DataType.getMissingCell()));
        container.close();

        //prepare the table to write to
        final String initScript = "CREATE TABLE MYUSER(username VARCHAR (256), userid INTEGER);";
        setDatabase(getH2Builder().withInitialScript(initScript).build());

        try (Connection con = getDatabase().connect();
                PreparedStatement ps = con.prepareStatement("INSERT INTO MYUSER (username, userid) values (?,?)");) {

            final List<ConsumptionPath> availableConsumptionPaths = mf.getAvailableConsumptionPaths(StringCell.TYPE);

            //show user and let him select the one
            final ConsumptionPath myPath = availableConsumptionPaths.get(0);

            //use this to save the path in the node dialog
            final Config config = new NodeSettings("Test");
            SerializeUtil.storeConsumptionPath(myPath, config, "myPathId");

            //here we should use the thisIsThePathToUse
            final ConsumptionPath[] mapping =
                new ConsumptionPath[]{
                    new ConsumptionPath(
                        DataCellToJavaConverterRegistry.getInstance()
                            .getConverterFactories(StringCell.TYPE, String.class).stream().findFirst().get(),
                        mf.getFactory("java.lang.String->VARACHAR").get()),
                    new ConsumptionPath(DataCellToJavaConverterRegistry.getInstance()
                        .getConverterFactories(IntCell.TYPE, Integer.class).stream().findFirst().get(),
                        mf.getFactory("java.lang.Integer->INTEGER").get())};

            @SuppressWarnings("rawtypes")
            final DBParameters[] parameters = new DBParameters[2];
            for (int i = 0; i < parameters.length; ++i) {
                parameters[i] = new DBParameters<>(i + 1, m_session);
            }
            try (DBDestination testSink = new DBDestination(ps)) {
                for (final DataRow row : container.getTable()) {
                    MappingFramework.map(row, testSink, mapping, parameters);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Test
    @Ignore
    public void testProducer() throws Exception {
        //create producer
        final DBCellValueProducerFactory<String, DBDestination, DBSource> stringProducer =
            new DBCellValueProducerFactory<>(JDBCType.VARCHAR, String.class, (rs, parameters) -> {
                return rs.getString(parameters.getColumnIndex());
            });
        //        To use this we would need to overwrite the getIdentifier() otherwise the two would be the same
        //        final DBCellValueProducerFactory<String> fallbackProducer =
        //                new DBCellValueProducerFactory<>("VARCHAR", String.class,
        //                        (rs, parameters) -> {
        //                            return rs.getObject(parameters.getColumnIndex()).toString();
        //                        });

        final DBCellValueProducerFactory<Object, DBDestination, DBSource> fallbackProducer =
            new DBCellValueProducerFactory<>(JDBCType.VARCHAR, Object.class, (rs, parameters) -> {
                return rs.getObject(parameters.getColumnIndex());
            });
        final DBCellValueProducerFactory<String, DBDestination, DBSource> clobProducer =
            new DBCellValueProducerFactory<>(JDBCType.CLOB, String.class, (rs, parameters) -> {
                final Clob clob = rs.getClob(parameters.getColumnIndex());
                return clob.getSubString(1, (int)clob.length());
            });
        final DBCellValueProducerFactory<Integer, DBDestination, DBSource> intProducer =
            new DBCellValueProducerFactory<>(JDBCType.INTEGER, Integer.class, (rs, parameters) -> {
                return rs.getInt(parameters.getColumnIndex());
            });

        //register producer
        final ProducerRegistry<SQLType, DBSource> mf = MappingFramework.forSourceType(DBSource.class);
        mf.unregisterAllProducers().register(stringProducer) //
            .register(fallbackProducer).register(clobProducer) //
            .register(intProducer);

        //get producer
        Collection<CellValueProducerFactory<DBSource, SQLType, ?, ?>> producer =
            mf.getFactoriesForDestinationType(String.class);
        assertEquals(producer.size(), 2);
        producer = mf.getFactoriesForDestinationType(Integer.class);
        assertEquals(producer.size(), 1);
        producer = mf.getFactoriesForDestinationType(Double.class);
        assertEquals(producer.size(), 0);

        //test reading

        /* Some example input */
        //prepare the table to read from
        final String initScript = "CREATE TABLE MYUSER(username VARCHAR (256), userid INTEGER); "
            + "INSERT INTO MYUSER (username, userid) VALUES ('John', 1); "
            + "INSERT INTO MYUSER (username, userid) VALUES ('Sarah', 2);"
            + "INSERT INTO MYUSER (username, userid) VALUES (NULL, NULL)";
        setDatabase(getH2Builder().withInitialScript(initScript).build());

        //Show user all available paths
        final List<ProductionPath> availableProductionPaths = mf.getAvailableProductionPaths(JDBCType.VARCHAR);
        //User selects the one
        final ProductionPath myPath = availableProductionPaths.get(0);

        final Config config = new NodeSettings("Test");
        SerializeUtil.storeProductionPath(myPath, config, "myId");

        final ProductionPath[] mapping = new ProductionPath[]{
            new ProductionPath(mf.getFactory("VARCHAR->java.lang.String").get(),
                JavaToDataCellConverterRegistry.getInstance().getConverterFactories(String.class, StringCell.TYPE)
                    .stream().findFirst().get()),
            new ProductionPath(mf.getFactory("INTEGER->java.lang.Integer").get(), JavaToDataCellConverterRegistry
                .getInstance().getConverterFactories(Integer.class, IntCell.TYPE).stream().findFirst().get())};

        final DBParameters[] parameters = new DBParameters[2];
        for (int i = 0; i < parameters.length; ++i) {
            parameters[i] = new DBParameters<>(i + 1, m_session);
        }

        final DataContainer container = new DataContainer(new DataTableSpec(new String[]{"String", "Integer"},
            new DataType[]{mapping[0].m_converterFactory.getDestinationType(),
                mapping[1].m_converterFactory.getDestinationType()}));

        try (Connection con = getDatabase().connect();
                Statement stmt = con.createStatement();
                ResultSet rs = stmt.executeQuery("SELECT * FROM MYUSER");
                DBSource testSource = new DBSource(rs)) {
            long rowKey = 0;
            while (testSource.next()) {
                final DataRow row = MappingFramework.map(RowKey.createRowKey(rowKey++), DBTestHelper.FILE_STORE_FACTORY,
                    testSource, mapping, parameters);
                container.addRowToTable(row);
            }
        }
    }
}
