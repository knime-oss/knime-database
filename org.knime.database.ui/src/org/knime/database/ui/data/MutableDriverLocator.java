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

package org.knime.database.ui.data;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;

import org.knime.database.DBType;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.driver.DBDriverLocator;
import org.knime.database.driver.URLTemplate;
import org.knime.database.driver.URLTemplates;

/**
 *
 * equals() / hashCode() uses m_driverName ONLY as this uniquely identifies the driver
 *
 * @author Tamas_Pacsay
 */
public class MutableDriverLocator implements DBDriverLocator {
    private static final URLTemplates NO_URL_TEMPLATES = new URLTemplates();

    private String m_driverName;

    private final Set<String> m_driverFiles = new LinkedHashSet<>();

    private final Set<String> m_unmodifiableDriverFiles = Collections.unmodifiableSet(m_driverFiles);

    private String m_driverClassName;

    private DBType m_dBType;

    private String m_driverDescription;

    private String m_urlTemplate;

    private JdbcProperties m_jdbcProperties;

    /**
     * Constructor for class MutableDriverLocator.
     *
     * @param driverName
     * @param driverClassName
     * @param dBType
     * @param driverDescription
     * @param urlTemplate
     * @param jdbcProperties
     */
    public MutableDriverLocator(final String driverName, final String driverClassName, final DBType dBType,
        final String driverDescription, final String urlTemplate, final JdbcProperties jdbcProperties) {
        m_driverName = driverName;
        m_driverClassName = driverClassName;
        m_dBType = dBType;
        m_driverDescription = driverDescription;
        m_urlTemplate = urlTemplate;
        if (jdbcProperties != null) {
            m_jdbcProperties = new JdbcProperties(jdbcProperties.getProperties());
        } else {
            m_jdbcProperties = new JdbcProperties(new Properties());
        }
    }

    @Override
    public String getDriverName() {
        return m_driverName;
    }

    /**
     * Gets the {@link Set} of driver path strings.
     *
     * @return an unmodifiable {@link Set} containing the absolute paths of the files and directories of files that
     *         contain driver classes.
     */
    public Set<String> getDriverPaths() {
        return m_unmodifiableDriverFiles;
    }

    /**
     * Sets the driver path strings.
     *
     * @param driverPaths the {@link Collection} of driver path strings to set.
     */
    public void setDriverPaths(final Collection<String> driverPaths) {
        Objects.requireNonNull(driverPaths, "driverPaths");
        m_driverFiles.clear();
        m_driverFiles.addAll(driverPaths);
    }

    @Override
    public String[] getDriverFiles() {
        return m_driverFiles.toArray(new String[m_driverFiles.size()]);
    }

    @Override
    public String getDriverClassName() {
        return m_driverClassName;
    }

    @Override
    public DBType getDBType() {
        return m_dBType;
    }

    /**
     * Gets the description of this driver locator.
     *
     * @return the description of this driver locator.
     */
    public String getDriverDescription() {
        return m_driverDescription;
    }

    @Override
    public AttributeCollection getAttributes() {
        return DBConnectionManager.getAttributes();
    }

    public JdbcProperties getJdbcProperties() {
        return m_jdbcProperties;
    }

    /**
     * Sets the name of the database driver.
     *
     * @param driverName the new name of the driver.
     */
    public void setDriverName(final String driverName) {
        m_driverName = driverName;
    }

    public void setDriverFiles(final String[] driverFiles) {
        m_driverFiles.clear();
        m_driverFiles.addAll(Arrays.asList(driverFiles));
    }

    public void setDriverClassName(final String driverClassName) {
        m_driverClassName = driverClassName;
    }

    public void setdBType(final DBType dBType) {
        m_dBType = dBType;
    }

    public void setDriverDescription(final String driverDescription) {
        m_driverDescription = driverDescription;
    }

    public void setJdbcProperties(final JdbcProperties jdbcProperties) {
        m_jdbcProperties = jdbcProperties;
    }

    public void removeDriverFiles(final String... driverFilesToRemove) {
        m_driverFiles.removeAll(Arrays.asList(driverFilesToRemove));
    }

    public String getUrlTemplate() {
        return m_urlTemplate;
    }

    public void setUrlTemplate(final String urlTemplate) {
        m_urlTemplate = urlTemplate;
    }

    public DBType getdBType() {
        return m_dBType;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((m_driverName == null) ? 0 : m_driverName.hashCode());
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
        MutableDriverLocator other = (MutableDriverLocator)obj;
        if (m_driverName == null) {
            if (other.m_driverName != null) {
                return false;
            }
        } else if (!m_driverName.equals(other.m_driverName)) {
            return false;
        }
        return true;
    }

    @Override
    public URLTemplates getURLTemplates() {
        return m_urlTemplate == null || m_urlTemplate.isEmpty() ? NO_URL_TEMPLATES
            : new URLTemplates(new URLTemplate(URLTemplate.NAME_DEFAULT, m_urlTemplate));
    }
}
