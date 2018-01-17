package org.knime.database.agent.postgres;

import static org.knime.database.api.agent.driver.URLTemplate.NAME_DEFAULT;

import java.util.Properties;

import org.knime.database.agent.AbstractDriverLocator;
import org.knime.database.api.DBType;
import org.knime.database.api.agent.KNIMEDBProperties;
import org.knime.database.api.agent.connection.JdbcProperties;
import org.knime.database.api.agent.driver.URLTemplate;
import org.knime.database.api.agent.driver.URLTemplates;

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
