/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.node.testing.framework.janitor;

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
import org.knime.database.extension.oracle.Oracle;

/**
 * Oracle driver locator that registers the Oracle driver that should be used for testing.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class OracleTestJanitorDriverLocator extends AbstractDriverLocator {

    /**Driver id.*/
    public static final String DRIVER_ID = "Oracle test janitor driver";
    /**
     * Attribute that contains the query for validating that a connection is usable.
     */
    public static final Attribute<String> ATTRIBUTE_VALIDATION_QUERY;
    private static final AttributeCollection ATTRIBUTES;

    static {
        final AttributeCollection.Builder builder =
            AttributeCollection.builder(DBConnectionManagerAttributes.getAttributes());
        ATTRIBUTE_VALIDATION_QUERY = builder.add(Accessibility.EDITABLE,
            DBConnectionManagerAttributes.ATTRIBUTE_VALIDATION_QUERY, "SELECT 0 FROM dual");
        ATTRIBUTES = builder.build();
    }

    /**Constructor for class OracleDriverLocator.
     *
     */
    public OracleTestJanitorDriverLocator() {
        super(ATTRIBUTES);
    }

    @Override
    public String getDriverId() {
        return DRIVER_ID;
    }

    @Override
    public String getDriverName() {
        return getDriverId();
    }

    @Override
    public String[] getDriverFiles() {
        return new String[]{"lib/oracle/ojdbc8.jar"};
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
