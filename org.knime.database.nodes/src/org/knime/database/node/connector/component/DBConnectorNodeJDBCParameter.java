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
 *
 * History
 *   Mar 27, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.connector.component;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.Optional;

import org.apache.commons.io.FilenameUtils;
import org.knime.core.util.FileUtil;
import org.knime.core.webui.node.dialog.defaultdialog.internal.file.FileSelection;
import org.knime.core.webui.node.dialog.defaultdialog.util.updates.StateComputationFailureException;
import org.knime.database.DBType;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.node.connector.DBConnectorNodeSettingsUtils;
import org.knime.database.util.DerivableProperties;
import org.knime.database.util.DerivableProperties.ValueType;
import org.knime.filehandling.core.connections.FSConnection;
import org.knime.filehandling.core.connections.FSLocation;
import org.knime.filehandling.core.connections.FSPath;
import org.knime.filehandling.core.connections.location.FSPathProvider;
import org.knime.filehandling.core.connections.location.FSPathProviderFactory;
import org.knime.filehandling.core.connections.uriexport.URIExporter;
import org.knime.filehandling.core.connections.uriexport.URIExporterFactory;
import org.knime.filehandling.core.connections.uriexport.URIExporterIDs;
import org.knime.filehandling.core.connections.uriexport.noconfig.NoConfigURIExporterFactory;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.WidgetGroup;
import org.knime.node.parameters.persistence.Persistable;
import org.knime.node.parameters.updates.Effect;
import org.knime.node.parameters.updates.Effect.EffectType;
import org.knime.node.parameters.updates.EffectPredicate;
import org.knime.node.parameters.updates.EffectPredicateProvider;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.ValueReference;
import org.knime.node.parameters.widget.choices.Label;
import org.knime.node.parameters.widget.credentials.Credentials;
import org.knime.node.parameters.widget.credentials.PasswordWidget;
import org.knime.node.parameters.widget.credentials.UsernameWidget;

/**
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.6
 */
@SuppressWarnings("restriction")
public final class DBConnectorNodeJDBCParameter implements WidgetGroup, Persistable {

    /**
     * Creates the initial array of JDBC parameters.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    public abstract static class AbstractJDBCProvider implements StateProvider<DBConnectorNodeJDBCParameter[]> {

        protected abstract Optional<DBType> getDBType();

        protected abstract String getDriver();

        protected abstract boolean getUseLatestDriver();

        @Override
        public DBConnectorNodeJDBCParameter[] computeState(final NodeParametersInput context)
            throws StateComputationFailureException {
            Optional<DBDriverWrapper> driver;
            if (!getUseLatestDriver()) {
                driver = DBDriverRegistry.getInstance().getDriver(getDriver());
            } else {
                final var dbType = getDBType();
                driver = dbType.isPresent()
                    ? Optional.ofNullable(DBDriverRegistry.getInstance().getLatestDriver(dbType.get()))
                    : Optional.empty();
            }
            if (driver.isPresent()) {
                return DBConnectorNodeSettingsUtils.getDefaultJDBCParameters(driver.get());
            } else {
                return new DBConnectorNodeJDBCParameter[0];
            }
        }

    }

    /**
     * JDBC property type.
     *
     * @author Martin Sillye, TNG Technology Consulting GmbH
     */
    public enum PropertyType {
            /**
             * A string or number as a literal value.
             */
            @Label("String or number")
            STRING_OR_NUMBER, //
            /**
             * A username credential.
             */
            @Label("Username")
            USERNAME, //
            /**
             * A password credential.
             */
            @Label("Password")
            PASSWORD, //
            /**
             * File path.
             */
            @Label("File path")
            FILE_PATH, //
            /**
             * File path as URL.
             */
            @Label("File URL")
            FILE_URL
    }

    /**
     * Default constructor.
     */
    public DBConnectorNodeJDBCParameter() {

    }

    /**
     * Create a String or number parameter.
     *
     * @param propertyName
     * @param value
     */
    public DBConnectorNodeJDBCParameter(final String propertyName, final String value) {
        this(propertyName, value, PropertyType.STRING_OR_NUMBER);
    }

    /**
     * Create a parameter.
     *
     * @param propertyName
     * @param value
     * @param type
     */
    public DBConnectorNodeJDBCParameter(final String propertyName, final String value, final PropertyType type) {
        this.m_propertyName = propertyName;
        this.m_value = value;
        this.m_propertyType = type;
    }

    /**
     * Create a FileSelection.
     *
     * @param propertyName
     * @param value
     * @param type
     */
    public DBConnectorNodeJDBCParameter(final String propertyName, final FileSelection value, final PropertyType type) {
        this.m_propertyName = propertyName;
        this.m_file = value;
        this.m_propertyType = type;
    }

    @Widget(title = "Property name", description = "") //TODO descriptions
    String m_propertyName;

    @Widget(title = "Type", description = "") //TODO descriptions
    @ValueReference(TypeRef.class)
    PropertyType m_propertyType = PropertyType.STRING_OR_NUMBER;

    @Widget(title = "Value", description = "") //TODO descriptions
    @Effect(predicate = IsStringOrNumber.class, type = EffectType.SHOW)
    String m_value;

    @Widget(title = "Username", description = "") //TODO descriptions
    @Effect(predicate = IsUsername.class, type = EffectType.SHOW)
    @UsernameWidget
    Credentials m_username;

    @Widget(title = "Password", description = "") //TODO descriptions
    @Effect(predicate = IsPassword.class, type = EffectType.SHOW)
    @PasswordWidget
    Credentials m_password;

    @Widget(title = "File", description = "") //TODO descriptions
    @Effect(predicate = IsFile.class, type = EffectType.SHOW)
    FileSelection m_file = new FileSelection();

    interface TypeRef extends ParameterReference<PropertyType> {
    }

    abstract static class IsPropertyType implements EffectPredicateProvider {

        private final PropertyType[] m_types;

        IsPropertyType(final PropertyType... types) {
            this.m_types = types;
        }

        @Override
        public EffectPredicate init(final PredicateInitializer i) {
            return i.getEnum(TypeRef.class).isOneOf(m_types);
        }
    }

    static final class IsStringOrNumber extends IsPropertyType {
        IsStringOrNumber() {
            super(PropertyType.STRING_OR_NUMBER);
        }
    }

    static final class IsUsername extends IsPropertyType {
        IsUsername() {
            super(PropertyType.USERNAME);
        }
    }

    static final class IsPassword extends IsPropertyType {
        IsPassword() {
            super(PropertyType.PASSWORD);
        }
    }

    static final class IsFile extends IsPropertyType {
        IsFile() {
            super(PropertyType.FILE_PATH, PropertyType.FILE_URL);
        }
    }

    /**
     * @return the property name
     */
    public String getName() {
        return this.m_propertyName;
    }

    /**
     * @return the value
     */
    public String getValue() {
        try {
            return switch (this.m_propertyType) {
                case STRING_OR_NUMBER -> this.m_value;
                case USERNAME -> this.m_username.getUsername();
                case PASSWORD -> this.m_password.getPassword();
                case FILE_PATH, FILE_URL -> getFilePath();
            };
        } catch (IOException exception) {
            throw new IllegalStateException(exception.getMessage(), exception);
        }
    }

    /**
     * Taken from {@link DerivableProperties#deriveFile} and {@link DerivableProperties#deriveFSPath}.
     *
     * @return the file URI string of the selected file.
     */
    private String getFilePath() throws IOException {
        final FSLocation fsLocation = this.m_file.getFSLocation();
        try (FSPathProviderFactory factory = FSPathProviderFactory.newFactory(Optional.empty(), fsLocation);
                FSPathProvider provider = factory.create(fsLocation);
                FSConnection fsConnection = provider.getFSConnection();) {
            final FSPath path = provider.getPath();
            URIExporterFactory knimeUri = fsConnection.getURIExporterFactory(URIExporterIDs.LEGACY_KNIME_URL);
            if (knimeUri == null) {
                knimeUri = fsConnection.getURIExporterFactory(URIExporterIDs.KNIME_FILE);
            }
            if (knimeUri == null) {
                knimeUri = fsConnection.getURIExporterFactory(URIExporterIDs.DEFAULT);
            }
            if (knimeUri instanceof NoConfigURIExporterFactory) {
                final NoConfigURIExporterFactory exporterFactory = (NoConfigURIExporterFactory)knimeUri;
                final URIExporter exporter = exporterFactory.getExporter();
                final URI pathUri = exporter.toUri(path);
                final String file = deriveFile(pathUri.toString(),
                    this.m_propertyType == PropertyType.FILE_PATH ? ValueType.LOCAL_URL : ValueType.LOCAL_URL_AS_URL);
                return file;
            } else {
                throw new IOException("Unsupported file system: \"" + fsLocation.toString() + '"');
            }
        } catch (IllegalArgumentException ex) {
            //thrown in the FSPathProviderFactory for connected file systems
            throw new IOException("Connected file system not supported: \"" + fsLocation.toString() + '"');
        } catch (URISyntaxException ex) {
            throw new IOException(ex);
        }
    }

    private static String deriveFile(final String rawValue, final ValueType valueType) throws IOException {
        final URL fileUrl = new URL(rawValue);
        File file = FileUtil.getFileFromURL(fileUrl);
        if (file == null) {
            //this is a non-local file check if we can access it via REST
            try (InputStream in = FileUtil.openStreamWithTimeout(fileUrl)) {
                //download the file to local temporary directory to keep the original file name
                final String fileName = FilenameUtils.getName(fileUrl.getFile());
                //FileUtil takes care to recursively delete temp dir when workflow is closed
                final File tempDir = FileUtil.createTempDir("dbParam");
                file = new File(tempDir, fileName);
                try (FileOutputStream out = new FileOutputStream(file)) {
                    //copy the remote file into the temporary local file
                    FileUtil.copy(in, out);
                }
            } catch (Exception e) {
                throw new IOException("Problem resolving KNIME URL: " + rawValue + ". Error: " + e.getMessage(), e);
            }
        }
        final String value;
        if (ValueType.LOCAL_URL == valueType) {
            //return the file path
            value = file.getPath();
        } else { //LOCAL_URL_AS_URL
            //return file: url e.g. MySQL expects a URL for the clientCertificateKeyStoreUrl parameter
            value = file.toURI().toURL().toString();
        }
        return value;
    }
}
