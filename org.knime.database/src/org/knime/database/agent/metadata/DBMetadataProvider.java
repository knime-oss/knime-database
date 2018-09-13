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

package org.knime.database.agent.metadata;

import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.model.DBMetadata;

/**
 * Database metadata provider interface.
 *
 * @author Mor Kalla, KNIME.com
 */
public interface DBMetadataProvider {

    /**
     * Get the metadata.
     *
     * @return the {@link DBMetadata} if already fetched from the database.
     * @see #refresh(ExecutionMonitor)
     */
    Optional<DBMetadata> getMetadata();

    /**
     * Fetch the metadata from the database.
     *
     * @param executionMonitor the {@link ExecutionMonitor}
     * @return the {@link DBMetadata}
     *
     * @throws SQLException if a database throw an exception
     * @throws CanceledExecutionException if operation has been canceled
     */
    DBMetadata refresh(ExecutionMonitor executionMonitor) throws SQLException, CanceledExecutionException;

    /**
     * The timestamp when the metadata is last refreshed.
     *
     * @return the timestamp
     * @see #refresh(ExecutionMonitor)
     */
    Optional<Timestamp> getTimestamp();

    /**
     * Interface used to get the {@link DBMetadata}.
     */
    @FunctionalInterface
    interface DBMetadataCreator {

        /**
         * Gets database metadata specification.
         *
         * @param executionMonitor the {@link ExecutionMonitor}
         * @return the {@link DBMetadata}
         * @throws SQLException if a database throw an exception
         * @throws CanceledExecutionException if the user has canceled the operation
         */
        DBMetadata getMetadata(ExecutionMonitor executionMonitor) throws SQLException, CanceledExecutionException;

    }

}
