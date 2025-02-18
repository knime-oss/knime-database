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
 */

package org.knime.database.node.testing.framework;

import static org.knime.database.node.TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA;
import static org.knime.database.node.TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA;
import static org.knime.database.node.TestConstants.TEST_SESSION_ID;

import java.sql.SQLException;

import org.junit.jupiter.api.AfterEach;
import org.knime.core.node.CanceledExecutionException;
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
    @AfterEach
    public void tearDownDatabase() throws SQLException {
        DBHelper.disposeDatabase();
    }

    /**
     * Register default DB Session for testing purpose.
     *
     * @throws CanceledExecutionException if the execution of the operation has been canceled.
     * @throws SQLException if an error occurs during the initialization of the database connection.
     */
    protected void registerDBSession() throws CanceledExecutionException, SQLException {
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

        return DBDataPortObjectSpec.create(null, getSessionID(),
            KNIME_TO_EXTERNAL_MAPPING_DATA, EXTERNAL_TO_KNIME_MAPPING_DATA, () -> dataObject);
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
