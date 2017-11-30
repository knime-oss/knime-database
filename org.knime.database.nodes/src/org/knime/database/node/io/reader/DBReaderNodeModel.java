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

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.blob.BinaryObjectCellFactory;
import org.knime.core.node.BufferedDataContainer;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.port.PortObject;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortType;
import org.knime.database.api.DBDataObject;
import org.knime.database.api.DBRowOutput;
import org.knime.database.api.DBSession;
import org.knime.database.node.DBNodeModel;
import org.knime.database.node.io.reader.util.DBReaderConfig;
import org.knime.database.node.io.reader.util.DBReaderTableRow;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.types.DB2KNIMETypeConverterFactory;
import org.knime.database.types.registry.DBTypeConverterRegistry;

/**
 *
 * @author Tobias Koetter, KNIME
 */
public class DBReaderNodeModel extends DBNodeModel {

    private final DBReaderConfig m_config = new DBReaderConfig();

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DBReaderNodeModel.class);

    /**
     * Constructor.
     */
    protected DBReaderNodeModel() {
        super(new PortType[]{DBDataPortObject.TYPE}, new PortType[]{BufferedDataTable.TYPE});
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected PortObjectSpec[] configure(final PortObjectSpec[] inSpecs) throws InvalidSettingsException {

        if (!(inSpecs[0] instanceof DBDataPortObjectSpec)) {
            throw new InvalidSettingsException("Wrong input parameter.");
        }

        final DBDataPortObjectSpec sessionSpec = (DBDataPortObjectSpec)inSpecs[0];

        DBDataObject dbDataObject = sessionSpec.getData();
        DBTypeConverterRegistry dbTypeConverterRegistry = sessionSpec.getDBSession().getTypeConverterRegistry();

        DBReaderConfig configClone = null;
        try {
            configClone = m_config.cloneObject();
        } catch (CloneNotSupportedException e) {
            LOGGER.debug(e.getMessage());
            throw new InvalidSettingsException("Something went wrong. Please check the logs.");
        }
        Optional<String> warningMessage = configClone.validateLoadedData(dbDataObject, dbTypeConverterRegistry);

        if (warningMessage.isPresent()) {
            throw new InvalidSettingsException(warningMessage.get());
        }

        if (m_config.isEmpty()) {
            m_config.loadData(dbDataObject, dbTypeConverterRegistry);
        }

        DataTableSpec dataTableSpec = createDataTableSpecFromConfigRows(dbTypeConverterRegistry);

        return new PortObjectSpec[]{dataTableSpec};
    }

    private DataTableSpec createDataTableSpecFromConfigRows(final DBTypeConverterRegistry dbTypeConverterRegistry)
        throws InvalidSettingsException {
        List<DBReaderTableRow> rows = m_config.getRows();
        String[] names = new String[rows.size()];
        DataType[] types = new DataType[rows.size()];

        for (int i = 0; i < rows.size(); i++) {
            DBReaderTableRow row = rows.get(i);
            names[i] = row.getName();
            String knimeTypeConverterId = row.getKnimeTypeConverterId();
            Optional<DB2KNIMETypeConverterFactory> db2KnimeConverter =
                dbTypeConverterRegistry.getDB2KNIMEConverter(knimeTypeConverterId);

            if (!db2KnimeConverter.isPresent()) {
                throw new InvalidSettingsException("Converter doesn't exists here.");
            }
            types[i] = db2KnimeConverter.get().getKNIMEType();
        }

        DataTableSpec dataTableSpec = new DataTableSpec(null, names, types);
        return dataTableSpec;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected PortObject[] execute(final PortObject[] inObjects, final ExecutionContext exec) throws Exception {
        final DBDataPortObject sessionSpec = (DBDataPortObject)inObjects[0];
        final DBSession dbSession = sessionSpec.getDBSession();
        final DBDataObject data = sessionSpec.getData();

        DBTypeConverterRegistry typeConverterRegistry = dbSession.getTypeConverterRegistry();

        final List<String> knimeTypeConverterIds =
            m_config.getRows().stream().map(row -> row.getKnimeTypeConverterId()).collect(Collectors.toList());
        int knimeTypeConverterIdsSize = knimeTypeConverterIds.size();
        DB2KNIMETypeConverterFactory[] converters = new DB2KNIMETypeConverterFactory[knimeTypeConverterIdsSize];

        for (int i = 0; i < knimeTypeConverterIdsSize; i++) {

            Optional<DB2KNIMETypeConverterFactory> db2KnimeConverter =
                typeConverterRegistry.getDB2KNIMEConverter(knimeTypeConverterIds.get(i));

            if (db2KnimeConverter.isPresent()) {
                converters[i] = db2KnimeConverter.get();
            } else {
                throw new Exception("Converter doesn't exists here.");
            }
        }

        exec.setMessage("Execute query...");
        try (final DBRowOutput rowOutput =
            dbSession.getDBReader().readTable(exec, data.getQuery(), new BinaryObjectCellFactory(exec), converters);) {
            exec.setMessage("Reading rows from db...");
            final BufferedDataContainer container = exec.createDataContainer(rowOutput.getKNIMETableSpec());
            long counter = 0;
            while (rowOutput.hasNext()) {
                container.addRowToTable(rowOutput.next());
                exec.setMessage(++counter + " rows read from db");
            }
            container.close();
            return new PortObject[]{container.getTable()};
        }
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
        m_config.loadValidatedSettings(settings);
    }

}
