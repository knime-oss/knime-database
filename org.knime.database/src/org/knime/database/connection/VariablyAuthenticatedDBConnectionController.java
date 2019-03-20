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

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.node.workflow.CredentialsProvider;

/**
 * Database connection management controller, based on basic authentication information or credential variables.
 *
 * @author Noemi Balassa
 */
public class VariablyAuthenticatedDBConnectionController extends BasicDBConnectionController {

    /**
     * The settings key of the authentication type.
     */
    private static final String KEY_AUTHENTICATION_TYPE = "authenticationType";

    /**
     * The settings key of the credential variable identifier.
     */
    private static final String KEY_CREDENTIALS = "credentials";

    private final AuthenticationType m_authenticationType;

    private final String m_credential;

    private final CredentialsProvider m_credentialsProvider;

    /**
     * Constructs a {@link VariablyAuthenticatedDBConnectionController} object.
     *
     * @param internalSettings the internal settings to load from.
     * @param credentialsProvider the {@link CredentialsProvider} object for accessing the credential variables of the
     *            workflow.
     * @throws InvalidSettingsException if the settings are not valid.
     * @throws NullPointerException if {@code internalSettings} or the JDBC URL in {@code internalSettings} is
     *             {@code null}.
     */
    public VariablyAuthenticatedDBConnectionController(final NodeSettingsRO internalSettings,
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
    }

    /**
     * Constructs a {@link VariablyAuthenticatedDBConnectionController} object.
     *
     * @param jdbcUrl the database connection URL as a {@link String}.
     * @param user the name of the database user.
     * @param password the password of the database user.
     * @param authenticationType the {@linkplain AuthenticationType authentication type}.
     * @param credential the optional identifier of the user credential variables.
     * @param credentialsProvider the {@link CredentialsProvider} object for accessing the credential variables of the
     *            workflow.
     * @throws NullPointerException if {@code jdbcUrl} or {@code authenticationType} is {@code null}.
     */
    public VariablyAuthenticatedDBConnectionController(final String jdbcUrl, final String user, final String password,
        final AuthenticationType authenticationType, final String credential,
        final CredentialsProvider credentialsProvider) {
        super(jdbcUrl, user, password);
        m_authenticationType = requireNonNull(authenticationType, "authenticationType");
        m_credential = credential;
        m_credentialsProvider = credentialsProvider;
    }

    /**
     * Gets the authentication type.
     *
     * @return a {@link AuthenticationType} constant.
     */
    public AuthenticationType getAuthenticationType() {
        return m_authenticationType;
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
    public String getPassword() {
        if (hasCredentials()) {
            final String credential = getCredential();
            return isBlank(credential) ? null : m_credentialsProvider.get(credential).getPassword();
        }
        return super.getPassword();
    }

    @Override
    public String getUser() {
        if (hasCredentials()) {
            final String credential = getCredential();
            return isBlank(credential) ? null : m_credentialsProvider.get(credential).getLogin();
        }
        return super.getUser();
    }

    @Override
    public void saveInternalsTo(final NodeSettingsWO settings) {
        // Backward compatible with the preview version. Nested settings for the controller would be better.
        settings.addString(KEY_DB_URL, getJdbcUrl());
        final AuthenticationType authenticationType = m_authenticationType;
        settings.addString(KEY_AUTHENTICATION_TYPE, authenticationType.name());
        if (authenticationType == AuthenticationType.CREDENTIALS) {
            settings.addString(KEY_CREDENTIALS, m_credential);
        } else {
            settings.addString(KEY_DB_USER, getUser());
            settings.addPassword(KEY_DB_PASSWORD, ENCRYPTION_KEY, getPassword());
        }
    }

    @Override
    protected StringBuilder appendToStringRepresentation(final StringBuilder buffer) {
        return buffer // Forced line break.
            .append(", authenticationType=").append(getAuthenticationType()) // Forced line break.
            .append(", credential=").append(getCredential());
    }

    private boolean hasCredentials() {
        return m_authenticationType == AuthenticationType.CREDENTIALS && m_credentialsProvider != null;
    }

}
