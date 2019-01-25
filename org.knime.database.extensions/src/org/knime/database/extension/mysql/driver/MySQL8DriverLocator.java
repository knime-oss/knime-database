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

package org.knime.database.extension.mysql.driver;

import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.connection.impl.DBConnectionManagerAttributes;

/**
 * This class contains a MySQL 8 driver definition. The definition will be used by Eclipse extensions API to create a
 * database driver instance.
 *
 * @author Viktor Buria
 */
public class MySQL8DriverLocator extends AbstractMySQLDriverLocator {

    /**Driver id. */
    public static final String DRIVER_ID = "MySQL 8";

    /**
     * Attribute that contains the query for validating that a connection is usable.
     */
    public static final Attribute<String> ATTRIBUTE_VALIDATION_QUERY;

    /**
     * The {@link AttributeCollection} {@linkplain #getAttributes() of} MySQL drivers.
     */
    public static final AttributeCollection ATTRIBUTES;

    static {
        final AttributeCollection.Builder builder =
                AttributeCollection.builder(DBConnectionManagerAttributes.getAttributes());
        ATTRIBUTE_VALIDATION_QUERY =
            builder.add(Accessibility.EDITABLE, DBConnectionManagerAttributes.ATTRIBUTE_VALIDATION_QUERY, "SELECT 0");
        ATTRIBUTES = builder.build();
    }

    /**
     * Constructs a {@link MySQL8DriverLocator}.
     */
    public MySQL8DriverLocator() {
        super(ATTRIBUTES);
    }

    @Override
    public String getDriverId() {
        return DRIVER_ID;
    }

    @Override
    public String getDriverName() {
        return DRIVER_ID;
    }

    @Override
    public String[] getDriverFiles() {
        return new String[]{"lib/mysql8/mysql-connector-java-8.0.11.jar"};
    }

    @Override
    public String getDriverClassName() {
        return "com.mysql.cj.jdbc.Driver";
    }

}
