package org.knime.mongodb.save;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;

import org.knime.core.data.DataRow;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.json.JSONCell;
import org.knime.core.node.BufferedDataTable;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionContext;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeModel;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;

import com.mongodb.DB;
import com.mongodb.DBCollection;
import com.mongodb.DBObject;
import com.mongodb.MongoClient;
import com.mongodb.MongoCredential;
import com.mongodb.ServerAddress;
import com.mongodb.util.JSON;

/**
 * This is the model implementation of MongoDBSave.
 *
 *
 * @author Alexander Fillbrunn
 */
public class MongoDBSaveNodeModel extends NodeModel {

    private MongoDBSaveSettings m_settings = new MongoDBSaveSettings();

    /**
     * Constructor for the node model.
     */
    protected MongoDBSaveNodeModel() {
        super(1, 0);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected BufferedDataTable[] execute(final BufferedDataTable[] inData,
            final ExecutionContext exec) throws Exception {

        MongoClient client;
        if (m_settings.getUsername().getStringValue().length() > 0) {
            MongoCredential cred = MongoCredential.createCredential(m_settings.getUsername().getStringValue(),
                    m_settings.getDb().getStringValue(), m_settings.getPassword().getStringValue().toCharArray());

            client = new MongoClient(new ServerAddress(m_settings.getHost().getStringValue(),
                             Integer.parseInt(m_settings.getPort().getStringValue())), Arrays.asList(cred));
        } else {
            client = new MongoClient(new ServerAddress(m_settings.getHost().getStringValue(),
                                                       Integer.parseInt(m_settings.getPort().getStringValue())));
        }

        DB mongoDB = client.getDB(m_settings.getDb().getStringValue());
        DBCollection collection = mongoDB.getCollection(m_settings.getCollection().getStringValue());

        int idx = inData[0].getDataTableSpec().findColumnIndex(m_settings.getInColumn().getStringValue());
        int counter = 0;
        for (DataRow row : inData[0]) {
            exec.checkCanceled();
            exec.setProgress((double)inData[0].getRowCount() / ++counter);
            JSONCell cell = (JSONCell)row.getCell(idx);
            collection.save((DBObject)JSON.parse(cell.getJsonValue().toString()));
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

