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
 *
 * History
 *   Sep 22, 2017 (Tobias): created
 */
package org.knime.database.session;

import java.io.Serializable;
import java.util.Map;

import org.knime.database.DBTypeProvider;
import org.knime.database.attribute.Attribute;
import org.knime.database.connection.DBConnectionParameters;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.driver.DBDriverDefinition;

/**
 * Container for database session related information, e.g.&nbsp;UUID, JDBC URL, user name, password.
 *
 * @author Tobias Koetter
 */
public interface DBSessionInformation extends DBTypeProvider {

    /**
     * Message for when no information is available.
     */
    String HTML_NO_DATA = "<html><body><strong>No Session Information Available</strong></body></html>";

    /**
     * Gets the HTML representation of a {@link DBSessionInformation}.
     *
     * @param sessionInformation the session information whose HTML representation to get. May be {@code null}.
     * @return the HTML representation of {@code sessionInformation}.
     */
    static String toHtmlString(final DBSessionInformation sessionInformation) {
        return sessionInformation == null ? HTML_NO_DATA : sessionInformation.toHtmlString();
    }

    /**
     * Gets the unique ID of the {@link DBSession}.
     *
     * @return the unique ID of the {@link DBSession}.
     */
    DBSessionID getID();

    /**
     * Gets the name of the chosen {@link DBSQLDialect}.
     *
     * @return the name of the chosen {@link DBSQLDialect}.
     */
    String getDialectId();

    /**
     * Gets the {@link DBDriverDefinition}.
     *
     * @return the {@link DBDriverDefinition}.
     */
    DBDriverDefinition getDriverDefinition();

    /**
     * Gets the {@link DBConnectionParameters}.
     *
     * @return the {@link DBConnectionParameters}.
     */
    DBConnectionParameters getConnectionParameters();

    /**
     * Gets raw mapping of attribute IDs to values received from the user settings.
     *
     * @return the unmodifiable {@linkplain Map mapping} of {@linkplain Attribute attribute} values.
     */
    Map<String, ? extends Serializable> getAttributeValues();

    /**
     * Gets a HTML containing the data of this session information.
     *
     * @return a HTML containing the data of this session information.
     */
    String toHtmlString();

}
