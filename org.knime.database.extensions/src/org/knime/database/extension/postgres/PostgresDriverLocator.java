package org.knime.database.extension.postgres;

import static org.knime.database.driver.URLTemplate.NAME_DEFAULT;

import java.util.Properties;

import org.knime.database.DBType;
import org.knime.database.KNIMEDBProperties;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.driver.URLTemplate;
import org.knime.database.driver.URLTemplates;
import org.knime.database.extension.AbstractDriverLocator;

/**
 * Class providing information about the Postgres driver for fetching the driver over extension point
 *
 * @author Viktor Buria, KNIME AG, Zurich, Switzerland
 */
public class PostgresDriverLocator extends AbstractDriverLocator {

    /**
     * Default Constructor
     */
    public PostgresDriverLocator() {
        super(KNIMEDBProperties.DEFAULT_PROPERTIES, new JdbcProperties(new Properties()));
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
