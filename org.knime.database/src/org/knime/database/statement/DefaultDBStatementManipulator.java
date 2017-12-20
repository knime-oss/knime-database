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
package org.knime.database.statement;

import java.util.Random;

import org.apache.commons.lang3.StringUtils;
import org.knime.database.api.SQLQuery;
import org.knime.database.api.session.KNIMEDBProperties;
import org.knime.database.api.statement.DBStatementManipulator;
import org.knime.database.metadata.model.DBTableName;

/**
 *
 * @author Mor Kalla, KNIME.com
 */
public class DefaultDBStatementManipulator implements DBStatementManipulator {

    private final Random m_random = new Random();

    private final KNIMEDBProperties m_properties;

    /**Constructor for class DefaultDBStatementManipulator.
     * @param properties
     */
    public DefaultDBStatementManipulator(final KNIMEDBProperties properties) {
        m_properties = properties;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String quoteIdentifier(final String identifier) {
        final String quote = m_properties.getIdentifierQuoteString();
        return StringUtils.isBlank(quote) ? identifier : quote + identifier + quote;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getSQLTableName(final String schema, final String table) {
        return StringUtils.isBlank(schema) ? quoteIdentifier(table)
            : quoteIdentifier(schema) + "." + quoteIdentifier(table);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getSQLTableName(final DBTableName table) {
        return getSQLTableName(table.getSchemaName(), table.getName());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SQLQuery forMetadataOnly(final SQLQuery sql) {
        return new SQLQuery("SELECT * FROM (" + sql.getQuery() + ") " + getTempTableName() + " WHERE (1 = 0)");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getTempTableName() {
        return "tempTable_" + Math.abs(m_random.nextLong());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String terminalCharacter() {
        return ";";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String enrichTempTableName(final String tempTable) {
        return tempTable;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String temporary() {
        return "TEMPORARY";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String ifNotExists() {
        return "IF NOT EXISTS";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean supportsIfNotExists() {
        return true;
    }

}
