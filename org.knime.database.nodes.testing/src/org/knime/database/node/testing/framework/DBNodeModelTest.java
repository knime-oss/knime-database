/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.node.testing.framework;

import static org.knime.database.node.TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA;
import static org.knime.database.node.TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA;
import static org.knime.database.node.TestConstants.TEST_SESSION_ID;

import java.sql.SQLException;

import org.junit.After;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeModel;
import org.knime.database.DBDataObject;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSessionID;

/**
 * Base class to test a <em>node model</em> with a default Database.
 *
 * @param <M> the subtype of {@link NodeModel}
 * @author Viktor Buria
 */
public abstract class DBNodeModelTest<M extends NodeModel> extends NodeModelTest<M> {

    /**
     * Remove session from the Session Cache and drop all tables in Database.
     *
     * @throws SQLException
     */
    @After
    public void tearDownDatabase() throws SQLException {
        DBHelper.disposeDatabase();
    }

    /**
     * Register default DB Session for testing purpose.
     */
    protected void registerDBSession() {
        DBHelper.registerDefaultDBSession();
    }

    /**
     * Gets the default database session ID for the node model tests.
     * 
     * @return an instance of {@link DBSessionID}
     */
    protected static DBSessionID getSessionID() {
        return TEST_SESSION_ID;
    }

    /**
     * Creates the session port object specification.
     * 
     * @return a new instance of the {@link DBSessionPortObjectSpec}
     */
    protected static DBSessionPortObjectSpec createDBSessionPortObjectSpec() {

        return new DBSessionPortObjectSpec(getSessionID(), KNIME_TO_EXTERNAL_MAPPING_DATA,
            EXTERNAL_TO_KNIME_MAPPING_DATA);
    }

    /**
     * Creates the session port object.
     * 
     * @return a new instance of the {@link DBSessionPortObject}
     */
    protected static DBSessionPortObject createDBSessionPortObject() {

        return new DBSessionPortObject(getSessionID(), KNIME_TO_EXTERNAL_MAPPING_DATA, EXTERNAL_TO_KNIME_MAPPING_DATA);
    }

    /**
     * Creates the database data port object specification.
     *
     * @param dataObject the {@link DBDataObject} object
     * @return a new instance of the {@link DBDataPortObject}
     * @throws InvalidSettingsException if settings are invalid
     */
    protected static DBDataPortObjectSpec createDBDataPortObjectSpec(final DBDataObject dataObject)
        throws InvalidSettingsException {

        return DBDataPortObjectSpec.create(getSessionID(), KNIME_TO_EXTERNAL_MAPPING_DATA,
            EXTERNAL_TO_KNIME_MAPPING_DATA, () -> dataObject, null);
    }

    /**
     * Creates the database data port object.
     * 
     * @param dataObject the {@link DBDataObject} object
     * @return a new instance of the {@link DBDataPortObject}
     */
    protected static DBDataPortObject createDBDataPortObject(final DBDataObject dataObject) {

        return new DBDataPortObject(getSessionID(), KNIME_TO_EXTERNAL_MAPPING_DATA, EXTERNAL_TO_KNIME_MAPPING_DATA,
            dataObject);
    }

}
