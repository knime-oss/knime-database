package org.knime.database.extension.sqlite;

import static org.knime.database.driver.URLTemplate.NAME_DEFAULT;

import java.util.Properties;

import org.knime.database.DBType;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.driver.AbstractDriverLocator;
import org.knime.database.driver.URLTemplate;
import org.knime.database.driver.URLTemplates;

/**
 * This class contains a SQLite driver definition. The definition will be used by Eclipse extensions API to create a
 * database driver instance.
 *
 * @author Viktor Buria, KNIME AG, Zurich, Switzerland
 */
public class SQLiteDriverLocator extends AbstractDriverLocator {

    /**
     * Default Constructor.
     */
    public SQLiteDriverLocator() {
        super(DBConnectionManager.getAttributes(), new JdbcProperties(new Properties()));
    }

    @Override
    public String getDriverName() {
        return "SQLite driver";
    }

    @Override
    public String[] getDriverFiles() {
        return new String[]{"lib/sqlite-jdbc-3.21.0.jar"};
    }

    @Override
    public String getDriverClassName() {
        return "org.sqlite.JDBC";
    }

    @Override
    public DBType getDBType() {
        return DBType.SQL_LITE;
    }

    @Override
    public URLTemplates getURLTemplates() {
        return new URLTemplates(new URLTemplate(NAME_DEFAULT, "jdbc:sqlite:<file>?"));
    }

}
