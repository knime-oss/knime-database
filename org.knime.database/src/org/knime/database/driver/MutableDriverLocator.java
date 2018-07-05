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

package org.knime.database.driver;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

import org.knime.database.DBType;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.connection.impl.DBConnectionManager;

/**
 *
 * equals() / hashCode() uses m_driverId ONLY as this uniquely identifies the driver
 *
 * @author Tamas_Pacsay
 */
public class MutableDriverLocator implements DBDriverLocator {
    private static final URLTemplates NO_URL_TEMPLATES = new URLTemplates();

    private String m_driverId;

    private String m_driverName;

    private final Set<String> m_driverFiles = new LinkedHashSet<>();

    private final Set<String> m_unmodifiableDriverFiles = Collections.unmodifiableSet(m_driverFiles);

    private String m_driverClassName;

    private DBType m_dbType;

    private String m_driverDescription;

    private String m_urlTemplate;

    private String m_version;

    /**
     * Constructor for class MutableDriverLocator.
     *
     * @param driverId the ID of the driver.
     * @param driverName the name of the driver.
     * @param driverClassName the name of the {@link java.sql.Driver Driver} class.
     * @param dbType the database type of the driver.
     * @param description the description of the driver.
     * @param urlTemplate the URL template of the driver.
     * @param version the version of the driver.
     */
    public MutableDriverLocator(final String driverId, final String driverName, final String driverClassName,
        final DBType dbType, final String description, final String urlTemplate, final String version) {
        m_driverId = driverId;
        m_driverName = driverName;
        m_driverClassName = driverClassName;
        m_dbType = dbType;
        m_driverDescription = description;
        m_urlTemplate = urlTemplate;
        m_version = version == null ? "" : version;
    }

    @Override
    public String getDriverId() {
        return m_driverId;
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
        return m_dbType;
    }

    /**
     * Gets the description of the located driver.
     *
     * @return the description of the located driver.
     */
    public String getDriverDescription() {
        return m_driverDescription;
    }

    @Override
    public AttributeCollection getAttributes() {
        return DBConnectionManager.getAttributes();
    }

    /**
     * Sets the ID of the database driver.
     *
     * @param driverId the new ID of the database driver.
     */
    public void setDriverId(final String driverId) {
        m_driverId = driverId;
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

    public void setDBType(final DBType dbType) {
        m_dbType = dbType;
    }

    public void setDriverDescription(final String driverDescription) {
        m_driverDescription = driverDescription;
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

    @Override
    public int hashCode() {
        return Objects.hash(m_driverId);
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        final MutableDriverLocator other = (MutableDriverLocator)obj;
        return Objects.equals(m_driverId, other.m_driverId);
    }

    @Override
    public URLTemplates getURLTemplates() {
        return m_urlTemplate == null || m_urlTemplate.isEmpty() ? NO_URL_TEMPLATES
            : new URLTemplates(new URLTemplate(URLTemplate.NAME_DEFAULT, m_urlTemplate));
    }

    /**
     * Gets the version of the located driver.
     *
     * @return the version of the located driver or the {@linkplain String#isEmpty() empty} string, but never
     *         {@code null}.
     */
    public String getVersion() {
        return m_version;
    }

    /**
     * Sets the version of the located driver.
     *
     * @param version the new version of the located driver.
     */
    public void setVersion(final String version) {
        m_version = version == null ? "" : version;
    }
}
