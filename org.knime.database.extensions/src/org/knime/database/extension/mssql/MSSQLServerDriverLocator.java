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

package org.knime.database.extension.mssql;

import static org.knime.database.driver.URLTemplate.NAME_DEFAULT;

import java.util.Properties;

import org.knime.database.DBType;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.driver.AbstractDriverLocator;
import org.knime.database.driver.URLTemplate;
import org.knime.database.driver.URLTemplates;

/**
 * This class contains a Microsoft SQL Server driver definition. The definition will be used by Eclipse extensions API
 * to create a database driver instance.
 *
 * @author Viktor Buria, KNIME AG, Zurich, Switzerland
 */
public class MSSQLServerDriverLocator extends AbstractDriverLocator {

    /**
     * Default Constructor.
     */
    public MSSQLServerDriverLocator() {
        super(DBConnectionManager.getAttributes(), new JdbcProperties(new Properties()));
    }

    @Override
    public String getDriverName() {
        return "MSSQL Server driver";
    }

    @Override
    public String[] getDriverFiles() {
        return new String[]{"lib/jtds-1.3.1.jar"};
    }

    @Override
    public String getDriverClassName() {
        return "net.sourceforge.jtds.jdbc.Driver";
    }

    @Override
    public DBType getDBType() {
        return DBType.MS_SQL_SERVER;
    }

    @Override
    public URLTemplates getURLTemplates() {
        return new URLTemplates(new URLTemplate(NAME_DEFAULT, "jdbc:jtds:sqlserver://<host>:50000/<database_name>"));
    }

}
