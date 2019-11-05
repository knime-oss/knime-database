/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.session.impl;

import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;

import java.io.Serializable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import org.knime.database.DBType;
import org.knime.database.attribute.Attribute;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;

/**
 * The default implementation of {@link DBSessionInformation}.
 *
 * @author Tobias Koetter
 */
public class DefaultDBSessionInformation implements DBSessionInformation {

    private static final String NOT_AVAILABLE = "n/a";

    private static <T> void appendHtmlSection(final StringBuilder sb, final String title, final T source,
        final Function<T, String> stringFunction) {
        appendHtmlSection(sb, title,
            source == null ? null : Objects.requireNonNull(stringFunction, "stringFunction").apply(source));
    }

    // Simple key-value representation.
    private static void appendHtmlSection(final StringBuilder sb, final String title, final String value) {
        sb.append("<strong>").append(title).append(":</strong>&nbsp;");
        sb.append("<code>").append(isBlank(value) ? NOT_AVAILABLE : value).append("</code>");
        sb.append("<br>");
    }

    private final DBConnectionController m_connectionController;

    private final DBType m_type;

    private final DBSessionID m_id;

    private final String m_dialectId;

    private final DBDriverDefinition m_driverDefinition;

    private final Map<String, ? extends Serializable> m_attributeValues;

    /**
     * Constructs a {@link DefaultDBSessionInformation} with a new unique identifier.
     *
     * @param type {@link DBType}
     * @param dialectId the ID of the chosen {@link DBSQLDialect}.
     * @param driverDefinition {@link DBDriverDefinition}
     * @param connectionController {@link DBConnectionController}
     * @param attributeValues the {@linkplain Map mapping} of {@linkplain Attribute attribute} values.
     *
     */
    public DefaultDBSessionInformation(final DBType type, final String dialectId,
        final DBDriverDefinition driverDefinition, final DBConnectionController connectionController,
        final Map<String, ? extends Serializable> attributeValues) {
        this(type, dialectId, new DBSessionID(), driverDefinition, connectionController, attributeValues);
    }

    /**
     * Constructs a {@link DefaultDBSessionInformation}.
     *
     * @param type {@link DBType}
     * @param dialectId the ID of the chosen {@link DBSQLDialect}.
     * @param id the unique id of this session
     * @param driverDefinition {@link DBDriverDefinition}
     * @param connectionController {@link DBConnectionController}
     * @param attributeValues the {@linkplain Map mapping} of {@linkplain Attribute attribute} values.
     */
    public DefaultDBSessionInformation(final DBType type, final String dialectId, final DBSessionID id,
        final DBDriverDefinition driverDefinition, final DBConnectionController connectionController,
        final Map<String, ? extends Serializable> attributeValues) {
        m_type = requireNonNull(type, "type");
        m_dialectId = requireNonNull(dialectId, "dialectId");
        m_id = requireNonNull(id, "id");
        m_driverDefinition = requireNonNull(driverDefinition, "driverDefinition");
        m_connectionController = requireNonNull(connectionController, "connectionController");
        m_attributeValues = requireNonNull(attributeValues, "attributeValues").isEmpty() ? Collections.emptyMap()
            : Collections.unmodifiableMap(new HashMap<>(attributeValues));
    }

    @Override
    public DBType getDBType() {
        return m_type;
    }

    @Override
    public String getDialectId() {
        return m_dialectId;
    }

    @Override
    public DBSessionID getID() {
        return m_id;
    }

    @Override
    public DBDriverDefinition getDriverDefinition() {
        return m_driverDefinition;
    }

    @Override
    public DBConnectionController getConnectionController() {
        return m_connectionController;
    }

    @Override
    public Map<String, ? extends Serializable> getAttributeValues() {
        return m_attributeValues;
    }

    @Override
    public String toHtmlString() {
        final StringBuilder sb = new StringBuilder("<html><body>");
        appendHtmlSection(sb, "Database type", getDBType(), DBType::getName);
        appendHtmlSection(sb, "Connection", getConnectionController(),
            DBConnectionController::getConnectionDescription);
        appendHtmlSection(sb, "Driver", getDriverDescription());
        return sb.append("</body></html>").toString();
    }

    private String getDriverDescription() {
        if (m_driverDefinition == null) {
            return NOT_AVAILABLE;
        } else {
            return String.format("%s (ID=%s, Version=%s)", m_driverDefinition.getName(), m_driverDefinition.getId(),
                m_driverDefinition.getVersion());
        }
    }

    @Override
    public String toString() {
        return "DefaultDBSessionInformation(id=" + m_id + ", dbType=" + m_type + ", driverDefinition="
            + m_driverDefinition + ", connectionController=" + m_connectionController + ", dialectId=" + m_dialectId
            + ", attributeValues=" + m_attributeValues + ')';
    }

}
