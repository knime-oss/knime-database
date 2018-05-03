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

package org.knime.database.extension.mysql;

import static org.knime.database.driver.URLTemplate.NAME_DEFAULT;

import org.knime.database.DBType;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.driver.AbstractDriverLocator;
import org.knime.database.driver.URLTemplate;
import org.knime.database.driver.URLTemplates;

/**
 * This class contains a MySQL driver definition. The definition will be used by Eclipse extensions API to create a
 * database driver instance.
 *
 * @author Viktor Buria, KNIME AG, Zurich, Switzerland
 */
public class MySQLDriverLocator extends AbstractDriverLocator {
    /**
     * Attribute that contains the query for validating that a connection is usable.
     */
    public static final Attribute<String> ATTRIBUTE_VALIDATION_QUERY;

    /**
     * The {@link AttributeCollection} {@linkplain #getAttributes() of} MySQL drivers.
     */
    public static final AttributeCollection ATTRIBUTES;

    static {
        final AttributeCollection.Builder builder = AttributeCollection.builder(DBConnectionManager.getAttributes());
        ATTRIBUTE_VALIDATION_QUERY =
            builder.add(Accessibility.EDITABLE, DBConnectionManager.ATTRIBUTE_VALIDATION_QUERY, "SELECT 0");
        ATTRIBUTES = builder.build();
    }

    /**
     * Default Constructor.
     */
    public MySQLDriverLocator() {
        super(ATTRIBUTES);
    }

    @Override
    public String getDriverName() {
        return "MySQL driver";
    }

    @Override
    public String[] getDriverFiles() {
        return new String[]{"lib/mysql-connector-java-5.1.39-bin.jar"};
    }

    @Override
    public String getDriverClassName() {
        return "com.mysql.jdbc.Driver";
    }

    @Override
    public DBType getDBType() {
        return DBType.MY_SQL;
    }

    @Override
    public URLTemplates getURLTemplates() {
        return new URLTemplates(new URLTemplate(NAME_DEFAULT, "jdbc:mysql://<host>:3306/<database_name>"));
    }
}
