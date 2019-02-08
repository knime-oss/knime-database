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

import static org.knime.database.driver.URLTemplate.NAME_SERVICE;
import static org.knime.database.driver.URLTemplate.NAME_SID;

import org.knime.database.DBType;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.connection.impl.DBConnectionManagerAttributes;
import org.knime.database.driver.AbstractDriverLocator;
import org.knime.database.driver.URLTemplate;
import org.knime.database.driver.URLTemplates;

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
    private final String m_driverID;
    private final String[] m_driverFiles;

    static {
        final AttributeCollection.Builder builder =
            AttributeCollection.builder(DBConnectionManagerAttributes.getAttributes());
        ATTRIBUTE_VALIDATION_QUERY = builder.add(Accessibility.EDITABLE,
            DBConnectionManagerAttributes.ATTRIBUTE_VALIDATION_QUERY, "SELECT 0 FROM dual");
        ATTRIBUTES = builder.build();
    }

    /**Constructor for class OracleDriverLocator.
     * @param driverID the unique driver id
     * @param driverFiles the relative driver file locations
     */
    public AbstractOracleDriverLocator(final String driverID, final String... driverFiles) {
        super(ATTRIBUTES);
        m_driverID = driverID;
        m_driverFiles = driverFiles;
    }

    @Override
    public String getDriverId() {
        return m_driverID;
    }

    @Override
    public String getDriverName() {
        return getDriverId();
    }

    @Override
    public String[] getDriverFiles() {
        return m_driverFiles;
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
    public URLTemplates getURLTemplates() {
        return new URLTemplates(new URLTemplate(NAME_SID, "jdbc:oracle:thin:@<host>:1521:<SID>"),
            new URLTemplate(NAME_SERVICE, "jdbc:oracle:thin:@//<host>:1521/<service_name>"));
    }

}
