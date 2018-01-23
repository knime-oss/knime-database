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
 *   Oct 11, 2017 (Viktor_Buria): created
 */
package org.knime.database.agent;

import java.io.Serializable;
import java.util.Map;
import java.util.Objects;

import org.knime.database.KNIMEDBProperties;
import org.knime.database.connection.ConnectionProvider;
import org.knime.database.connection.transaction.TransactionHandler;

/**
 *
 * @author Viktor Buria, KNIME
 */
public class DBAgentParameters {

    private final Map<String, ? extends Serializable> m_attributeValues;

    private final ConnectionProvider m_connectionProvider;

    private final String m_dialectName;

    private final KNIMEDBProperties m_knimedbProperties;

    private final TransactionHandler m_transactionHandler;

    /**
     * @param attributeValues {@link Map}
     * @param connectionProvider {@link ConnectionProvider}
     * @param dialectName {@link String}
     * @param knimedbProperties {@link KNIMEDBProperties}
     * @param transactionHandler {@link TransactionHandler}
     */
    public DBAgentParameters(final Map<String, ? extends Serializable> attributeValues,
        final ConnectionProvider connectionProvider, final String dialectName,
        final KNIMEDBProperties knimedbProperties, final TransactionHandler transactionHandler) {
        m_attributeValues = Objects.requireNonNull(attributeValues, "attributeValues");
        m_connectionProvider = Objects.requireNonNull(connectionProvider, "connectionProvider");
        m_dialectName = Objects.requireNonNull(dialectName, "dialectName");
        m_knimedbProperties = Objects.requireNonNull(knimedbProperties, "knimedbProperties");
        m_transactionHandler = Objects.requireNonNull(transactionHandler, "transactionHandler");
    }

    /**
     * @return the attribute values.
     */
    public Map<String, ? extends Serializable> getAttributeValues() {
        return m_attributeValues;
    }

    /**
     * @return the connection provider.
     */
    public ConnectionProvider getConnectionProvider() {
        return m_connectionProvider;
    }

    /**
     * @return the name of the chosen dialect.
     */
    public String getDialectName() {
        return m_dialectName;
    }

    /**
     * @return the KNIME database properties.
     */
    public KNIMEDBProperties getKnimedbProperties() {
        return m_knimedbProperties;
    }

    /**
     * @return the transaction handler.
     */
    public TransactionHandler getTransactionHandler() {
        return m_transactionHandler;
    }

}
