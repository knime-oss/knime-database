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
 *   Oct 17, 2017 (Tobias): created
 */
package org.knime.database.node.io.reader;

import static org.knime.database.node.util.PortSpecHelper.isClassNotEqual;

import java.sql.SQLType;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.core.node.streamable.BufferedDataTableRowOutput;
import org.knime.core.node.streamable.PartitionInfo;
import org.knime.core.node.streamable.PortInput;
import org.knime.core.node.streamable.PortObjectInput;
import org.knime.core.node.streamable.PortOutput;
import org.knime.core.node.streamable.RowOutput;
import org.knime.core.node.streamable.StreamableOperator;
import org.knime.database.DBDataObject;
import org.knime.database.agent.metadata.DBMetaDataHelper;
import org.knime.database.agent.reader.ReaderFunction;
import org.knime.database.datatype.converter.DB2KNIMETypeConverterFactory;
import org.knime.database.datatype.converter.registry.DBTypeConverterRegistry;
import org.knime.database.datatype.converter.registry.impl.DefaultDBTypeConverterRegistry;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.component.typeconverter.TypeConverterTableRow;
import org.knime.database.node.component.typeconverter.sqltype.SettingsModelSQLToDataTypeConverter;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.session.DBSession;

/**
 *
 * @author Tobias Koetter, KNIME
 */
public class DBReaderNodeModel extends DBNodeModel {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBReaderNodeModel.class);

    private final DBReaderConfig m_config = new DBReaderConfig();

    /**
     * Default Constructor.
     */
    protected DBReaderNodeModel() {
        super(new PortType[]{DBDataPortObject.TYPE}, new PortType[]{BufferedDataTable.TYPE});
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        if (isClassNotEqual(inSpecs[0], DBDataPortObjectSpec.class)) {
            throw new InvalidSettingsException("Wrong input parameter.");
        }

        final DBDataPortObjectSpec sessionSpec = (DBDataPortObjectSpec)inSpecs[0];

        DBDataObject dbDataObject = sessionSpec.getData();

        SettingsModelSQLToDataTypeConverter model = m_config.getTypeConverterModel();

        SettingsModelSQLToDataTypeConverter clonedModel = model.cloneObject();

        DBTypeConverterRegistry dbTypeConverterRegistry = DefaultDBTypeConverterRegistry.getInstance();
        Optional<String> warningMessage = clonedModel.validateLoadedData(dbDataObject, dbTypeConverterRegistry);

        if (warningMessage.isPresent()) {
            throw new InvalidSettingsException(warningMessage.get());
        }

        if (model.isEmpty()) {
            model.loadData(dbDataObject, dbTypeConverterRegistry);
        }

        DataTableSpec dataTableSpec = createDataTableSpecFromConfigRows(dbTypeConverterRegistry);

        return new PortObjectSpec[]{dataTableSpec};
    }

    private DataTableSpec createDataTableSpecFromConfigRows(final DBTypeConverterRegistry dbTypeConverterRegistry)
        throws InvalidSettingsException {
        List<TypeConverterTableRow<SQLType>> rows = m_config.getTypeConverterModel().getRows();

        DataTableSpec dataTableSpec = null;
        for (int i = 0; i < rows.size(); i++) {
            TypeConverterTableRow<SQLType> row = rows.get(i);
            String knimeTypeConverterId = row.getTypeConverterId();
            Optional<DB2KNIMETypeConverterFactory> db2KnimeConverter =
                dbTypeConverterRegistry.getDB2KNIMEConverter(knimeTypeConverterId);
            if (!db2KnimeConverter.isPresent()) {
                throw new InvalidSettingsException(
                    String.format("Converter [%s] doesn't exist.", knimeTypeConverterId));
            }
            final DataType type = db2KnimeConverter.get().getKNIMEType();
            dataTableSpec = DBMetaDataHelper.addNewColumnToTableSpec(dataTableSpec, row.getName(), type);

        }

        return dataTableSpec;
    }

    @Override
    public StreamableOperator createStreamableOperator(final PartitionInfo partitionInfo,
        final PortObjectSpec[] inSpecs) throws InvalidSettingsException {
        return createOperator();
    }

    private StreamableOperator createOperator() {
        return new StreamableOperator() {
            @Override
            public void runFinal(final PortInput[] inputPorts, final PortOutput[] outputPorts,
                final ExecutionContext exec) throws Exception {

                assert inputPorts.length == 1 : "An input port must be provided.";

                LOGGER.debug("Preparing to read from database");

                final List<String> knimeTypeConverterIds = m_config.getTypeConverterModel().getRows().stream()
                    .map(row -> row.getTypeConverterId()).collect(Collectors.toList());

                final int knimeTypeConverterIdsSize = knimeTypeConverterIds.size();
                final DB2KNIMETypeConverterFactory[] converters =
                    new DB2KNIMETypeConverterFactory[knimeTypeConverterIdsSize];
                final DBTypeConverterRegistry typeConverterRegistry = DefaultDBTypeConverterRegistry.getInstance();
                for (int i = 0; i < knimeTypeConverterIdsSize; i++) {
                    final Optional<DB2KNIMETypeConverterFactory> db2KnimeConverter =
                        typeConverterRegistry.getDB2KNIMEConverter(knimeTypeConverterIds.get(i));
                    if (db2KnimeConverter.isPresent()) {
                        converters[i] = db2KnimeConverter.get();
                    } else {
                        throw new IllegalStateException(
                            "Converter with id '" + knimeTypeConverterIds.get(i) + "' doesn't exist.");
                    }
                }

                final RowOutput rowOutput = (RowOutput)outputPorts[0]; // data output port
                exec.setMessage("Execute query...");
                final ReaderFunction<RowOutput> function = output -> {
                    exec.setMessage("Reading rows from database...");
                    try {
                        long counter = 0;
                        while (output.hasNext()) {
                            rowOutput.push(output.next());
                            exec.setMessage(++counter + " row(s) have been read from the database.");
                        }
                        return rowOutput;
                    } catch (InterruptedException e) {
                        throw new CanceledExecutionException();
                    }
                };

                final PortObjectInput dbDataPortInput = (PortObjectInput)inputPorts[0]; // session data input port

                final DBDataPortObject dbDataPortObject = (DBDataPortObject)dbDataPortInput.getPortObject();

                final DBSession session = dbDataPortObject.getDBSession();

                session.getAgent().getDBReader().readTable(function, exec, dbDataPortObject.getData().getQuery(),
                    new BinaryObjectCellFactory(exec), converters);

                rowOutput.close();
            }
        };
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        final DBDataPortObject dbObject = (DBDataPortObject)inObjects[0];
        final PortObjectInput dbPortObject = new PortObjectInput(dbObject);

        DataTableSpec spec = createDataTableSpecFromConfigRows(DefaultDBTypeConverterRegistry.getInstance());
        BufferedDataTableRowOutput output = new BufferedDataTableRowOutput(exec.createDataContainer(spec));
        createOperator().runFinal(new PortInput[]{dbPortObject}, new PortOutput[]{output}, exec);
        return new BufferedDataTable[]{output.getDataTable()};
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsToInternal(final NodeSettingsWO settings) {
        m_config.saveSettingsTo(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void validateSettingsInternal(final NodeSettingsRO settings) throws InvalidSettingsException {

    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadValidatedSettingsFromInternal(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_config.loadSettingsForModel(settings);
    }

}
