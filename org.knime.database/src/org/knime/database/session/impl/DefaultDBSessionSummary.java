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

import java.io.Serializable;
import java.util.Map;

import org.knime.database.DBType;
import org.knime.database.dialect.DBSQLDialect;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionSummary;

/**
 * Holds DB session related information.
 *
 * @author Tobias Koetter, KNIME
 * @since 4.4
 */
public class DefaultDBSessionSummary implements DBSessionSummary {

    private final DBSessionID m_id;
    private final DBType m_dbType;
    private final Map<String, ? extends Serializable> m_attributeValues;
    private String m_dialectId;
    private DBDriverDefinition m_driverDefinition;

    /**
     * Constructs a new {@link DefaultDBSessionSummary}.
     *
     * @param id {@link DBSessionID}
     * @param dbType {@link DBType}
     * @param driverDefinition {@link DBDriverDefinition}
     * @param dialectId the id of the {@link DBSQLDialect}
     * @param attributeValues attribute value {@link Map}
     */
    public DefaultDBSessionSummary(final DBSessionID id, final DBType dbType,
        final String dialectId, final DBDriverDefinition driverDefinition,
        final Map<String, ? extends Serializable> attributeValues) {
        m_id = id;
        m_dbType = dbType;
        m_dialectId = dialectId;
        m_driverDefinition = driverDefinition;
        m_attributeValues = attributeValues;
    }

    @Override
    public DBSessionID getID() {
        return m_id;
    }

    @Override
    public DBType getDBType() {
        return m_dbType;
    }
    @Override
    public String getDialectId() {
        return m_dialectId;
    }

    @Override
    public DBDriverDefinition getDriverDefinition() {
        return m_driverDefinition;
    }

    @Override
    public Map<String, ? extends Serializable> getAttributeValues() {
        return m_attributeValues;
    }

}
