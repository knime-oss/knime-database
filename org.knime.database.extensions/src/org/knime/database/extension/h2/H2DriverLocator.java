package org.knime.database.extension.h2;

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
 * This class contains a H2 driver definition. The definition will be used by Eclipse extensions API to create a
 * database driver instance.
 *
 * @author Viktor Buria, KNIME
 */
public class H2DriverLocator extends AbstractDriverLocator {
    /**Driver id. */
    public static final String DRIVER_ID = "H2";

    /**
     * Attribute that contains the query for validating that a connection is usable.
     */
    public static final Attribute<String> ATTRIBUTE_VALIDATION_QUERY;

    /**
     * The {@link AttributeCollection} {@linkplain #getAttributes() of} H2 drivers.
     */
    public static final AttributeCollection ATTRIBUTES;

    static {
        final AttributeCollection.Builder builder = AttributeCollection.builder(
            DBConnectionManagerAttributes.getAttributes());
        ATTRIBUTE_VALIDATION_QUERY =
            builder.add(Accessibility.EDITABLE, DBConnectionManagerAttributes.ATTRIBUTE_VALIDATION_QUERY, "SELECT 0");
        ATTRIBUTES = builder.build();
    }

    /**
     * Default Constructor.
     */
    public H2DriverLocator() {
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
        return null;
    }

    @Override
    public String getDriverClassName() {
        return "org.h2.Driver";
    }

    @Override
    public DBType getDBType() {
        return H2.DB_TYPE;
    }

    @Override
    public URLTemplates getURLTemplates() {
        return new URLTemplates(new URLTemplate("Dev", "jdbc:h2:mem:test"),
            new URLTemplate(NAME_DEFAULT, "jdbc:h2:tcp://<host>:9092/<database_name>"));
    }
}
