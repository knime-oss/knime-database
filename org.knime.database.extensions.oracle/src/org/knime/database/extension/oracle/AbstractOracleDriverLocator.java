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

package org.knime.database.extension.oracle;

import static java.util.Collections.emptySet;
import static java.util.Collections.unmodifiableSet;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

import org.knime.database.DBType;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.driver.AbstractDriverLocator;

/**
 * Abstract class for Oracle driver locator that registers the Oracle driver.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public abstract class AbstractOracleDriverLocator extends AbstractDriverLocator {

    /**
     * Attribute that contains the query for validating that a connection is usable.
     */
    public static final Attribute<String> ATTRIBUTE_VALIDATION_QUERY;

    private static final AttributeCollection ATTRIBUTES;

    private final String m_driverId;

    private final String m_driverName;

    private final Set<String> m_driverPaths;

    static {
        final AttributeCollection.Builder builder =
            AttributeCollection.builder(DBConnectionManagerAttributes.getAttributes());
        ATTRIBUTE_VALIDATION_QUERY = builder.add(Accessibility.EDITABLE,
            DBConnectionManagerAttributes.ATTRIBUTE_VALIDATION_QUERY, "SELECT 0 FROM dual");
        //change only visibility but keep the default values
        builder.add(Accessibility.HIDDEN, DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL);
        builder.add(Accessibility.HIDDEN,
            DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_INITIAL_PARAMETER_SEPARATOR);
        builder.add(Accessibility.HIDDEN, DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_PARAMETER_SEPARATOR);
        builder.add(Accessibility.HIDDEN, DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_USER_AND_PASSWORD_TO_URL);
        ATTRIBUTES = builder.build();
    }

    /**
     * Constructs an {@link AbstractOracleDriverLocator} object.
     *
     * @param driverId the unique driver identifier.
     * @param driverPaths the driver file and directory path strings.
     */
    public AbstractOracleDriverLocator(final String driverId, final Collection<String> driverPaths) {
        this(driverId, driverId, driverPaths);
    }

    /**
     * Constructs an {@link AbstractOracleDriverLocator} object.
     *
     * @param driverId the unique driver identifier.
     * @param driverName the driver name displayed to the user
     * @param driverPaths the driver file and directory path strings.
     * @since 4.2
     */
    public AbstractOracleDriverLocator(final String driverId, final String
        driverName, final Collection<String> driverPaths) {
        super(ATTRIBUTES);
        m_driverId = driverId;
        m_driverName = driverName;
        m_driverPaths = driverPaths.isEmpty() ? emptySet() : unmodifiableSet(new LinkedHashSet<>(driverPaths));
    }

    @Override
    public String getDriverId() {
        return m_driverId;
    }

    @Override
    public String getDriverName() {
        return m_driverName;
    }

    @Override
    public String getDriverClassName() {
        return "oracle.jdbc.driver.OracleDriver";
    }

    @Override
    public DBType getDBType() {
        return Oracle.DB_TYPE;
    }

    @Override
    public Collection<String> getDriverPaths() {
        return m_driverPaths;
    }

    @Override
    public String getURLTemplate() {
        // None of these patterns are used, because there are no production drivers provided by KNIME.
        // SID: jdbc:oracle:thin:@<host>:<port>:<database>
        return "jdbc:oracle:thin:@<host>:<port>/<database>";
    }

}
