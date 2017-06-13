/*
 * ------------------------------------------------------------------------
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
 *   Jun 6, 2017 (oole): created
 */
package org.knime.database.connectors.athena;

import org.knime.base.node.io.database.connection.util.DefaultDatabaseConnectionSettings;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.config.Config;
import org.knime.core.node.config.ConfigRO;
import org.knime.core.node.config.ConfigWO;
import org.knime.core.node.workflow.CredentialsProvider;
import org.knime.database.connectors.athena.utility.AthenaUtility;

/**
 *  Settings for the Amazon Athena connector node.
 *
 * @author Ole Ostergaard, KNIME.com
 */
public class AthenaConnectorSettings extends DefaultDatabaseConnectionSettings {


    private static final String CFG_KEY = "athena-connection";

    private final static String CFG_S3STAGING = "s3_staging_dir";
    private String m_s3StagingDir = "s3://";

    private static final String CFG_PARAMETER = "parameter";
    private String m_parameter = "";

    AthenaConnectorSettings() {
        setPort(443);
        setRetrieveMetadataInConfigure(true);
        setDatabaseIdentifier(AthenaUtility.DATABASE_IDENTIFIER);
        setAllowSpacesInColumnNames(false);
        setHost("athena.us-east-1.amazonaws.com");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void saveConnection(final ConfigWO settings) {
        super.saveConnection(settings);
        final Config config = settings.addConfig(CFG_KEY);
        config.addString(CFG_PARAMETER, m_parameter);
        config.addString(CFG_S3STAGING, m_s3StagingDir);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void validateConnection(final ConfigRO settings, final CredentialsProvider cp)
        throws InvalidSettingsException {
        super.validateConnection(settings, cp);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean loadValidatedConnection(final ConfigRO settings, final CredentialsProvider cp)
        throws InvalidSettingsException {
        boolean b = super.loadValidatedConnection(settings, cp);
        setRowIdsStartWithZero(true);
        final Config config = settings.getConfig(CFG_KEY);
        m_parameter = config.getString(CFG_PARAMETER);
        m_s3StagingDir = config.getString(CFG_S3STAGING);
        return b;
    }


    /**
     * Get configured the s3 staging directory
     *
     * @return The String for the staging directory
     */
    public String getStagingDir() {
        return m_s3StagingDir;
    }


    /**
     * Configure the given s3 staging directory.
     *
     * @param selectedString The Staging directory
     */
    public void setStagingDir(final String selectedString) {
        m_s3StagingDir = selectedString;
    }

    /**
     * Returns the additional parameter or an empty string.
     *
     * @return the additional parameter or an empty string
     */
    public String getParameter() {
        return m_parameter;
    }

    /**
     * Sets the additional parameter in the SettingsModel
     *
     * @param parameter
     */
    public void setParameter(final String parameter) {
        m_parameter = parameter;
    }
}
