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

package org.knime.database;

import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.strip;
import static org.apache.commons.lang3.StringUtils.stripToNull;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_METADATA_IN_CONFIGURE_ENABLED;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_TRANSACTION_ENABLED;

import java.util.Objects;
import java.util.Optional;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IExecutableExtensionFactory;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.connection.DBConnectionManagerAttributes;

/**
 * Type of database e.g. Oracle, MySQL, etc.
 *
 * @author Noemi Balassa
 * @author Tobias Koetter
 */
public class DBType {
    /**
     * Supplier of all the default database attribute definitions for database types without their own supplier.
     *
     * @author Noemi Balassa
     */
    public static class DefaultAttributeSupplier implements DatabaseAttributeCollectionSupplier {
        private static final AttributeCollection ATTRIBUTES_CONNECTION;

        static {
            final AttributeCollection.Builder builder =
                AttributeCollection.builder(DBConnectionManagerAttributes.getAttributes());
            builder.add(Accessibility.EDITABLE, ATTRIBUTE_TRANSACTION_ENABLED);
            ATTRIBUTES_CONNECTION = builder.build();
        }

        private static final DefaultAttributeSupplier INSTANCE = new DefaultAttributeSupplier();

        /**
         * Gets the singleton {@link DefaultAttributeSupplier} instance.
         *
         * @return the {@link DefaultAttributeSupplier} object meant to be reused.
         */
        public static DefaultAttributeSupplier getInstance() {
            return INSTANCE;
        }

        /**
         * Constructs a {@link DefaultAttributeSupplier} object.
         */
        protected DefaultAttributeSupplier() {
            // Visibility.
        }

        @Override
        public AttributeCollection getConnectionAttributes() {
            return ATTRIBUTES_CONNECTION;
        }
    }

    /**
     * Supplier of all the default database attribute definitions for database types without transaction support.
     *
     * @author Noemi Balassa
     */
    public static class NonTransactionalDefaultAttributeSupplier extends DefaultAttributeSupplier {

        /**
         * Executable extension factory that prevents the creation of extraneous
         * {@link NonTransactionalDefaultAttributeSupplier} objects by the executable extension creation process.
         * Although multiple factory objects are still created, those instances can be discarded after the production of
         * the singleton result.
         *
         * @author Noemi Balassa
         */
        public static class Factory implements IExecutableExtensionFactory {
            @Override
            public Object create() throws CoreException {
                return getInstance();
            }
        }

        private static final AttributeCollection ATTRIBUTES_CONNECTION;

        static {
            final AttributeCollection.Builder builder =
                AttributeCollection.builder(DefaultAttributeSupplier.getInstance().getConnectionAttributes());
            builder.add(Accessibility.EDITABLE, ATTRIBUTE_TRANSACTION_ENABLED, false);
            ATTRIBUTES_CONNECTION = builder.build();
        }

        private static final NonTransactionalDefaultAttributeSupplier INSTANCE =
            new NonTransactionalDefaultAttributeSupplier();

        /**
         * Gets the singleton {@link NonTransactionalDefaultAttributeSupplier} instance.
         *
         * @return the {@link NonTransactionalDefaultAttributeSupplier} object meant to be reused.
         */
        public static NonTransactionalDefaultAttributeSupplier getInstance() {
            return INSTANCE;
        }

        /**
         * Constructs a {@link NonTransactionalDefaultAttributeSupplier} object.
         */
        protected NonTransactionalDefaultAttributeSupplier() {
            // Visibility.
        }

        @Override
        public AttributeCollection getConnectionAttributes() {
            return ATTRIBUTES_CONNECTION;
        }

    }

    /**
     * Supplier of all the default database attribute definitions for database types without transaction support and
     * with impractically slow metadata fetching.
     *
     * @author Noemi Balassa
     */
    public static class NonTransactionalAndNonFetchingDefaultAttributeSupplier
        extends NonTransactionalDefaultAttributeSupplier {

        /**
         * Executable extension factory that prevents the creation of extraneous
         * {@link NonTransactionalAndNonFetchingDefaultAttributeSupplier} objects by the executable extension creation
         * process. Although multiple factory objects are still created, those instances can be discarded after the
         * production of the singleton result.
         *
         * @author Noemi Balassa
         */
        public static class Factory implements IExecutableExtensionFactory {
            @Override
            public Object create() throws CoreException {
                return getInstance();
            }
        }

        private static final AttributeCollection ATTRIBUTES_CONNECTION;

        static {
            final AttributeCollection.Builder builder = AttributeCollection
                .builder(NonTransactionalDefaultAttributeSupplier.getInstance().getConnectionAttributes());
            builder.add(Accessibility.EDITABLE, ATTRIBUTE_METADATA_IN_CONFIGURE_ENABLED, false);
            ATTRIBUTES_CONNECTION = builder.build();
        }

        private static final NonTransactionalAndNonFetchingDefaultAttributeSupplier INSTANCE =
            new NonTransactionalAndNonFetchingDefaultAttributeSupplier();

        /**
         * Gets the singleton {@link NonTransactionalDefaultAttributeSupplier} instance.
         *
         * @return the {@link NonTransactionalDefaultAttributeSupplier} object meant to be reused.
         */
        public static NonTransactionalAndNonFetchingDefaultAttributeSupplier getInstance() {
            return INSTANCE;
        }

        /**
         * Constructs a {@link NonTransactionalDefaultAttributeSupplier} object.
         */
        protected NonTransactionalAndNonFetchingDefaultAttributeSupplier() {
            // Visibility.
        }

        @Override
        public AttributeCollection getConnectionAttributes() {
            return ATTRIBUTES_CONNECTION;
        }

    }

    /**
     * The singleton instance of the reserved "default" database type.
     */
    public static final DBType DEFAULT = new DBType("default", "Default", null, null, null);

    private final DatabaseAttributeCollectionSupplier m_defaultAttributeDefinitionSupplier;

    private final String m_description;

    private final String m_id;

    private final String m_name;

    private final Optional<UrlTemplateValidator> m_urlTemplateValidator;

    /**
     * Constructs a {@link DBType}.
     *
     * @param id the unique ID of the database type.
     * @param name the short, visible name of the database type.
     * @param description the lengthier description of database type, optional.
     * @param urlTemplateValidator the database URL template validator.
     * @param defaultAttributeDefinitionSupplier the optional supplier of default database attribute definitions.
     * @throws IllegalArgumentException if {@code id} or {@code name} is empty or whitespace only.
     * @throws NullPointerException if {@code id} or {@code name} is {@code null}.
     */
    DBType(final String id, final String name, final String description,
        final UrlTemplateValidator urlTemplateValidator,
        final DatabaseAttributeCollectionSupplier defaultAttributeDefinitionSupplier) {
        final String strippedId = strip(requireNonNull(id, "id"));
        if (strippedId.isEmpty()) {
            throw new IllegalArgumentException("id must not be " + (id.isEmpty() ? "empty." : "whitespace only."));
        }
        final String strippedName = strip(requireNonNull(name, "name"));
        if (strippedName.isEmpty()) {
            throw new IllegalArgumentException("name must not be " + (name.isEmpty() ? "empty." : "whitespace only."));
        }
        m_id = id;
        m_name = name;
        m_description = stripToNull(description);
        m_urlTemplateValidator = Optional.ofNullable(urlTemplateValidator);
        m_defaultAttributeDefinitionSupplier = defaultAttributeDefinitionSupplier == null
            ? DefaultAttributeSupplier.getInstance() : defaultAttributeDefinitionSupplier;
    }

    /**
     * Gets the supplier of default database attribute definitions.
     *
     * @return a {@link DatabaseAttributeCollectionSupplier} object.
     */
    public DatabaseAttributeCollectionSupplier getDefaultAttributeDefinitionSupplier() {
        return m_defaultAttributeDefinitionSupplier;
    }

    /**
     * Gets the optional lengthier description of database type.
     *
     * @return the lengthier description of database type that may also be {@code null} or blank.
     */
    public String getDescription() {
        return m_description;
    }

    /**
     * Gets the database URL template validator.
     *
     * @return {@linkplain Optional optionally} a {@link UrlTemplateValidator} object or {@linkplain Optional#empty()
     *         empty} if URL template validation is not supported for this database type.
     */
    public Optional<UrlTemplateValidator> getUrlTemplateValidator() {
        return m_urlTemplateValidator;
    }

    /**
     * Gets the unique identifier of the database type.
     *
     * @return the unique ID of the database type, never {@code null}, empty, or blank.
     */
    public String getId() {
        return m_id;
    }

    /**
     * Gets the short name of the database type.
     *
     * @return the short name of the database type, never {@code null}, empty, or blank.
     */
    public String getName() {
        return m_name;
    }

    @Override
    public int hashCode() {
        return Objects.hash(m_id);
    }

    @Override
    public boolean equals(final Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        final DBType other = (DBType)obj;
        return m_id == null ? other.m_id == null : m_id.equals(other.m_id);
    }

    @Override
    public String toString() {
        return "DBType(id=" + m_id + ", name=" + m_name + ", description=" + m_description + ")";
    }

}
