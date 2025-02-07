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

package org.knime.database.util;

import static java.util.Collections.emptySet;
import static java.util.Collections.unmodifiableSet;
import static java.util.Locale.ENGLISH;
import static java.util.Objects.requireNonNull;
import static org.knime.database.util.DerivableProperties.ValueType.DELEGATED_GSS_CREDENTIAL;
import static org.knime.database.util.DerivableProperties.ValueType.GSS_PRINCIPAL_NAME;
import static org.knime.database.util.DerivableProperties.ValueType.GSS_PRINCIPAL_NAME_WITHOUT_REALM;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.Serializable;
import java.io.Writer;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;

import org.apache.commons.io.FilenameUtils;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.node.workflow.ICredentials;
import org.knime.core.node.workflow.VariableType;
import org.knime.core.util.ContextProperties;
import org.knime.core.util.FileUtil;
import org.knime.database.VariableContext;
import org.knime.filehandling.core.connections.FSConnection;
import org.knime.filehandling.core.connections.FSLocation;
import org.knime.filehandling.core.connections.FSPath;
import org.knime.filehandling.core.connections.location.FSPathProvider;
import org.knime.filehandling.core.connections.location.FSPathProviderFactory;
import org.knime.filehandling.core.connections.uriexport.URIExporter;
import org.knime.filehandling.core.connections.uriexport.URIExporterFactory;
import org.knime.filehandling.core.connections.uriexport.URIExporterIDs;
import org.knime.filehandling.core.connections.uriexport.noconfig.NoConfigURIExporterFactory;
import org.knime.filehandling.core.data.location.variable.FSLocationVariableType;

/**
 * A set of properties that may have derivable values. The persistent set of properties must be acquired by deriving the
 * values first.
 *
 * @author Noemi Balassa
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class DerivableProperties implements Serializable {

    /**
     * A derivable property value.
     *
     * @author Noemi Balassa
     */
    public static final class Value implements Serializable {

        private static final long serialVersionUID = -3061737023984539166L;

        private final ValueType m_type;

        private final String m_value;

        /**
         * Constructs a {@link Value} object.
         *
         * @param type the type of the property value.
         * @param value the raw property value.
         */
        Value(final ValueType type, final String value) {
            m_type = requireNonNull(type, "type");
            m_value = requireNonNull(value, "value");
        }

        @Override
        public boolean equals(final Object obj) {
            if (this == obj) {
                return true;
            }
            if (obj instanceof Value) {
                final Value other = (Value)obj;
                return m_type.equals(other.m_type) && m_value.equals(other.m_value);
            }
            return false;
        }

        /**
         * Gets the type of this property value.
         *
         * @return a {@link ValueType} constant.
         */
        public ValueType getType() {
            return m_type;
        }

        /**
         * Gets the raw property value.
         *
         * @return a non-{@code null} {@link String} value.
         */
        public String getValue() {
            return m_value;
        }

        @Override
        public int hashCode() {
            return Objects.hash(m_type, m_value);
        }

        @Override
        public String toString() {
            return '"' + m_value + "\" (" + m_type + ')';
        }

    }

    /**
     * The type of a property value. Except for {@link #LITERAL}, the types mean the value is derived and requires
     * resolution to obtain the a literal value.
     *
     * @author Noemi Balassa
     */
    public enum ValueType {

            /**
             * Represents the value of a workflow context related property.
             */
            CONTEXT_PROPERTY(true),

            /**
             * The login name from a credentials object.
             */
            CREDENTIALS_LOGIN(true),

            /**
             * The password from a credentials object.
             */
            CREDENTIALS_PASSWORD(true),

            /**
             * Represents the value of a workflow variable.
             */
            FLOW_VARIABLE(true),

            /**
             * The value represents itself.
             */
            LITERAL(false),

            /**
             * Represents a 'knime' URL or local path. If the KNIME URL is not local, the corresponding file is
             * downloaded and the path of the local temporary file is returned as local path.
             */
            LOCAL_URL(false),

            /**
             * Represents a 'knime' URL or local path. If the KNIME URL is not local, the corresponding file is
             * downloaded and the path of the local temporary file is returned as "file:" URL.
             */
            LOCAL_URL_AS_URL(false),

            /**
             * Represents a 'knime' or local path FSPATH variable. If the path not local, the corresponding file is
             * downloaded and the path of the local temporary file is returned as local path.
             * @since 5.3
             */
            FSPATH(true),

            /**
             * Represents a 'knime' or local path FSPATH variable. If the path not local, the corresponding file is
             * downloaded and the path of the local temporary file is returned as local path.
             * @since 5.3
             */
            FSPATH_AS_URL(true),

            /**
             * Represents the delegated GSS credential which is available for Kerberos authentication when executing
             * on the KNIME Server.
             * @since 4.5
             */
            DELEGATED_GSS_CREDENTIAL(false),

            /**
             * Represents the GSS principal name which is only available for Kerberos authentication.
             * @since 4.5
             */
            GSS_PRINCIPAL_NAME(false),

            /**
             * Represents the GSS principal name without the REALM which is only available for Kerberos authentication.
             * @since 4.7
             */
            GSS_PRINCIPAL_NAME_WITHOUT_REALM(false);

        private final boolean m_restricted;

        /**
         * Constructs a {@link ValueType} object.
         *
         * @param restricted the indicator of whether the possible values of properties of the value type are restricted
         *            or any string input is allowed.
         */
        ValueType(final boolean restricted) {
            m_restricted = restricted;
        }

        /**
         * Gets whether the possible values of properties of this value type are restricted or any string input is
         * allowed.
         *
         * @return {@code true} iff there is a limited set of available values for properties of this value type.
         */
        public boolean isRestricted() {
            return m_restricted;
        }

    }

    /**
     * Named {@code boolean} constant that indicates to validate values whose derivation requires external resources.
     */
    private static final boolean INCLUDING_EXTERNAL_RESOURCES = true;
    /**
     * Named {@code boolean} constant that indicates to validate values only but not download any files.
     */
    private static final boolean VALIDATE_ONLY = true;

    private static final long serialVersionUID = -9010348352904712117L;


    private final DerivableProperties m_defaults;

    private final Map<String, Value> m_map = new HashMap<>();

    /**
     * Constructs a {@link DerivableProperties}.
     */
    public DerivableProperties() {
        this(null, null);
    }

    /**
     * Constructs a {@link DerivableProperties}.
     *
     * @param defaults the default {@link DerivableProperties} object in which to search for keys that are not found in
     *            the new instance.
     */
    public DerivableProperties(final DerivableProperties defaults) {
        this(null, defaults);
    }

    /**
     * Constructs a {@link DerivableProperties}.
     *
     * @param properties the set of properties having literal values to add.
     */
    public DerivableProperties(final Properties properties) {
        this(properties, null);
    }

    /**
     * Constructs a {@link DerivableProperties}.
     *
     * @param properties the set of properties having literal values to add.
     * @param defaults the default {@link DerivableProperties} object in which to search for keys that are not found in
     *            the new instance.
     */
    public DerivableProperties(final Properties properties, final DerivableProperties defaults) {
        this.m_defaults = defaults;
        if (properties != null) {
            properties.stringPropertyNames().forEach(key -> m_map.put(requireNonNull(key),
                new Value(ValueType.LITERAL, requireNonNull(properties.getProperty(key)))));
        }
    }

    /**
     * Returns {@code true} if this map contains a mapping for the specified key.
     *
     * @param key the key whose presence is to be tested.
     * @return {@code true} if this map contains a mapping for {@code key}.
     */
    public boolean containsKey(final String key) {
        return m_map.containsKey(key) || m_defaults != null && m_defaults.containsKey(key);
    }

    /**
     * Creates a {@link DerivableProperties} with all the properties of this instance and its defaults.
     *
     * @return a {@link DerivableProperties} object.
     */
    public DerivableProperties copy() {
        final DerivableProperties result = new DerivableProperties();
        copyTo(result);
        return result;
    }

    /**
     * Creates a {@link DerivableProperties} with all the properties of this instance and its defaults.
     *
     * @param defaults the default {@link DerivableProperties} object in which to search for keys that are not found in
     *            the instance being created.
     * @return a {@link DerivableProperties} object.
     */
    public DerivableProperties copy(final DerivableProperties defaults) {
        final DerivableProperties result = new DerivableProperties(defaults);
        copyTo(result);
        return result;
    }

    /**
     * Returns a {@link Set} view of the mappings contained in this map. The set is backed by the map, so changes to the
     * map are reflected in the set, and vice-versa.
     *
     * @return a set view of the mappings contained in this map.
     */
    public Set<Map.Entry<String, Value>> entrySet() {
        return m_map.entrySet();
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        final DerivableProperties other = (DerivableProperties)obj;
        return Objects.equals(m_defaults, other.m_defaults) && m_map.equals(other.m_map);
    }

    /**
     * Gets the value type and raw value of the property with the specified key.
     *
     * @param key the property key to look for.
     * @return a {@link Value} object, or {@code null} if the property is not found.
     */
    public Value getDerivableProperty(final String key) {
        final Value derivablePropertyValue = m_map.get(key);
        return derivablePropertyValue == null && m_defaults != null ? m_defaults.getDerivableProperty(key)
            : derivablePropertyValue;
    }

    /**
     * Gets a persistent set of the literal and derived properties from this set.
     *
     * @param variableContext the provider of the currently available variables.
     * @return a {@link Properties} object.
     * @throws NullPointerException if {@code variableContext} is {@code null}.
     */
    public Properties getDerivedProperties(final VariableContext variableContext) {
        final Properties properties = new Properties();
        properties.putAll(getDerivedProperties(variableContext, INCLUDING_EXTERNAL_RESOURCES, !VALIDATE_ONLY));
        return properties;
    }

    /**
     * Gets a set that contains the current keys of this derivable property set. The key set is <strong>not</strong>
     * backed by this property set, thus changes are not reflected in the returned set.
     *
     * @return an unmodifiable {@linkplain Set set} of {@link String} objects.
     */
    public Set<String> getKeySet() {
        final Set<String> keys = new HashSet<>();
        addKeys(keys);
        return keys.isEmpty() ? emptySet() : unmodifiableSet(keys);
    }

    /**
     * Gets a set that contains the current keys, converted to lower case using the {@linkplain Locale#ENGLISH English
     * locale}, of this derivable property set. The key set is <strong>not</strong> backed by this property set, thus
     * changes are not reflected in the returned set.
     *
     * @return an unmodifiable {@linkplain Set set} of {@link String} objects.
     */
    public Set<String> getLowerCaseKeySet() {
        return getLowerCaseKeySet(ENGLISH);
    }

    /**
     * Gets a set that contains the current keys, converted to lower case using the specified locale, of this derivable
     * property set. The key set is <strong>not</strong> backed by this property set, thus changes are not reflected in
     * the returned set.
     *
     * @param locale the {@link Locale} object whose case transformation rules to use.
     * @return an unmodifiable {@linkplain Set set} of {@link String} objects.
     * @throws NullPointerException when {@code locale} is {@code null}.
     */
    public Set<String> getLowerCaseKeySet(final Locale locale) {
        requireNonNull(locale, "locale");
        final Set<String> keys = new HashSet<>();
        addKeys(keys);
        if (keys.isEmpty()) {
            return emptySet();
        }
        final Set<String> lowerCaseKeys = new HashSet<>(keys.size());
        keys.forEach(key -> lowerCaseKeys.add(key.toLowerCase(locale)));
        return unmodifiableSet(lowerCaseKeys);
    }

    @Override
    public int hashCode() {
        return Objects.hash(m_defaults, m_map);
    }

    /**
     * Reads a derivable property set from a character stream.
     *
     * @param reader the input character stream.
     * @throws IOException if an error occurred reading from the character stream.
     * @see Properties#load(Reader)
     */
    public void load(final Reader reader) throws IOException {
        final Properties properties = new Properties();
        properties.load(reader);
        for (final Map.Entry<Object, Object> entry : properties.entrySet()) {
            final Object keyObject = entry.getKey();
            if (!(keyObject instanceof String)) {
                continue;
            }
            final Object valueObject = entry.getValue();
            if (!(valueObject instanceof String)) {
                continue;
            }
            final String key = (String)keyObject;
            final int index = key.lastIndexOf('(');
            if (index == -1) {
                continue;
            }
            final int keyLength = key.length();
            final int valueTypeIndex = index + 1;
            if (valueTypeIndex == keyLength) {
                continue;
            }
            final String valueTypeName = key.substring(valueTypeIndex, keyLength - 1);
            final ValueType type;
            try {
                type = ValueType.valueOf(valueTypeName);
            } catch (final IllegalArgumentException exception) {
                continue;
            }
            m_map.put(key.substring(0, index), new Value(type, (String)valueObject));
        }
    }

    /**
     * Maps the key to the derivable value defined by the value type and raw value.
     *
     * @param key the key to be placed into this property set.
     * @param type the derivable type corresponding to {@code key}.
     * @param value the value corresponding to {@code key}.
     * @return the previous value of the specified key in this property set, or {@code null} if it did not have one.
     */
    public Value setDerivableProperty(final String key, final ValueType type, final String value) {
        return m_map.put(requireNonNull(key, "key"), new Value(type, value));
    }

    /**
     * Gets the number of keys.
     *
     * @return the number of property keys.
     */
    public int size() {
        return m_map.size();
    }

    /**
     * Writes this derivable property set to a character stream.
     *
     * @param writer the output character stream.
     * @throws IOException if an error occurred writing to the character stream.
     * @see Properties#store(Writer, String)
     */
    public void store(final Writer writer) throws IOException {
        final Properties properties = new Properties();
        m_map.forEach((key, value) -> properties.setProperty(key + '(' + value.getType() + ')', value.getValue()));
        properties.store(writer, null);
    }

    @Override
    public String toString() {
        return "DerivableProperties(map=" + m_map + ", defaults=" + m_defaults + ')';
    }

    /**
     * Validates the properties in this set without access to external resources. This is an incomplete version of
     * {@link #validate(VariableContext)}.
     *
     * @throws IllegalStateException if any of the tested values cannot be derived.
     */
    public void validateWithoutExternalResources() {
        getDerivedProperties(null, !INCLUDING_EXTERNAL_RESOURCES, VALIDATE_ONLY);
    }

    /**
     * Validates the properties in this set.
     *
     * @param variableContext the provider of the currently available variables.
     * @throws IllegalStateException if any of the tested values cannot be derived.
     * @throws NullPointerException if {@code variableContext} is {@code null}.
     */
    public void validate(final VariableContext variableContext) {
        getDerivedProperties(variableContext, INCLUDING_EXTERNAL_RESOURCES, VALIDATE_ONLY);
    }

    private void addKeys(final Collection<String> keys) {
        keys.addAll(m_map.keySet());
        final DerivableProperties defaults = m_defaults;
        if (defaults != null) {
            defaults.addKeys(keys);
        }
    }

    private void copyTo(final DerivableProperties derivableProperties) {
        if (m_defaults != null) {
            m_defaults.copyTo(derivableProperties);
        }
        derivableProperties.m_map.putAll(m_map);
    }

    private Map<String, Object> getDerivedProperties(final VariableContext variableContext,
        final boolean includingExternalResources, final boolean validateOnly) {
        if (includingExternalResources) {
            requireNonNull(variableContext, "variableContext");
        }
        final DerivableProperties defaults = m_defaults;
        //copy defaults only if it is not validation only and if they are available
        final Map<String, Object> properties = new HashMap<>(validateOnly || defaults == null ? Collections.emptyMap()
            : defaults.getDerivedProperties(variableContext, includingExternalResources, validateOnly));
        for (final Map.Entry<String, Value> entry : m_map.entrySet()) {
            final Value propertyValue = entry.getValue();
            final String rawValue = propertyValue.getValue();
            final Object value;
            try {
                final ValueType valueType = propertyValue.getType();
                switch (valueType) {
                    case CONTEXT_PROPERTY:
                        value = deriveContextProperty(rawValue);
                        break;
                    case CREDENTIALS_LOGIN:
                    case CREDENTIALS_PASSWORD:
                        value = deriveCredentials(includingExternalResources, variableContext, rawValue, valueType);
                        break;
                    case FLOW_VARIABLE:
                        value = deriveFlowVariable(includingExternalResources, variableContext, rawValue);
                        break;
                    case LITERAL:
                        value = rawValue;
                        break;
                    //LOCAL_URL and LOCAL_PATH are treated the same except for the final value representation
                    case LOCAL_URL:
                    case LOCAL_URL_AS_URL:
                        value = deriveFile(includingExternalResources, rawValue, valueType, validateOnly);
                        break;
                    case FSPATH:
                    case FSPATH_AS_URL:
                        value = deriveFSPath(includingExternalResources, variableContext, rawValue, valueType,
                            validateOnly);
                        break;
                    case DELEGATED_GSS_CREDENTIAL:
                        //set the type as value which will be replaced in the UserDBConnectionController class if
                        //Kerberos authentication is enabled
                        value = DELEGATED_GSS_CREDENTIAL;
                        break;
                    case GSS_PRINCIPAL_NAME:
                        //set the type as value which will be replaced in the UserDBConnectionController class if
                        //Kerberos authentication is enabled
                        value = GSS_PRINCIPAL_NAME;
                        break;
                    case GSS_PRINCIPAL_NAME_WITHOUT_REALM:
                        //set the type as value which will be replaced in the UserDBConnectionController class if
                        //Kerberos authentication is enabled
                        value = GSS_PRINCIPAL_NAME_WITHOUT_REALM;
                        break;
                    default:
                        throw new IllegalStateException("Unhandled property value type: " + propertyValue.getType());
                }
            } catch (IllegalArgumentException | IOException exception) {
                throw new IllegalStateException(exception.getMessage(), exception);
            }
            if (!validateOnly) {
                //set property only if it is not validation only
                properties.put(entry.getKey(), value);
            }
        }
        return properties;
    }

    private static Object deriveContextProperty(final String rawValue) {
        final String value = ContextProperties.extractContextProperty(rawValue);
        if (value == null) {
            throw new IllegalStateException("No value for context property is available: \"" + rawValue + '"');
        }
        return value;
    }

    private static String deriveCredentials(final boolean includingExternalResources,
        final VariableContext variableContext, final String rawValue, final ValueType valueType) {
        if (!includingExternalResources) {
            return null;
        }
        final ICredentials credentials = variableContext.getCredentials(rawValue);
        if (credentials == null) {
            throw new IllegalStateException("Credentials are not available: \"" + rawValue + '"');
        }
        final String value;
        if (valueType == ValueType.CREDENTIALS_LOGIN) {
            value = credentials.getLogin();
            if (value == null) {
                throw new IllegalStateException("Login name is not available: \"" + rawValue + '"');
            }
        } else {
            value = variableContext.getCredentials(rawValue).getPassword();
            if (value == null) {
                throw new IllegalStateException("Password is not available: \"" + rawValue + '"');
            }
        }
        return value;
    }

    private static String deriveFlowVariable(final boolean includingExternalResources,
        final VariableContext variableContext, final String rawValue) {
        if (!includingExternalResources) {
            return null;
        }
        @SuppressWarnings("deprecation")
        final FlowVariable flowVariable = variableContext.getInputFlowVariables().get(rawValue);
        if (flowVariable == null) {
            throw new IllegalStateException("Flow variable not found: \"" + rawValue + '"');
        }
        return flowVariable.getValueAsString();
    }

    private static String deriveFile(final boolean includingExternalResources, final String rawValue,
        final ValueType valueType, final boolean validateOnly) throws IOException {
        if (!includingExternalResources) {
            return null;
        }
        final URL fileUrl = new URL(rawValue);
        File file = FileUtil.getFileFromURL(fileUrl);
        if (file == null) {
            //this is a non-local file check if we can access it via REST
            try (InputStream in = FileUtil.openStreamWithTimeout(fileUrl)) {
                if (validateOnly) {
                    //open stream is enough for validation
                    return null;
                }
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

    private static String deriveFSPath(final boolean includingExternalResources, final VariableContext variableContext,
        final String rawValue, final ValueType valueType, final boolean validateOnly) throws IOException {
        if (!includingExternalResources) {
            return null;
        }
        final FlowVariable flowVariable =
            variableContext.getInputFlowVariables(new VariableType[]{FSLocationVariableType.INSTANCE}).get(rawValue);
        if (flowVariable == null) {
            throw new IllegalStateException("Flow variable not found: \"" + rawValue + '"');
        }
        final ValueType urlType;
        switch (valueType) {
            case FSPATH:
                urlType = ValueType.LOCAL_URL;
                break;
            case FSPATH_AS_URL:
                urlType = ValueType.LOCAL_URL_AS_URL;
                break;
            default:
                throw new IllegalStateException("Invalid value type: \"" + valueType.name() + '"');
        }
        //convert the FSPath variable to KNIME URI if it is not a connected file system
        final FSLocation fsLocation = flowVariable.getValue(FSLocationVariableType.INSTANCE);

        try (FSPathProviderFactory factory = FSPathProviderFactory.newFactory(Optional.empty(), fsLocation);
                FSPathProvider provider = factory.create(fsLocation);
                FSConnection fsConnection = provider.getFSConnection();) {
            final FSPath path = provider.getPath();
            URIExporterFactory knimeUri = fsConnection.getURIExporterFactory(URIExporterIDs.LEGACY_KNIME_URL);
            if (knimeUri == null) {
                knimeUri = fsConnection.getURIExporterFactory(URIExporterIDs.KNIME_FILE);
            }
            if (knimeUri instanceof NoConfigURIExporterFactory) {
                final NoConfigURIExporterFactory exporterFactory = (NoConfigURIExporterFactory) knimeUri;
                final URIExporter exporter = exporterFactory.getExporter();
                final URI pathUri = exporter.toUri(path);
                final String file = deriveFile(includingExternalResources, pathUri.toString(), urlType, validateOnly);
                return file;
            } else {
                throw new IOException("Unsupported file system: \"" + rawValue + '"');
            }
        } catch (IllegalArgumentException ex) {
            //thrown in the FSPathProviderFactory for connected file systems
            throw new IOException("Connected file system not supported: \"" + rawValue + '"');
        } catch (URISyntaxException ex) {
            throw new IOException(ex);
        }
    }
}
