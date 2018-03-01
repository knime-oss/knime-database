/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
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

package org.knime.database.extension.oracle.driver;

import static org.knime.database.driver.URLTemplate.NAME_SERVICE;
import static org.knime.database.driver.URLTemplate.NAME_SID;

import java.util.Properties;

import org.knime.database.DBType;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.driver.AbstractDriverLocator;
import org.knime.database.driver.URLTemplate;
import org.knime.database.driver.URLTemplates;

/**
 * Base Class providing information about the Oracle drivers for fetching the driver over extension point
 *
 * @author Viktor Buria, KNIME
 */
public abstract class AbstractOracleDriverLocator extends AbstractDriverLocator {

    public static final Attribute<String> ATTRIBUTE_VALIDATION_QUERY;

    public static final AttributeCollection ATTRIBUTES;

    static {
        final AttributeCollection.Builder builder = AttributeCollection.builder(DBConnectionManager.getAttributes());
        ATTRIBUTE_VALIDATION_QUERY = builder.add(Accessibility.EDITABLE, DBConnectionManager.ATTRIBUTE_VALIDATION_QUERY,
            "SELECT 0 FROM dual");
        ATTRIBUTES = builder.build();
    }

    /**
     * Default Constructor
     */
    public AbstractOracleDriverLocator() {
        super(ATTRIBUTES, new JdbcProperties(new Properties()));
    }

    @Override
    public String getDriverClassName() {
        return "oracle.jdbc.driver.OracleDriver";
    }

    @Override
    public DBType getDBType() {
        return DBType.ORACLE;
    }

    @Override
    public URLTemplates getURLTemplates() {
        return new URLTemplates(new URLTemplate(NAME_SID, "jdbc:oracle:thin:@<host>:1521:<SID>"), new URLTemplate(
            NAME_SERVICE, "jdbc:oracle:thin:@//<host>:1521/<service_name>"));
    }
}
