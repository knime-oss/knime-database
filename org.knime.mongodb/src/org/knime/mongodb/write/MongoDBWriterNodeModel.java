package org.knime.mongodb.write;

import java.io.File;
import java.io.IOException;

import org.jongo.Jongo;
import org.jongo.MongoCollection;
import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.json.JSONValue;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;

import com.mongodb.DB;
import com.mongodb.MongoClient;

/**
 * This is the model implementation of MongoDBWriter.
 *
 *
 * @author Alexander Fillbrunn
 */
public class MongoDBWriterNodeModel extends NodeModel {

    private MongoDBWriterSettings m_settings = new MongoDBWriterSettings();

    /**
     * Constructor for the node model.
     */
    protected MongoDBWriterNodeModel() {
        super(1, 0);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected BufferedDataTable[] execute(final BufferedDataTable[] inData,
            final ExecutionContext exec) throws Exception {

        MongoClient client = m_settings.getClient();
        try {
            DB mongoDB = client.getDB(m_settings.getDb().getStringValue());

            // Jongo handles the query notation as used in the mongodb shell
            Jongo jongo = new Jongo(mongoDB);
            MongoCollection collection = jongo.getCollection(m_settings.getCollection().getStringValue());

            if (m_settings.getDropDB().getBooleanValue()) {
                collection.drop();
            }

            int idx = inData[0].getDataTableSpec().findColumnIndex(m_settings.getInColumn().getStringValue());
            int counter = 0;
            final double max = inData[0].size();
            for (DataRow row : inData[0]) {
                exec.checkCanceled();
                exec.setProgress(++counter / max);
                JSONValue cell = (JSONValue)row.getCell(idx);
                collection.insert(cell.getJsonValue().toString());
            }
        } finally {
            client.close();
        }
        return new BufferedDataTable[0];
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
        return new DataTableSpec[0];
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

