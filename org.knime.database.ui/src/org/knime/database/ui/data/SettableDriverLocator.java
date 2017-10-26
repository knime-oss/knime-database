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
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;

import org.knime.database.api.DBType;
import org.knime.database.api.KNIMEDBProperties;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.driver.DBDriverLocator;

/**
 *
 * @author Tamas_Pacsay
 */
public class SettableDriverLocator implements DBDriverLocator {

    private String m_driverName;

    private final Set<String> m_driverFiles;

    private String m_driverClassName;

    private DBType m_dBType;

    // TODO : pt++ : variables introduced without enhancing the implemented IF
    private String m_driverDescription;

    private String m_driverDefaultPort;

    private KNIMEDBProperties m_knimedbProperties;

    private JdbcProperties m_jdbcProperties;

    /**
     * Constructor for class SettableDriverLocator.
     *
     * @param driverName
     * @param driverFiles
     * @param driverClassName
     * @param dBType
     * @param knimedbProperties
     * @param jdbcProperties
     */
    public SettableDriverLocator(final String driverName, final String[] driverFiles, final String driverClassName,
        final DBType dBType, final String driverDescription, final String driverDefaultPort,
        final KNIMEDBProperties knimedbProperties, final JdbcProperties jdbcProperties) {
        m_driverName = driverName;
        m_driverFiles = new HashSet<>();
        m_driverFiles.addAll(Arrays.asList(driverFiles));
        m_driverClassName = driverClassName;
        m_dBType = dBType;
        m_driverDescription = driverDescription;
        m_driverDefaultPort = driverDefaultPort;
        m_knimedbProperties = new KNIMEDBProperties(knimedbProperties);

        if (jdbcProperties != null) {
            m_jdbcProperties = new JdbcProperties(jdbcProperties.getProperties());
        } else {
            m_jdbcProperties = new JdbcProperties(new Properties());
        }
    }

    /**
     * Copy constructor.
     *
     * @param otherSettableDriverLocator the object that will be copied
     */
    public SettableDriverLocator(final SettableDriverLocator otherSettableDriverLocator) {
        m_driverFiles = new HashSet<>();

        if (otherSettableDriverLocator != null) {
            m_driverName = otherSettableDriverLocator.getDriverName();
            m_driverFiles.addAll(Arrays.asList(otherSettableDriverLocator.getDriverFiles()));

            m_driverClassName = otherSettableDriverLocator.getDriverClassName();
            m_dBType = otherSettableDriverLocator.getDBType();
            m_driverDescription = otherSettableDriverLocator.getDriverDescription();
            m_knimedbProperties = new KNIMEDBProperties(otherSettableDriverLocator.getKNIMEDBProperties());

            Properties copiedProperties = new Properties();
            if (otherSettableDriverLocator.getJdbcProperties() != null) {
                otherSettableDriverLocator.getJdbcProperties().getProperties().forEach((key, value) -> {
                    copiedProperties.setProperty((String)key, (String)value);
                });
                m_jdbcProperties = new JdbcProperties(copiedProperties);
            }
        }
    }

    @Override
    public String getDriverName() {
        return m_driverName;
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

    // @Override
    public String getDriverDescription() {
        return m_driverDescription;
    }

    // @Override
    public String getDriverDefaultPort() {
        return m_driverDefaultPort;
    }

    @Override
    public KNIMEDBProperties getKNIMEDBProperties() {
        return m_knimedbProperties;
    }

    @Override
    public JdbcProperties getJdbcProperties() {
        return m_jdbcProperties;
    }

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

    public void setDriverDefaultPort(final String driverDefaultPort) {
        m_driverDefaultPort = driverDefaultPort;
    }

    public void setKnimedbProperties(final KNIMEDBProperties knimedbProperties) {
        m_knimedbProperties = knimedbProperties;
    }

    public void setJdbcProperties(final JdbcProperties jdbcProperties) {
        m_jdbcProperties = jdbcProperties;
    }

    public void removeDriverFiles(final String... driverFilesToRemove) {
        m_driverFiles.removeAll(Arrays.asList(driverFilesToRemove));
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((m_dBType == null) ? 0 : m_dBType.hashCode());
        result = prime * result + ((m_driverClassName == null) ? 0 : m_driverClassName.hashCode());
        result = prime * result + ((m_driverDefaultPort == null) ? 0 : m_driverDefaultPort.hashCode());
        result = prime * result + ((m_driverDescription == null) ? 0 : m_driverDescription.hashCode());
        result = prime * result + ((m_driverFiles == null) ? 0 : m_driverFiles.hashCode());
        result = prime * result + ((m_driverName == null) ? 0 : m_driverName.hashCode());
        result = prime * result + ((m_jdbcProperties == null) ? 0 : m_jdbcProperties.hashCode());
        result = prime * result + ((m_knimedbProperties == null) ? 0 : m_knimedbProperties.hashCode());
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
        SettableDriverLocator other = (SettableDriverLocator)obj;
        if (m_dBType == null) {
            if (other.m_dBType != null) {
                return false;
            }
        } else if (!m_dBType.equals(other.m_dBType)) {
            return false;
        }
        if (m_driverClassName == null) {
            if (other.m_driverClassName != null) {
                return false;
            }
        } else if (!m_driverClassName.equals(other.m_driverClassName)) {
            return false;
        }
        if (m_driverDefaultPort == null) {
            if (other.m_driverDefaultPort != null) {
                return false;
            }
        } else if (!m_driverDefaultPort.equals(other.m_driverDefaultPort)) {
            return false;
        }
        if (m_driverDescription == null) {
            if (other.m_driverDescription != null) {
                return false;
            }
        } else if (!m_driverDescription.equals(other.m_driverDescription)) {
            return false;
        }
        if (m_driverFiles == null) {
            if (other.m_driverFiles != null) {
                return false;
            }
        } else if (!m_driverFiles.equals(other.m_driverFiles)) {
            return false;
        }
        if (m_driverName == null) {
            if (other.m_driverName != null) {
                return false;
            }
        } else if (!m_driverName.equals(other.m_driverName)) {
            return false;
        }
        if (m_jdbcProperties == null) {
            if (other.m_jdbcProperties != null) {
                return false;
            }
        } else if (!m_jdbcProperties.equals(other.m_jdbcProperties)) {
            return false;
        }
        if (m_knimedbProperties == null) {
            if (other.m_knimedbProperties != null) {
                return false;
            }
        } else if (!m_knimedbProperties.equals(other.m_knimedbProperties)) {
            return false;
        }
        return true;
    }

}