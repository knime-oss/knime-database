package org.knime.mongodb.read;

import java.io.File;
import java.io.IOException;

import org.jongo.Find;
import org.jongo.Jongo;
import org.jongo.MongoCollection;
import org.jongo.MongoCursor;
import org.jongo.RawResultHandler;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.DataType;
import org.knime.core.data.RowKey;
import org.knime.core.data.container.DataContainer;
import org.knime.core.data.def.DefaultRow;
import org.knime.core.data.json.JSONCell;
import org.knime.core.data.json.JSONCellFactory;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;

import com.mongodb.DB;
import com.mongodb.DBObject;
import com.mongodb.MongoClient;

/**
 * NodeModel for the MongoDB Reader node.
 *
 *
 * @author Alexander Fillbrunn
 */
public class MongoDBReaderNodeModel extends NodeModel {

    private MongoDBReaderSettings m_settings = new MongoDBReaderSettings();

    /**
     * Constructor for the node model.
     */
    protected MongoDBReaderNodeModel() {
        super(0, 1);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected BufferedDataTable[] execute(final BufferedDataTable[] inData,
            final ExecutionContext exec) throws Exception {

        MongoClient client = m_settings.getClient();
        BufferedDataTable result;
        try {
            DB mongoDB = client.getDB(m_settings.getDb().getStringValue());

            // Jongo handles the query notation as used in the mongodb shell
            Jongo jongo = new Jongo(mongoDB);
            MongoCollection collection = jongo.getCollection(m_settings.getCollection().getStringValue());

            // Build the query part by part
            Find find = collection.find(m_settings.getQuery().getStringValue());
            if (m_settings.getProjection().getStringValue().length() > 0) {
                find = find.projection(m_settings.getProjection().getStringValue());
            }
            if (m_settings.getSorting().getStringValue().length() > 0) {
                find = find.sort(m_settings.getSorting().getStringValue());
            }
            if (m_settings.getLimit().getIntValue() > -1) {
                find.limit(m_settings.getLimit().getIntValue());
            }
            find.skip(m_settings.getSkip().getIntValue());

            DataContainer dc = exec.createDataContainer(createResultSpec());
            // Map to DBObject, which can easily be converted to JSON
            try (@SuppressWarnings({"unchecked", "rawtypes"})
            MongoCursor<DBObject> docs = find.map(new RawResultHandler())) {
                int counter = 0;
                for (DBObject dbo : docs) {
                    dc.addRowToTable(new DefaultRow(new RowKey("Row" + counter++),
                        JSONCellFactory.create(dbo.toString(), false)));
                }
                dc.close();
            }
            result = (BufferedDataTable)dc.getTable();
        } finally {
            client.close();
        }
        return new BufferedDataTable[]{result};
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void reset() {
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected DataTableSpec[] configure(final DataTableSpec[] inSpecs)
            throws InvalidSettingsException {
        m_settings.checkSettings();
        return new DataTableSpec[]{createResultSpec()};
    }

    private DataTableSpec createResultSpec() {
        return new DataTableSpec(new String[]{"json"}, new DataType[]{JSONCell.TYPE});
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveSettingsTo(final NodeSettingsWO settings) {
        m_settings.saveSettingsTo(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadValidatedSettingsFrom(final NodeSettingsRO settings)
            throws InvalidSettingsException {
        m_settings.loadSettingsFrom(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void validateSettings(final NodeSettingsRO settings)
            throws InvalidSettingsException {
        m_settings.validateSettings(settings);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void loadInternals(final File internDir,
            final ExecutionMonitor exec) throws IOException,
            CanceledExecutionException {
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void saveInternals(final File internDir,
            final ExecutionMonitor exec) throws IOException,
            CanceledExecutionException {
    }

}

