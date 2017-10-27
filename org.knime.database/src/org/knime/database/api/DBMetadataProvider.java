/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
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

package org.knime.database.api;

import java.io.IOException;
import java.security.InvalidKeyException;
import java.sql.SQLException;
import java.sql.Timestamp;

import javax.crypto.BadPaddingException;
import javax.crypto.IllegalBlockSizeException;

import org.knime.core.node.InvalidSettingsException;
import org.knime.database.metadata.model.DBMetadata;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public interface DBMetadataProvider {


    /**
     * Get the metadata.
     *
     * @return the DBMetadata
     */
    public DBMetadata getMetadata();

    /**
     * Fetch the metadata from the database.
     *
     * @throws SQLException
     * @throws InvalidSettingsException
     * @throws IOException
     * @throws IllegalBlockSizeException
     * @throws BadPaddingException
     * @throws InvalidKeyException
     */
    public void refresh() throws SQLException, InvalidSettingsException, IOException, InvalidKeyException,
        BadPaddingException, IllegalBlockSizeException;

    /**
     * The timestamp when the metadata is last refreshed.
     *
     * @return the timestamp
     */
    public Timestamp getTimestamp();


}
