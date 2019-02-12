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

package org.knime.database.driver;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

import org.knime.database.DBType;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.connection.impl.DBConnectionManagerAttributes;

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
        return DBConnectionManagerAttributes.getAttributes();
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

    /**
     * @param driverFiles paths to the driver files
     */
    public void setDriverFiles(final String[] driverFiles) {
        m_driverFiles.clear();
        m_driverFiles.addAll(Arrays.asList(driverFiles));
    }

    /**
     * @param driverClassName the name of the driver class
     */
    public void setDriverClassName(final String driverClassName) {
        m_driverClassName = driverClassName;
    }

    /**
     * @param dbType unique {@link DBType}
     */
    public void setDBType(final DBType dbType) {
        m_dbType = dbType;
    }

    /**
     * @param driverDescription driver description
     */
    public void setDriverDescription(final String driverDescription) {
        m_driverDescription = driverDescription;
    }

    /**
     * @param driverFilesToRemove driver files that should be removed
     */
    public void removeDriverFiles(final String... driverFilesToRemove) {
        m_driverFiles.removeAll(Arrays.asList(driverFilesToRemove));
    }

    /**
     * @return url template
     */
    public String getUrlTemplate() {
        return m_urlTemplate;
    }

    /**
     * @param urlTemplate the jdbc url template
     */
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
