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
package org.knime.database.connection;

import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.apache.commons.lang3.StringUtils.isNoneBlank;
import static org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType.CREDENTIALS;
import static org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType.KERBEROS;
import static org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType.NONE;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_USER_AND_PASSWORD_TO_URL;
import static org.knime.database.util.DerivableProperties.ValueType.DELEGATED_GSS_CREDENTIAL;
import static org.knime.database.util.DerivableProperties.ValueType.GSS_PRINCIPAL_NAME;
import static org.knime.database.util.DerivableProperties.ValueType.GSS_PRINCIPAL_NAME_WITHOUT_REALM;

import java.security.AccessController;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedList;
import java.util.Map.Entry;
import java.util.Properties;

import javax.security.auth.Subject;
import javax.security.auth.kerberos.KerberosPrincipal;

import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.node.workflow.CredentialsProvider;
import org.knime.database.VariableContext;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.kerberos.api.KerberosDelegationProvider;
import org.knime.kerberos.api.KerberosProvider;

/**
 * Database connection management controller, based on user authentication information defined by the authentication
 * type.
 *
 * @author Noemi Balassa
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class UserDBConnectionController extends UrlDBConnectionController {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(UserDBConnectionController.class);

    private static final String PROP_KEY_PASSWORD = "password";

    private static final String PROP_KEY_USER = "user";

    /**
     * The settings key of the host name.
     */
    private static final String KEY_HOST_NAME = "host";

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

    private final String m_hostName;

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
        m_hostName = internalSettings.getString(KEY_HOST_NAME, null);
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
    @Deprecated
    public UserDBConnectionController(final String jdbcUrl, final AuthenticationType authenticationType,
        final String user, final String password, final String credential,
        final CredentialsProvider credentialsProvider) {
        this(jdbcUrl, authenticationType, user, password, credential, credentialsProvider, null);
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
     * @param hostName host name. Can be <code>null</code> if unknown.
     * @throws NullPointerException if {@code jdbcUrl} or {@code authenticationType} is {@code null}.
     * @since 4.5
     */
    public UserDBConnectionController(final String jdbcUrl, final AuthenticationType authenticationType,
        final String user, final String password, final String credential,
        final CredentialsProvider credentialsProvider, final String hostName) {
        super(jdbcUrl);
        m_authenticationType = requireNonNull(authenticationType, "authenticationType");
        m_credential = credential;
        m_credentialsProvider = credentialsProvider;
        m_user = user;
        m_password = password;
        m_hostName = hostName;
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
        try {
            final String user = getUser();
            if (user != null) {
                description.append(", user=\"").append(user).append('"');
            }
        } catch (Exception ex) {
            LOGGER.warn("Getting user name from credentials failed when fetching connection information", ex);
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
            case PWD:
                settings.addPassword(KEY_DB_PASSWORD, ENCRYPTION_KEY, getPassword());
                break;
            default:
                break;
        }
        settings.addString(KEY_HOST_NAME, m_hostName);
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
            case PWD:
                buffer.append(", password=").append(getPassword() != null);
                break;
            case KERBEROS:
                //no additional information to show
            default:
                break;
        }
        return buffer;

    }

    @Override
    protected Connection connect(final AttributeValueRepository attributeValues, final Driver driver,
        final String jdbcURL, final Properties jdbcProperties, final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        if (KERBEROS == getAuthenticationType()) {
            return connectWithKerberos(attributeValues, driver, jdbcURL, jdbcProperties, monitor);
        }
        return super.connect(attributeValues, driver, jdbcURL, jdbcProperties, monitor);
    }

    /**
     * Uses the provided information to create a Kerberos authenticated database connection.
     *
     * @param attributeValues the configured {@linkplain Attribute attribute} {@linkplain AttributeValueRepository
     *            values}.
     * @param driver {@link Driver} to use
     * @param jdbcURL JDBC connection URL
     * @param jdbcProperties JDBC {@link Properties}
     * @param monitor {@link ExecutionMonitor} for progress and cancellation
     * @return the created {@link Connection}
     * @throws SQLException if the {@link Connection} can not be created
     * @throws CanceledExecutionException if the operation has been cancelled
     * @since 4.5
     */
    protected Connection connectWithKerberos(final AttributeValueRepository attributeValues, final Driver driver,
        final String jdbcURL, final Properties jdbcProperties, final ExecutionMonitor monitor)
        throws CanceledExecutionException, SQLException {
        //find any parameter that we need to replace with values that are only available in the Kerberos context
        final Collection<Entry<Object, Object>> principalNameEntries = new LinkedList<>();
        final Collection<Entry<Object, Object>> principalNameWithoutRealmEntries = new LinkedList<>();
        final Collection<Entry<Object, Object>> delegatedCredentialEntries = new LinkedList<>();
        for (Entry<Object, Object> entry : jdbcProperties.entrySet()) {
            if (GSS_PRINCIPAL_NAME == entry.getValue()) {
                principalNameEntries.add(entry);
                LOGGER.debug("Principal name placeholder found: " + entry.getKey());
            }
            if (GSS_PRINCIPAL_NAME_WITHOUT_REALM == entry.getValue()) {
                principalNameWithoutRealmEntries.add(entry);
                LOGGER.debug("Principal name without REALM placeholder found: " + entry.getKey());
            }
            if (DELEGATED_GSS_CREDENTIAL == entry.getValue()) {
                delegatedCredentialEntries.add(entry);
                LOGGER.debug("Credential name placeholder found: " + entry.getKey());
            }
        }

        try {
            final String serviceName =
                attributeValues.get(DBConnectionManagerAttributes.ATTRIBUTE_KERBEROS_CONSTRAINT_DELEGATION_SERVICE);
            if (isNoneBlank(serviceName)) {
                LOGGER.debug("Service name for Kerberos constraint delegation: " + serviceName);
                final String[] serviceHostnames = getHostNames(attributeValues);
                LOGGER.debug("Host names for Kerberos constraint delegation: " + ArrayUtils.toString(serviceHostnames));
                return KerberosDelegationProvider.doWithConstrainedDelegationBlocking(serviceName, serviceHostnames,
                    () -> {
                        replaceAnyPrincipalNameEntries(principalNameEntries);
                        replaceAnyPrincipalNameWithoutRealmEntries(principalNameWithoutRealmEntries);
                        if (notEmptyOrNull(delegatedCredentialEntries)) {
                            throw new IllegalStateException(
                                "Do not specify the Kerberos service name to use the delegated GSS credential.");
                        }
                        return super.connect(attributeValues, driver, jdbcURL, jdbcProperties, monitor);
                    }, monitor);
            }

            if (notEmptyOrNull(delegatedCredentialEntries)) {
                return KerberosDelegationProvider.doWithConstrainedDelegationBlocking((credential) -> {
                    replaceAnyPrincipalNameEntries(principalNameEntries);
                    replaceAnyPrincipalNameWithoutRealmEntries(principalNameWithoutRealmEntries);
                    for (Entry<Object, Object> entry : delegatedCredentialEntries) {
                        //Replace delegatedCredentialEntries with the credential when parameter is set
                        LOGGER.debug("Setting delegated GSS credential for parameter: " + entry.getKey());
                        entry.setValue(credential);
                    }
                    return super.connect(attributeValues, driver, jdbcURL, jdbcProperties, monitor);
                }, monitor);
            }

            return KerberosProvider.doWithKerberosAuthBlocking(() -> {
                replaceAnyPrincipalNameEntries(principalNameEntries);
                replaceAnyPrincipalNameWithoutRealmEntries(principalNameWithoutRealmEntries);
                return super.connect(attributeValues, driver, jdbcURL, jdbcProperties, monitor);
            }, monitor);

        } catch (CanceledExecutionException | SQLException e) {
            throw e;
        } catch (Exception e) {
            final String message = ExceptionUtils.getRootCauseMessage(e);
            final String msg;
            if (isNoneBlank(message)) {
                msg = message;
            } else {
                msg = "Kerberos authentication failed. See log file for more details.";
            }
            throw new SQLException(msg, e);
        }
    }

    private static <T extends Collection<?>> boolean notEmptyOrNull(final T collection) {
        return collection != null && !collection.isEmpty();
    }

    private static void replaceAnyPrincipalNameEntries(final Collection<Entry<Object, Object>> principalNameEntries) {
        if (notEmptyOrNull(principalNameEntries)) {
            final KerberosPrincipal principal = Subject.getSubject(AccessController.getContext()) //
                .getPrincipals(KerberosPrincipal.class).iterator().next();
            final String principalName = principal.getName();
            LOGGER.debug("GSS principal name: " + principalName);
            for (Entry<Object, Object> entry : principalNameEntries) {
                entry.setValue(principalName);
                LOGGER.debug("Setting GSS principal name for parameter: " + entry.getKey());
            }
        }
    }

    private static void
        replaceAnyPrincipalNameWithoutRealmEntries(final Collection<Entry<Object, Object>> principalNameEntries) {
        if (notEmptyOrNull(principalNameEntries)) {
            final KerberosPrincipal principal = Subject.getSubject(AccessController.getContext()) //
                .getPrincipals(KerberosPrincipal.class).iterator().next();
            final String principalName = principal.getName();
            final String realm = principal.getRealm();
            //we subtract one more to also remove the domain separator which is usually '@'
            final String name = principalName.substring(0, principalName.lastIndexOf(realm) - 1);
            LOGGER.debug("GSS principal name without REALM: " + name);
            for (Entry<Object, Object> entry : principalNameEntries) {
                entry.setValue(name);
                LOGGER.debug("Setting GSS principal name without REALM for parameter: " + entry.getKey());
            }
        }
    }

    /**
     * Returns the hostnames if possible.
     *
     * @param attributeValues the configured {@linkplain Attribute attribute} {@linkplain AttributeValueRepository
     *            values}.
     * @return the hostnames of throws an exception if it can not be obtained
     * @throws IllegalArgumentException if hostnames can not be obtained
     */
    private String[] getHostNames(final AttributeValueRepository attributeValues) throws IllegalArgumentException {
        final String hostNames =
                attributeValues.get(DBConnectionManagerAttributes.ATTRIBUTE_KERBEROS_CONSTRAINT_DELEGATION_HOSTNAMES);
        if (StringUtils.isNotBlank(hostNames)) {
            LOGGER.debug("Hostnames attribute: " + hostNames);
            return  Arrays.stream(hostNames.split(",")).map(String::trim).toArray(String[]::new);
        }
        if (StringUtils.isNotBlank(m_hostName)) {
            return new String[] {m_hostName};
        }
        return new String[] {extractedHostName(attributeValues, getJdbcUrl())};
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
     * @since 5.1
     */
    protected String getPassword() {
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
