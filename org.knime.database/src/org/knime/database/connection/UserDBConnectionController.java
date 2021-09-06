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
package org.knime.database.connection;

import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType.CREDENTIALS;
import static org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType.KERBEROS;
import static org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType.NONE;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_USER_AND_PASSWORD_TO_URL;
import static org.knime.database.util.DerivableProperties.ValueType.DELEGATED_GSS_CREDENTIAL;

import java.sql.Connection;
import java.sql.Driver;
import java.sql.SQLException;
import java.util.Map.Entry;
import java.util.Properties;

import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.node.workflow.CredentialsProvider;
import org.knime.database.VariableContext;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.kerberos.api.KerberosDelegationProvider;

/**
 * Database connection management controller, based on user authentication information defined by the authentication
 * type.
 *
 * @author Noemi Balassa
 */
public class UserDBConnectionController extends UrlDBConnectionController {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(UserDBConnectionController.class);

    private static final String PROP_KEY_PASSWORD = "password";

    private static final String PROP_KEY_USER = "user";

    /**
     * The key used for password encryption.
     */
    protected static final String ENCRYPTION_KEY = "c-rH4Tkyk";

    /**
     * The settings key of the authentication type.
     */
    private static final String KEY_AUTHENTICATION_TYPE = "authenticationType";

    /**
     * The settings key of the credential variable identifier.
     */
    private static final String KEY_CREDENTIALS = "credentials";

    /**
     * The settings key of the database user password.
     */
    protected static final String KEY_DB_PASSWORD = "dbPassword";

    /**
     * The settings key of the database user name.
     */
    protected static final String KEY_DB_USER = "dbUser";

    private final AuthenticationType m_authenticationType;

    private final String m_credential;

    private final CredentialsProvider m_credentialsProvider;

    private final String m_password;

    private final String m_user;

    /**
     * Constructs a {@link UserDBConnectionController} object.
     *
     * @param internalSettings the internal settings to load from.
     * @param credentialsProvider the {@link CredentialsProvider} object for accessing the credential variables of the
     *            workflow.
     * @throws InvalidSettingsException if the settings are not valid.
     */
    public UserDBConnectionController(final NodeSettingsRO internalSettings,
        final CredentialsProvider credentialsProvider) throws InvalidSettingsException {
        // Backward compatible with the preview version. Nested settings for the controller would be better.
        super(internalSettings);
        try {
            m_authenticationType = AuthenticationType.valueOf(internalSettings.getString(KEY_AUTHENTICATION_TYPE));
        } catch (final IllegalArgumentException argumentException) {
            throw new InvalidSettingsException(argumentException.getMessage(), argumentException);
        }
        m_credential = internalSettings.getString(KEY_CREDENTIALS, null);
        m_credentialsProvider = credentialsProvider;
        m_user = internalSettings.getString(KEY_DB_USER, null);
        m_password = internalSettings.getPassword(KEY_DB_PASSWORD, ENCRYPTION_KEY, null);
    }

    /**
     * Constructs a {@link UserDBConnectionController} object.
     *
     * @param jdbcUrl the database connection URL as a {@link String}.
     * @param authenticationType the {@linkplain AuthenticationType authentication type}.
     * @param user the optional name of the database user.
     * @param password the optional password of the database user.
     * @param credential the optional identifier of the user credential variables.
     * @param credentialsProvider the {@link CredentialsProvider} object for accessing the credential variables of the
     *            workflow.
     * @throws NullPointerException if {@code jdbcUrl} or {@code authenticationType} is {@code null}.
     */
    public UserDBConnectionController(final String jdbcUrl, final AuthenticationType authenticationType,
        final String user, final String password, final String credential,
        final CredentialsProvider credentialsProvider) {
        super(jdbcUrl);
        m_authenticationType = requireNonNull(authenticationType, "authenticationType");
        m_credential = credential;
        m_credentialsProvider = credentialsProvider;
        m_user = user;
        m_password = password;
    }

    /**
     * Gets the authentication type.
     *
     * @return a {@link AuthenticationType} constant.
     */
    public AuthenticationType getAuthenticationType() {
        return m_authenticationType;
    }

    @Override
    public String getConnectionDescription() {
        final StringBuilder description = new StringBuilder("URL=\"").append(getJdbcUrl()).append('"');
        final String user = getUser();
        if (user != null) {
            description.append(", user=\"").append(user).append('"');
        }
        return description.toString();
    }

    /**
     * Gets the optional identifier of the user credential variables.
     *
     * @return the credential name string or {@code null}.
     */
    public String getCredential() {
        return m_credential;
    }

    @Override
    public void saveInternalsTo(final NodeSettingsWO settings) {
        // Backward compatible with the preview version. Nested settings for the controller would be better.
        settings.addString(KEY_DB_URL, getJdbcUrl());
        final AuthenticationType authenticationType = m_authenticationType;
        settings.addString(KEY_AUTHENTICATION_TYPE, authenticationType.name());
        switch (authenticationType) {
            case CREDENTIALS:
                settings.addString(KEY_CREDENTIALS, m_credential);
                break;
            case USER:
                settings.addString(KEY_DB_USER, getUser());
                break;
            case USER_PWD:
                settings.addString(KEY_DB_USER, getUser());
                settings.addPassword(KEY_DB_PASSWORD, ENCRYPTION_KEY, getPassword());
                break;
            default:
                break;
        }
    }

    @Override
    protected StringBuilder appendToStringRepresentation(final StringBuilder buffer) {
        buffer.append(", authenticationType=").append(getAuthenticationType());
        switch (getAuthenticationType()) {
            case CREDENTIALS:
                buffer.append(", credential=").append(getCredential());
                break;
            case USER:
                buffer.append(", user=").append(getUser());
                break;
            case USER_PWD:
                buffer.append(", user=").append(getUser()) // Forced line break.
                    .append(", password=").append(getPassword() != null);
                break;
            case KERBEROS:
                //no additional information to show
            default:
                break;
        }
        return buffer;

    }

    @Override
    protected Connection connect(final Driver driver, final String jdbcURL, final Properties jdbcProperties,
        final ExecutionMonitor monitor) throws CanceledExecutionException, SQLException {
        if (KERBEROS == getAuthenticationType()) {
            try {
                return KerberosDelegationProvider.doWithConstrainedDelegationBlocking(
                    (credential) -> {
                        //check if the properties contain the DELEGATED_GSS_CREDENTIAL placeholder...
                        for (Entry<Object, Object> entry : jdbcProperties.entrySet()) {
                            //... and replace it with the real credential if available (e.g. running in server mode)...
                            if (DELEGATED_GSS_CREDENTIAL == entry.getValue()) {
                                if (credential != null) {
                                    LOGGER.debug("Setting DELEGATED_GSS_CREDENTIAL for parameter: " + entry.getKey());
                                    entry.setValue(credential);
                                } else {
                                    //.. or throw an exception if running in client mode.
                                    throw new IllegalStateException(
                                        "Delegated GSS credential only available when executing on KNIME Server");
                                }
                            }
                        }
                        return super.connect(driver, jdbcURL, jdbcProperties, monitor);
                    }, monitor);
            } catch (CanceledExecutionException | SQLException e) {
                throw e;
            } catch (Exception e) {
                throw new SQLException(e.getMessage(), e);
            }
        }
        return super.connect(driver, jdbcURL, jdbcProperties, monitor);
    }

    @Override
    protected Properties getNonURLProperties(final AttributeValueRepository attributeValues) {
        final Properties noneURLProperties = super.getNonURLProperties(attributeValues);
        if (!attributeValues.get(ATTRIBUTE_APPEND_JDBC_USER_AND_PASSWORD_TO_URL)) {
            //pass in the user name and password via the properties instead of appending them to the URL
            LOGGER.debug("Pass in user name and password via properties");
            addCredentials(noneURLProperties);
        }
        return noneURLProperties;
    }

    /**
     * {@inheritDoc}
     * <p>
     * This implementation of the method adds (or replaces) the {@code "user"} and {@code "password"} properties with
     * their non-{@code null} user name and password values. If the user name or password evaluates to {@code null}
     * based on the authentication type, login credentials, and credential provider this controller has been created
     * with, then the corresponding property keeps its derived value.
     * </p>
     */
    @Override
    protected Properties prepareJdbcProperties(final AttributeValueRepository attributeValues,
        final VariableContext variableContext, final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        final Properties jdbcProperties =
            getDerivableJdbcProperties(attributeValues).getDerivedProperties(variableContext);
        if (!attributeValues.get(ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL)
            || attributeValues.get(ATTRIBUTE_APPEND_JDBC_USER_AND_PASSWORD_TO_URL)) {
            //add the user name and password only to the properties file if we either do not append the parameters
            //at all to the JDBC url or the user name and password should be explicitly appended to it
            addCredentials(jdbcProperties);
        }
        monitor.checkCanceled();
        return jdbcProperties;
    }

    private void addCredentials(final Properties properties) {
        if (NONE == getAuthenticationType() || KERBEROS == getAuthenticationType()) {
            return;
        }
        final String user = getUser();
        if (user != null) {
            properties.setProperty(PROP_KEY_USER, user);
        }
        final String password = getPassword();
        if (password != null) {
            properties.setProperty(PROP_KEY_PASSWORD, password);
        }
    }

    /**
     * Gets the optional database user password.
     *
     * @return the password string or {@code null}.
     */
    private String getPassword() {
        if (hasCredentials()) {
            final String credential = getCredential();
            return isBlank(credential) ? null : m_credentialsProvider.get(credential).getPassword();
        }
        return m_password;
    }

    /**
     * Gets the optional database user name.
     *
     * @return the user name string or {@code null}.
     * @since 4.3
     */
    public String getUser() {
        if (hasCredentials()) {
            final String credential = getCredential();
            return isBlank(credential) ? null : m_credentialsProvider.get(credential).getLogin();
        }
        return m_user;
    }

    private boolean hasCredentials() {
        return m_authenticationType == CREDENTIALS && m_credentialsProvider != null;
    }

}
