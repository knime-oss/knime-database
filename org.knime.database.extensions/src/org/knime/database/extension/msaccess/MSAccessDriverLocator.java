package org.knime.database.extension.msaccess;

import static org.knime.database.driver.URLTemplate.NAME_DEFAULT;

import org.knime.database.DBType;
import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.connection.impl.DBConnectionManagerAttributes;
import org.knime.database.driver.AbstractDriverLocator;
import org.knime.database.driver.URLTemplate;
import org.knime.database.driver.URLTemplates;
import org.knime.database.util.DerivableProperties;
import org.knime.database.util.DerivableProperties.ValueType;

/**
 * This class contains a MS Access driver definition. The definition will be used by Eclipse extensions API to create a
 * database driver instance.
 *
 * @author Gal Rubinstein
 *
 */
public class MSAccessDriverLocator extends AbstractDriverLocator {

    /**Driver id. */
    public static final String DRIVER_ID = "msaccess";

    /**
     * Attribute that contains the query for validating that a connection is usable.
     */
    public static final Attribute<String> ATTRIBUTE_VALIDATION_QUERY;

    /**
     * The {@link AttributeCollection} {@linkplain #getAttributes() of} MSAccess drivers.
     */
    public static final AttributeCollection ATTRIBUTES;

    /**
     * Attribute that contains the JDBC properties.
     */
    public static final Attribute<DerivableProperties> ATTRIBUTE_JDBC_PROPERTIES;

    static {
        final AttributeCollection.Builder builder =
            AttributeCollection.builder(DBConnectionManagerAttributes.getAttributes());
        ATTRIBUTE_VALIDATION_QUERY = builder.add(Accessibility.EDITABLE,
            DBConnectionManagerAttributes.ATTRIBUTE_VALIDATION_QUERY, "SELECT 0 FROM DUAL");
        final DerivableProperties jdbcProperties = new DerivableProperties();
        jdbcProperties.setDerivableProperty("memory", ValueType.LITERAL, "true");
        jdbcProperties.setDerivableProperty("newDatabaseVersion", ValueType.LITERAL, "V2016");
        ATTRIBUTE_JDBC_PROPERTIES = builder.add(Accessibility.EDITABLE,
            DBConnectionManagerAttributes.ATTRIBUTE_JDBC_PROPERTIES, jdbcProperties);
        ATTRIBUTES = builder.build();
    }

    /**
     * Constructor for {@link MSAccessDriverLocator}.
     */
    public MSAccessDriverLocator() {
        super(ATTRIBUTES);
    }

    @Override
    public String getDriverId() {
        return DRIVER_ID;
    }

    @Override
    public String getDriverName() {
        return "Microsoft Access";
    }

    @Override
    public String[] getDriverFiles() {
        return new String[]{"lib/msaccess/ucanaccess-4.0.4.jar", "lib/msaccess/hsqldb-2.3.1.jar",
            "lib/msaccess/jackcess-2.1.11.jar", "lib/msaccess/commons-lang-2.6.jar",
            "lib/msaccess/commons-logging-1.1.3.jar"};
    }

    @Override
    public String getDriverClassName() {
        return "net.ucanaccess.jdbc.UcanaccessDriver";
    }

    @Override
    public DBType getDBType() {
        return MSAccess.DB_TYPE;
    }

    @Override
    public URLTemplates getURLTemplates() {
        return new URLTemplates(new URLTemplate(NAME_DEFAULT, "jdbc:ucanaccess://<database_name>"));
    }

}
