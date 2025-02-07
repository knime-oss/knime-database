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

package org.knime.database.node.manipulation.columnrename.regex;

import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import org.apache.commons.lang3.StringUtils;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.node.DBNodeConfig;

/**
 * Configuration class for the database column rename regex node.
 *
 * @author Mor Kalla
 */
public final class DBRenameColumnRegexConfig implements DBNodeConfig {

    /**Error message for an empty search string.*/
    public static final String MSG_EMPTY_SEARCH_STRING = "Please provide a search string";

    private static final String DEFAULT_SEARCH_STRING = "(.+)";

    private static final String DEFAULT_REPLACE_STRING = "prefix_$1";

    private static final boolean DEFAULT_CASE_INSENSITIVE = false;

    private static final boolean DEFAULT_LITERAL = false;

    private String m_searchString = DEFAULT_SEARCH_STRING;

    private String m_replaceString = DEFAULT_REPLACE_STRING;

    private boolean m_caseInsensitive = DEFAULT_CASE_INSENSITIVE;

    private boolean m_literal = DEFAULT_LITERAL;

    /**
     * Gets the search string.
     *
     * @return the search string
     */
    public String getSearchString() {
        return m_searchString;
    }

    /**
     * Sets the search string.
     *
     * @param searchString the search string to set
     */
    public void setSearchString(final String searchString) {
        m_searchString = searchString;
    }

    /**
     * Gets the replace string.
     *
     * @return the replace string
     */
    public String getReplaceString() {
        return m_replaceString;
    }

    /**
     * Sets the replace string.
     *
     * @param replaceString the replace string to set
     */
    public void setReplaceString(final String replaceString) {
        m_replaceString = replaceString;
    }

    /**
     * Gets if the regex is case sensitive or not.
     *
     * @return {@code true} if case sensitive
     */
    public boolean isCaseInsensitive() {
        return m_caseInsensitive;
    }

    /**
     * Sets if regex is case sensitive or not.
     *
     * @param caseInsensitive {@code true} if regex is case sensitive
     */
    public void setCaseInsensitive(final boolean caseInsensitive) {
        m_caseInsensitive = caseInsensitive;
    }

    /**
     * Gets if the regex is literal or not.
     *
     * @return {@code true} if literal
     */
    public boolean isLiteral() {
        return m_literal;
    }

    /**
     * Sets if regex is literal or not.
     *
     * @param literal {@code true} if regex is literal
     */
    public void setLiteral(final boolean literal) {
        m_literal = literal;
    }

    /**
     * Gets the search pattern based on settings.
     *
     * @return the {@link Pattern} object
     * @throws InvalidSettingsException if settings are invalid
     */
    public Pattern getSearchPattern() throws InvalidSettingsException {
        try {
            int flags = 0;
            if (m_caseInsensitive) {
                flags = flags | Pattern.CASE_INSENSITIVE;
            }
            if (m_literal) {
                flags = flags | Pattern.LITERAL;
            }
            return Pattern.compile(m_searchString, flags);
        } catch (PatternSyntaxException e) {
            throw new InvalidSettingsException("Invalid search pattern: " + e.getMessage(), e);
        }
    }

    @Override
    public void saveSettingsTo(final NodeSettingsWO settings) {
        if (m_searchString != null) {
            settings.addString("searchString", m_searchString);
            settings.addString("replaceString", m_replaceString);
            settings.addBoolean("isCaseInsensitive", m_caseInsensitive);
            settings.addBoolean("isLiteral", m_literal);
        }
    }

    @Override
    public void validateSettings(final NodeSettingsRO settings) throws InvalidSettingsException {
        final String searchString = settings.getString("searchString");
        if (StringUtils.isEmpty(searchString)) {
            throw new InvalidSettingsException(MSG_EMPTY_SEARCH_STRING);
        }
    }

    @Override
    public void loadValidatedSettingsFrom(final NodeSettingsRO settings) throws InvalidSettingsException {
        m_searchString = settings.getString("searchString");
        m_replaceString = settings.getString("replaceString");
        m_caseInsensitive = settings.getBoolean("isCaseInsensitive");
        m_literal = settings.getBoolean("isLiteral");
    }

    /**
     * Loads validated settings from the {@link NodeSettings} in dialog.
     *
     * @param settings the {@link NodeSettings} object
     */
    public void loadValidatedSettingsInDialog(final NodeSettingsRO settings) {
        m_searchString = settings.getString("searchString", DEFAULT_SEARCH_STRING);
        m_replaceString = settings.getString("replaceString", DEFAULT_REPLACE_STRING);
        m_caseInsensitive = settings.getBoolean("isCaseInsensitive", DEFAULT_CASE_INSENSITIVE);
        m_literal = settings.getBoolean("isLiteral", DEFAULT_LITERAL);
    }

}
