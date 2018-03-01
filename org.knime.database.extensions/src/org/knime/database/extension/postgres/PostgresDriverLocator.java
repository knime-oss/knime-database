package org.knime.database.extension.postgres;

import static org.knime.database.driver.URLTemplate.NAME_DEFAULT;

import java.util.Properties;

import org.knime.database.DBType;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.driver.AbstractDriverLocator;
import org.knime.database.driver.URLTemplate;
import org.knime.database.driver.URLTemplates;

/**
 * This class contains a PostgreSQL driver definition. The definition will be used by Eclipse extensions API to create a
 * database driver instance.
 *
 * @author Viktor Buria, KNIME AG, Zurich, Switzerland
 */
public class PostgresDriverLocator extends AbstractDriverLocator {

    /**
     * Default Constructor.
     */
    public PostgresDriverLocator() {
        super(DBConnectionManager.getAttributes(), new JdbcProperties(new Properties()));
    }

    @Override
    public String getDriverName() {
        return "PostgreSQL driver";
    }

    @Override
    public String[] getDriverFiles() {
        return new String[]{"lib/postgresql-9.4-1201.jdbc41.jar"};
    }

    @Override
    public String getDriverClassName() {
        return "org.postgresql.Driver";
    }

    @Override
    public DBType getDBType() {
        return DBType.POSTGRES;
    }

    @Override
    public URLTemplates getURLTemplates() {
        return new URLTemplates(new URLTemplate(NAME_DEFAULT, "jdbc:postgresql://<host>:5432/<database_name>"));
    }
}
