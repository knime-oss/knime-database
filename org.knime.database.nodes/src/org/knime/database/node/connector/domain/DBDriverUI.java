/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME GmbH, Konstanz, Germany
 *  Website: http://www.knime.org; Email: contact@knime.org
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
 *  KNIME and ECLIPSE being a combined program, KNIME GMBH herewith grants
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
 *   Nov 11, 2017 (viktor): created
 */
package org.knime.database.node.connector.domain;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.driver.URLTemplate;

/**
 * A database driver representation for the {@code DBConnector} node dialog.
 *
 * @author Viktor Buria
 */
public class DBDriverUI implements Comparable<DBDriverUI> {

    private final DBDriverWrapper m_driver;

    private final String m_name;

    private final List<String> m_urlTemplates;

    private final String m_toolTip;

    /**
     * Constructs the {@link DBDriverUI} object.
     *
     * @param driver the {@linkplain DBDriverWrapper driver wrapper}
     */
    public DBDriverUI(final DBDriverWrapper driver) {
        Objects.requireNonNull(driver, "driver must not be null");
        m_driver = driver;
        m_name = driver.getDriverDefinition().getName();
        m_urlTemplates = Collections.unmodifiableList(
            m_driver.getURLTemplates().getAll().stream().map(URLTemplate::getTemplate).collect(Collectors.toList()));
        m_toolTip = buildToolTip(driver.getDriverDefinition());
    }

    private String buildToolTip(final DBDriverDefinition driver) {
        final StringBuilder sb = new StringBuilder("<html>");
        sb.append(String.format("%s : [%s]", driver.getDriverClass(), driver.getVersion()));
        final String description = driver.getDescription();
        if (StringUtils.isNoneBlank(description)) {
            sb.append("<br>").append(description);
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
     * Gets the driver name.
     *
     * @return the name of driver
     */
    public String getName() {
        return m_name;
    }

    /**
     * Gets a tool tip message for the given driver.
     *
     * @return the tool tip message
     */
    public String getToolTip() {
        return m_toolTip;
    }

    /**
     * Gets an URL templates for the given.
     *
     * @return the driver URL templates
     */
    public List<String> getUrlTemplates() {
        return m_urlTemplates;
    }

    @Override
    public String toString() {
        return m_name;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((m_name == null) ? 0 : m_name.hashCode());
        return result;
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        final DBDriverUI other = (DBDriverUI)obj;
        if (m_name == null) {
            if (other.m_name != null) {
                return false;
            }
        } else if (!m_name.equals(other.m_name)) {
            return false;
        }
        return true;
    }

    @Override
    public int compareTo(final DBDriverUI object) {
        return m_name.compareTo(object.getName());
    }

}
