package org.knime.database.extension.postgres;

import static org.knime.database.driver.URLTemplate.NAME_DEFAULT;

import org.knime.database.DBType;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.connection.impl.DBConnectionManagerAttributes;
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

    /**Driver id. */
    public static final String DRIVER_ID = "PostgreSQL";

    /**
     * Attribute that contains the query for validating that a connection is usable.
     */
    public static final Attribute<String> ATTRIBUTE_VALIDATION_QUERY;

    /**
     * The {@link AttributeCollection} {@linkplain #getAttributes() of} PostgreSQL drivers.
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
     * Default Constructor.
     */
    public PostgresDriverLocator() {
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
        return new String[]{"lib/postgresql/postgresql-42.2.2.jar"};
    }

    @Override
    public String getDriverClassName() {
        return "org.postgresql.Driver";
    }

    @Override
    public DBType getDBType() {
        return Postgres.DB_TYPE;
    }

    @Override
    public URLTemplates getURLTemplates() {
        return new URLTemplates(new URLTemplate(NAME_DEFAULT, "jdbc:postgresql://<host>:5432/<database_name>"));
    }
}
