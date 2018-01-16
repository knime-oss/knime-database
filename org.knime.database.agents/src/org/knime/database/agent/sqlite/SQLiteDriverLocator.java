package org.knime.database.agent.sqlite;

import static org.knime.database.api.agent.driver.URLTemplate.NAME_DEFAULT;

import java.util.Properties;

import org.knime.database.agent.AbstractDriverLocator;
import org.knime.database.api.DBType;
import org.knime.database.api.agent.KNIMEDBProperties;
import org.knime.database.api.agent.connection.JdbcProperties;
import org.knime.database.api.agent.driver.URLTemplate;
import org.knime.database.api.agent.driver.URLTemplates;

/**
 * Class providing information about the SQL Lite driver for fetching the driver over extension point
 *
 * @author Viktor Buria, KNIME AG, Zurich, Switzerland
 */
public class SQLiteDriverLocator extends AbstractDriverLocator {

    /**
     * Default Constructor
     */
    public SQLiteDriverLocator() {
        super(KNIMEDBProperties.DEFAULT_PROPERTIES, new JdbcProperties(new Properties()));
    }

    @Override
    public String getDriverName() {
        return "SQLite driver";
    }

    @Override
    public String[] getDriverFiles() {
        return new String[]{"lib/sqlite-jdbc-3.8.11.2.jar"};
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
