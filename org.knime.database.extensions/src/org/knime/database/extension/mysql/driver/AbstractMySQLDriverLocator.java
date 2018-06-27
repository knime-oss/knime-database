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

import static org.knime.database.driver.URLTemplate.NAME_DEFAULT;

import org.knime.database.DBType;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.driver.AbstractDriverLocator;
import org.knime.database.driver.URLTemplate;
import org.knime.database.driver.URLTemplates;
import org.knime.database.extension.mysql.MySQL;

/**
 * Base class for MySQL driver definitions.
 *
 * @author Viktor Buria
 */
public abstract class AbstractMySQLDriverLocator extends AbstractDriverLocator {

    /**
     * Constructs an {@link AbstractMySQLDriverLocator} object.
     *
     * @param attributes the {@linkplain Attribute attributes} to be overridden by the instance.
     */

    public AbstractMySQLDriverLocator(final AttributeCollection attributes) {
        super(attributes);
    }

    @Override
    public DBType getDBType() {
        return MySQL.DB_TYPE;
    }

    @Override
    public URLTemplates getURLTemplates() {
        return new URLTemplates(new URLTemplate(NAME_DEFAULT, "jdbc:mysql://<host>:3306/<database_name>"));
    }
}
