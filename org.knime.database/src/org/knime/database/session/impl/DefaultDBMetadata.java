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

package org.knime.database.session.impl;

import java.sql.DatabaseMetaData;

import org.knime.core.node.NodeLogger;
import org.knime.database.session.DBMetadata;

/**
 * Container that holds information about the database.
 *
 * @author Zkriya Rakhimberdiyev
 * @since 4.6
 */
public class DefaultDBMetadata implements DBMetadata {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(DefaultDBMetadata.class);

    private static final String[] EMPTY_STRING_ARRAY = new String[0];
    private static final boolean DEFAULT_SUPPORTS_UNION = false;
    private static final boolean DEFAULT_SUPPORTS_UNION_ALL = false;

    private final String[] m_sqlFunctions;

    private final String[] m_sqlKeywords;

    private final boolean m_supportsUnion;

    private final boolean m_supportsUnionAll;

    private static String[] fetchSQLFunctions(final DatabaseMetaData metaData) {
        try {
            return (metaData.getNumericFunctions() + "," + metaData.getStringFunctions() + ","
                + metaData.getSystemFunctions() + "," + metaData.getTimeDateFunctions()).split(",");
        } catch (Exception e) {
            LOGGER.warn("Couldn't fetch SQL functions from database. ", e);
            return EMPTY_STRING_ARRAY;
        }
    }

    private static String[] fetchSQLKeywords(final DatabaseMetaData metaData) {
        try {
            return metaData.getSQLKeywords().split(",");
        } catch (Exception e) {
            LOGGER.warn("Couldn't fetch SQL keywords from database. ", e);
            return EMPTY_STRING_ARRAY;
        }
    }

    private static boolean fetchSupportsUnion(final DatabaseMetaData metaData) {
        try {
            return metaData.supportsUnion();
        } catch (Exception e) {
            LOGGER.warn("Couldn't fetch supportsUnion meta data from database. ", e);
            return DEFAULT_SUPPORTS_UNION;
        }
    }

    private static boolean fetchSupportsUnionAll(final DatabaseMetaData metaData) {
        try {
            return metaData.supportsUnionAll();
        } catch (Exception e) {
            LOGGER.warn("Couldn't fetch supportsUnionAll meta data from database. ", e);
            return DEFAULT_SUPPORTS_UNION_ALL;
        }
    }

    /**
     * Constructs a {@link DefaultDBMetadata} with default values.
     */
    public DefaultDBMetadata() {
        m_sqlFunctions = EMPTY_STRING_ARRAY;
        m_sqlKeywords = EMPTY_STRING_ARRAY;
        m_supportsUnion = DEFAULT_SUPPORTS_UNION;
        m_supportsUnionAll = DEFAULT_SUPPORTS_UNION_ALL;
    }

    /**
     * Constructs a {@link DefaultDBMetadata} with default values.
     * @param sqlFunctions the sql functions
     * @param sqlKeywords the sql keywords
     * @param supportsUnion <code>true</code> if union is supported
     * @param supportsUnionAll <code>true</code> if union all is supported
     */
    public DefaultDBMetadata(final String[] sqlFunctions, final String[] sqlKeywords,
        final boolean supportsUnion, final boolean supportsUnionAll) {
        m_sqlFunctions = sqlFunctions;
        m_sqlKeywords = sqlKeywords;
        m_supportsUnion = supportsUnion;
        m_supportsUnionAll = supportsUnionAll;
    }

    /**
     * Constructs a {@link DefaultDBMetadata} with values retrieved from {@link DatabaseMetaData}.
     *
     * @param metaData {@link DatabaseMetaData}
     */
    public DefaultDBMetadata(final DatabaseMetaData metaData) {
        m_sqlFunctions = fetchSQLFunctions(metaData);
        m_sqlKeywords = fetchSQLKeywords(metaData);
        m_supportsUnion = fetchSupportsUnion(metaData);
        m_supportsUnionAll = fetchSupportsUnionAll(metaData);
    }

    @Override
    public String[] getSQLFunctions() {
        return m_sqlFunctions;
    }

    @Override
    public String[] getSQLKeywords() {
        return m_sqlKeywords;
    }

    @Override
    public boolean isSupportsUnion() {
        return m_supportsUnion;
    }

    @Override
    public boolean isSupportsUnionAll() {
        return m_supportsUnionAll;
    }
}
