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

package org.knime.database.extension.msaccess;

import java.util.Collection;
import java.util.Set;

import org.knime.database.DBType;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.driver.AbstractDriverLocator;
import org.knime.database.driver.DBDriverLocator;
import org.knime.database.util.DerivableProperties;
import org.knime.database.util.DerivableProperties.ValueType;

/**
 * Abstract class for shared code of different Microsoft Access driver locators.
 *
 * @author Zkriya Rakhimberdiyev
 * @since 4.6
 */
public abstract class MSAccessAbstractDriverLocator extends AbstractDriverLocator {

    /**
     * Attribute that contains the query for validating that a connection is usable.
     */
    public static final Attribute<String> ATTRIBUTE_VALIDATION_QUERY;

    /**
     * The {@link AttributeCollection} {@linkplain #getAttributes() of} MSAccess drivers.
     */
    public static final AttributeCollection ATTRIBUTES;

    /**
     * Attribute that contains the JDBC properties.
     */
    public static final Attribute<DerivableProperties> ATTRIBUTE_JDBC_PROPERTIES;

    private static final Attribute<String> ATTRIBUTE_JACKCESS_OPENER;

    private static final String JACKCESS_OPENER_CLASS_V5 =
        "org.knime.database.extensions.msaccess.codec.CryptCodecOpener";

    private final String m_version;

    private final Set<String> m_driverPaths;

    static {
        final AttributeCollection.Builder builder =
            AttributeCollection.builder(DBConnectionManagerAttributes.getAttributes());
        ATTRIBUTE_VALIDATION_QUERY = builder.add(Accessibility.EDITABLE,
            DBConnectionManagerAttributes.ATTRIBUTE_VALIDATION_QUERY, "SELECT 0 FROM DUAL");
        final DerivableProperties jdbcProperties = new DerivableProperties();
        jdbcProperties.setDerivableProperty("memory", ValueType.LITERAL, "true");
        jdbcProperties.setDerivableProperty("newDatabaseVersion", ValueType.LITERAL, "V2016");
        ATTRIBUTE_JDBC_PROPERTIES = builder.add(Accessibility.EDITABLE,
            DBConnectionManagerAttributes.ATTRIBUTE_JDBC_PROPERTIES, jdbcProperties);
        //change only visibility but keep the default values
        builder.add(Accessibility.HIDDEN, DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL);
        builder.add(Accessibility.HIDDEN,
            DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_INITIAL_PARAMETER_SEPARATOR);
        builder.add(Accessibility.HIDDEN, DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_PARAMETER_SEPARATOR);
        builder.add(Accessibility.HIDDEN, DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_USER_AND_PASSWORD_TO_URL);
        ATTRIBUTE_JACKCESS_OPENER = builder.add(Accessibility.HIDDEN, "jackcess.opener",
            JACKCESS_OPENER_CLASS_V5, "Jackcess Opener Class",
            "FQN of the jackcessOpener implementation used by UCanAccess for password-protected Access databases.");
        ATTRIBUTES = builder.build();
    }

    /**
     * Returns the FQN of the {@code jackcessOpener} implementation for the given driver's attribute values,
     * or the default v5 opener class if the attribute is not present (e.g. legacy workflows).
     *
     * @param attributeValues the driver's attribute value repository
     * @return the FQN of the jackcess opener implementation, never {@code null}
     * @since 5.12
     */
    public static String getJackcessOpenerClass(final AttributeValueRepository attributeValues) {
        try {
            return attributeValues.get(ATTRIBUTE_JACKCESS_OPENER);
        } catch (final IllegalArgumentException e) {
            return JACKCESS_OPENER_CLASS_V5;
        }
    }

    /**
     * Constructor for the driver locator. Uses the pre-5.1 jackcessOpener implementation.
     *
     * @param version the version of the driver
     * @param driverPaths the path to the driver jars
     */
    public MSAccessAbstractDriverLocator(final String version, final Set<String> driverPaths) {
        this(version, driverPaths, JACKCESS_OPENER_CLASS_V5);
    }

    /**
     * Constructor for the driver locator.
     *
     * @param version the version of the driver
     * @param driverPaths the path to the driver jars
     * @param jackcessOpenerClass FQN of the {@code jackcessOpener} implementation for this driver
     * @since 5.12
     */
    protected MSAccessAbstractDriverLocator(final String version, final Set<String> driverPaths,
        final String jackcessOpenerClass) {
        super(buildAttributes(jackcessOpenerClass));
        m_version = version;
        m_driverPaths = driverPaths;
    }

    private static AttributeCollection buildAttributes(final String jackcessOpenerClass) {
        if (JACKCESS_OPENER_CLASS_V5.equals(jackcessOpenerClass)) {
            return ATTRIBUTES;
        }
        final var builder = AttributeCollection.builder(ATTRIBUTES);
        builder.add(Accessibility.HIDDEN, ATTRIBUTE_JACKCESS_OPENER, jackcessOpenerClass);
        return builder.build();
    }

    /**
     * Returns a string representation of the driver version.
     *
     * @return the driver version
     */
    protected String getVersion() {
        return m_version;
    }

    @Override
    public String getDriverId() {
        return DBDriverLocator.createDriverId(getDBType(), getVersion());
    }

    @Override
    public String getDriverName() {
        return DBDriverLocator.createDriverName(getDBType(), getVersion(), isDeprecated());
    }

    @Override
    public String getDriverClassName() {
        return "net.ucanaccess.jdbc.UcanaccessDriver";
    }

    @Override
    public DBType getDBType() {
        return MSAccess.DB_TYPE;
    }

    @Override
    public Collection<String> getDriverPaths() {
        return m_driverPaths;
    }

    @Override
    public String getURLTemplate() {
        return "jdbc:ucanaccess://<file>";
    }
}
