package org.knime.database.extension.h2;

import static org.knime.database.driver.URLTemplate.NAME_DEFAULT;

import java.util.Properties;

import org.knime.database.DBType;
import org.knime.database.connection.JdbcProperties;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.driver.AbstractDriverLocator;
import org.knime.database.driver.URLTemplate;
import org.knime.database.driver.URLTemplates;

/**
 * This class contains a H2 driver definition. The definition will be used by Eclipse extensions API to create a
 * database driver instance.
 *
 * @author Viktor Buria, KNIME
 */
public class H2DriverLocator extends AbstractDriverLocator {

    /**
     * Default Constructor.
     */
    public H2DriverLocator() {
        super(DBConnectionManager.getAttributes(), new JdbcProperties(new Properties()));
    }

    @Override
    public String getDriverName() {
        return "H2 driver";
    }

    @Override
    public String[] getDriverFiles() {
        return null;
    }

    @Override
    public String getDriverClassName() {
        return "org.h2.Driver";
    }

    @Override
    public DBType getDBType() {
        return DBType.H2;
    }

    @Override
    public URLTemplates getURLTemplates() {
        return new URLTemplates(new URLTemplate("Dev", "jdbc:h2:mem:test"),
            new URLTemplate(NAME_DEFAULT, "jdbc:h2:tcp://<host>:9092/<database_name>"));

    }

}
