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

package org.knime.database.port;

import java.util.Optional;

import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;
import org.knime.database.session.DBSessionSummary;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

/**
 * Generic database port interface.
 *
 * @author Viktor Buria
 */
public interface DBPortObject {

    /**
     * Gets a database session ID.
     *
     * @return the {@link DBSessionID}
     */
    DBSessionID getSessionID();

    /**
     * Returns the {@link DBSessionSummary} if available. The {@link DBSessionSummary} is a subset of the
     * {@link DBSessionInformation} which is also available if the session does not exist.
     * However due to backward compatibility it sill might not always be available since the information hasn't been
     * stored in the port object prior KNIME 4.4.
     *
     * @return the {@link DBSessionSummary} if available
     * @since 4.4
     * @see #getSessionInformation()
     */
    default Optional<DBSessionSummary> getSessionSummary() {
        return Optional.empty();
    }

    /**
     * Gets a database session information object if the session exists otherwise it throws an exception.
     * If you don't need the db session to exists or only require a subset of the {@link DBSessionInformation} use
     * the {@link #getSessionSummary()} method instead which won't thorw an exception if the session does not exist.
     *
     * @return the {@link DBSessionInformation}
     * @throws IllegalStateException if database session couldn't be found by session ID.
     * @see #isSessionExists()
     * @see #getSessionSummary()
     */
    DBSessionInformation getSessionInformation();

    /**
     * Checks if database session exists.
     *
     * @return {@code true} when DB session was created, otherwise {@code false}.
     */
    boolean isSessionExists();

    /**
     * Gets an existing database session.
     *
     * @return the {@link DBSession}
     * @throws IllegalStateException if database session couldn't be found by session ID.
     * @see #isSessionExists()
     */
    DBSession getDBSession();

    /**
     * Gets the configuration that contains the KNIME to external data type mapping rules.
     *
     * @return a {@link DataTypeMappingConfiguration} object.
     */
    DataTypeMappingConfigurationData getKnimeToExternalTypeMapping();

    /**
     * Gets the configuration that contains the external to KNIME data type mapping rules.
     *
     * @return a {@link DataTypeMappingConfiguration} object.
     */
    DataTypeMappingConfigurationData getExternalToKnimeTypeMapping();

}
