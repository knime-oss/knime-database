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

package org.knime.database.node.connector.domain;

import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringEscapeUtils.escapeHtml3;

import java.util.Objects;

import org.apache.commons.lang3.StringUtils;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverWrapper;

/**
 * A database driver representation for the {@code DBConnector} node dialog.
 *
 * @author Viktor Buria
 */
public class DBDriverUI implements Comparable<DBDriverUI> {

    private final DBDriverWrapper m_driver;

    private final String m_toolTip;


    /**
     * Constructs the {@link DBDriverUI} object.
     *
     * @param driver the {@linkplain DBDriverWrapper driver wrapper}
     */
    public DBDriverUI(final DBDriverWrapper driver) {
        this(driver, buildToolTip(driver));
    }

    /**
     * Constructs the {@link DBDriverUI} object.
     *
     * @param driver the {@linkplain DBDriverWrapper driver wrapper}
     * @param toolTip tool tip to display on mouse over
     */
    public DBDriverUI(final DBDriverWrapper driver, final String toolTip) {
        m_driver = requireNonNull(driver, "driver");
        m_toolTip = toolTip;
    }

    private static String buildToolTip(final DBDriverWrapper driver) {
        final DBDriverDefinition definition = driver.getDriverDefinition();
        final StringBuilder sb = new StringBuilder("<html>") // Forced line break.
            .append(driver.isDeprecated() ? "<b>&#9888;&nbsp;Unsupported driver&nbsp;&#9888;</b><br>" : "")
            .append("<b>ID:</b>&nbsp;").append(escapeHtml3(definition.getId())) // Forced line break.
            .append("<br><b>Class:</b>&nbsp;").append(definition.getDriverClass()) // Forced line break.
            .append("<br><b>Version:</b>&nbsp;").append(definition.getVersion()) // Forced line break.
            .append("<br><b>URL template:</b>&nbsp;").append(escapeHtml3(driver.getURLTemplate()));
        final String description = definition.getDescription();
        if (StringUtils.isNoneBlank(description)) {
            sb.append("<br><i>").append(escapeHtml3(description)).append("</i>");
        }
        sb.append("</html>");
        return sb.toString();
    }

    /**
     * Gets the underlying {@link DBDriverWrapper} object.
     *
     * @return the database {@linkplain DBDriverWrapper driver}
     */
    public DBDriverWrapper getDriver() {
        return m_driver;
    }

    /**
     * Gets the driver ID.
     *
     * @return the ID of the driver
     */
    public String getId() {
        return m_driver.getDriverDefinition().getId();
    }

    /**
     * Gets a tool tip message for the given driver.
     *
     * @return the tool tip message
     */
    public String getToolTip() {
        return m_toolTip;
    }

    @Override
    public String toString() {
        final DBDriverDefinition definition = m_driver.getDriverDefinition();
        return definition.getName() + " [ID: " + definition.getId() + ']';
    }

    @Override
    public int hashCode() {
        return Objects.hash(m_driver.getDriverDefinition().getId());
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        final DBDriverUI other = (DBDriverUI)obj;
        return Objects.equals(getId(), other.getId());
    }

    @Override
    public int compareTo(final DBDriverUI object) {
        return m_driver.getDriverDefinition().compareTo(object.m_driver.getDriverDefinition());
    }

}
