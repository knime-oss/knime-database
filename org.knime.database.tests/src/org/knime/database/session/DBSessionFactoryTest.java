/*
 * ------------------------------------------------------------------------
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
 * ------------------------------------------------------------------------
 */
package org.knime.database.session;

import static java.util.Collections.emptyMap;
import static java.util.Objects.requireNonNull;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;
import static org.junit.Assume.assumeTrue;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_FETCH_SIZE;
import static org.knime.database.connection.DBConnectionManagerAttributes.ATTRIBUTE_JDBC_PROPERTIES;
import static org.knime.database.testing.framework.DBSessionTestHelper.EMPTY_VARIABLE_CONTEXT;
import static org.knime.database.testing.framework.DatabaseRegistry.getFirstAvailableDatabaseOf;
import static org.knime.database.testing.framework.util.DBTestHelper.EXECUTION_MONITOR;

import java.io.Serializable;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Optional;
import java.util.Properties;

import org.eclipse.core.runtime.preferences.DefaultScope;
import org.eclipse.core.runtime.preferences.IScopeContext;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.junit.AfterClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.core.node.defaultnodesettings.SettingsModelAuthentication.AuthenticationType;
import org.knime.core.util.Version;
import org.knime.database.attribute.AttributeValueRepository;
import org.knime.database.connection.DBConnectionController;
import org.knime.database.connection.UserDBConnectionController;
import org.knime.database.driver.DBDriverDefinition;
import org.knime.database.driver.DBDriverDefinition.Origin;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.session.impl.DBSessionFactory;
import org.knime.database.session.impl.DefaultDBSessionInformation;
import org.knime.database.testing.framework.AbstractTest;
import org.knime.database.testing.framework.Database;
import org.knime.database.util.DerivableProperties;
import org.osgi.service.prefs.Preferences;

/**
 * Database session creation tests.
 *
 * @author Noemi Balassa
 */
@SuppressWarnings("javadoc")
public class DBSessionFactoryTest extends AbstractTest {
    private static DBSessionInformation createSessionInformation(final Database<?> database,
        final DBDriverDefinition driverDefinition) {
        return createSessionInformation(database, driverDefinition, emptyMap());
    }

    private static DBSessionInformation createSessionInformation(final Database<?> database,
        final DBDriverDefinition driverDefinition, final Map<String, ? extends Serializable> attributeValues) {
        requireNonNull(database, "database");
        requireNonNull(driverDefinition, "driverDefinition");
        final DBConnectionController connectionController = new UserDBConnectionController(database.getUrl(),
            AuthenticationType.USER_PWD, database.getUser(), database.getPassword(), null, null);
        return new DefaultDBSessionInformation(database.getType(), database.getDialect(), driverDefinition,
            connectionController, attributeValues);
    }

    private static final String DELEGATION_UID_PROPERTY = "DelegationUID";
    @Rule
    public final ExpectedException m_expectedException = ExpectedException.none();
    @Test
    public void shouldThrowIllegalArgumentException_whenDriverCannotBeFound() throws Exception {
        // Given
        final Optional<Database<?>> db = getFirstAvailableDatabaseOf(H2.DB_TYPE);
        assumeTrue(db.isPresent());
        final Database<?> database = db.get();
        final DBDriverDefinition driverDefinition = new DBDriverDefinition("missing", "Missing", new Version(1, 0, 0),
            "no.such.ClassExists", H2.DB_TYPE, "", Origin.CONFIG);
        final DBSessionInformation sessionInformation = createSessionInformation(database, driverDefinition);
        // Expect
        m_expectedException.expect(IllegalArgumentException.class);
        m_expectedException.expectMessage(is("Database driver could not be found: \"missing\""));
        // When
        try (CloseableDBSession session =
            DBSessionFactory.create(sessionInformation, EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR)) {
            // Nothing to do.
        }
    }

    @Test
    public void shouldThrowIllegalArgumentException_whenDriverIsNotCompatible() throws Exception {
        // Given
        final Optional<Database<?>> h2 = getFirstAvailableDatabaseOf(H2.DB_TYPE);
        assumeTrue(h2.isPresent());
        final Optional<Database<?>> sqLite = getFirstAvailableDatabaseOf(SQLite.DB_TYPE);
        assumeTrue(sqLite.isPresent());
        final Database<?> h2Database = h2.get();
        final Database<?> sqLiteDatabase = sqLite.get();
        final DBDriverDefinition h2DriverDefinition = h2Database.getDriver().getDriverDefinition();
        final DBSessionInformation sessionInformation = createSessionInformation(sqLiteDatabase, h2DriverDefinition);
        // Expect
        m_expectedException.expect(IllegalArgumentException.class);
        m_expectedException
            .expectMessage(is("Database driver \"" + h2DriverDefinition.getId()
                + "\" is not compatible with the database type \"SQLite\"."));
        // When
        try (CloseableDBSession session =
            DBSessionFactory.create(sessionInformation, EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR)) {
            // Nothing to do.
        }
    }

    @Test
    public void shouldUseAdditionalDriverAttributeValues() throws Exception {
        // Given default attribute values
        final Optional<Database<?>> h2 = getFirstAvailableDatabaseOf(H2.DB_TYPE);
        assumeTrue(h2.isPresent());
        final Database<?> h2Database = h2.get();
        final DBDriverDefinition h2DriverDefinition = h2Database.getDriver().getDriverDefinition();
        final DBSessionInformation sessionInformation = createSessionInformation(h2Database, h2DriverDefinition);

        final Integer defaultValue = ATTRIBUTE_FETCH_SIZE.getDefaultValue();
        // Then
        try (CloseableDBSession session =
            DBSessionFactory.create(sessionInformation, EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR)) {
            final AttributeValueRepository valueRepository = session.getAttributeValues();
            final Integer actualValue = valueRepository.get(ATTRIBUTE_FETCH_SIZE);
            assertEquals(defaultValue, actualValue);
        }

        // Given user attribute values that overrides the default value
        final Integer userValue = 9999999;
        final DBSessionInformation userSessionInformation =
            createSessionInformation(h2Database, h2DriverDefinition, Map.of(ATTRIBUTE_FETCH_SIZE.getId(), userValue));
        // Then
        try (CloseableDBSession session =
            DBSessionFactory.create(userSessionInformation, EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR)) {
            final AttributeValueRepository valueRepository = session.getAttributeValues();
            final Integer actualValue = valueRepository.get(ATTRIBUTE_FETCH_SIZE);
            assertNotEquals(defaultValue, actualValue);
            assertEquals(userValue, actualValue);
        }

        //Given preference default scope values that overrides the user value
        final Integer preferenceDefaultValue = -123456789;
        setAdditionalDriverAttributeValues(DefaultScope.INSTANCE,
            Map.of(h2DriverDefinition.getId(), Map.of(ATTRIBUTE_FETCH_SIZE.getId(), preferenceDefaultValue)));
        // Then
        try (CloseableDBSession session =
            DBSessionFactory.create(userSessionInformation, EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR)) {
            final AttributeValueRepository valueRepository = session.getAttributeValues();
            final Integer actualValue = valueRepository.get(ATTRIBUTE_FETCH_SIZE);
            assertNotEquals(defaultValue, actualValue);
            assertNotEquals(userValue, actualValue);
            assertEquals(preferenceDefaultValue, actualValue);
        }

        //Given preference instance scope values that overwrites the default scope preferences from before
        final Integer preferenceInstanceValue = -987654321;
        setAdditionalDriverAttributeValues(InstanceScope.INSTANCE,
            Map.of(h2DriverDefinition.getId(), Map.of(ATTRIBUTE_FETCH_SIZE.getId(), preferenceInstanceValue)));
        // Then
        try (CloseableDBSession session =
            DBSessionFactory.create(userSessionInformation, EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR)) {
            final AttributeValueRepository valueRepository = session.getAttributeValues();
            final Integer actualValue = valueRepository.get(ATTRIBUTE_FETCH_SIZE);
            assertNotEquals(defaultValue, actualValue);
            assertNotEquals(userValue, actualValue);
            assertNotEquals(preferenceDefaultValue, actualValue);
            assertEquals(preferenceInstanceValue, actualValue);
        }
    }

    @Test
    public void shouldUseReservedDriverAttributeEntryKeys() throws Exception {
        // Given default attribute values
        final Optional<Database<?>> h2 = getFirstAvailableDatabaseOf(H2.DB_TYPE);
        assumeTrue(h2.isPresent());
        final Database<?> h2Database = h2.get();
        final DBDriverDefinition h2DriverDefinition = h2Database.getDriver().getDriverDefinition();

        final Properties props = new Properties();
        props.put(DELEGATION_UID_PROPERTY, "userDelegationUID");
        final DerivableProperties userValue = new DerivableProperties(props);
        final DBSessionInformation userSessionInformation = createSessionInformation(h2Database, h2DriverDefinition,
            Map.of(ATTRIBUTE_JDBC_PROPERTIES.getId(), userValue));
        // Then should work since we haven't set the attribute as reserved
        try (CloseableDBSession session =
            DBSessionFactory.create(userSessionInformation, EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR)) {
            assertNotNull(session);
        }

        //Set the flag to true in default scope
        setReservedDriverAttributeEntryKeys(DefaultScope.INSTANCE, Map.of(h2DriverDefinition.getId(),
            Map.of(ATTRIBUTE_JDBC_PROPERTIES.getId(), Map.of(DELEGATION_UID_PROPERTY, true))));
        // Then should work since we haven't set the attribute as user value
        final DBSessionInformation sessionInformation = createSessionInformation(h2Database, h2DriverDefinition);
        try (CloseableDBSession session =
            DBSessionFactory.create(sessionInformation, EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR)) {
            assertNotNull(session);
        }
        // Then should fail when using the user session
        try (CloseableDBSession session =
            DBSessionFactory.create(userSessionInformation, EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR)) {
            //this should fail
            fail("Using reserved keyword should fail");
        } catch (IllegalStateException ex) {
            assertEquals(ex.getMessage(), "An attribute value contains a reserved key.");
        }

        //Set the flag for default scope to false
        setReservedDriverAttributeEntryKeys(DefaultScope.INSTANCE, Map.of(h2DriverDefinition.getId(),
            Map.of(ATTRIBUTE_JDBC_PROPERTIES.getId(), Map.of(DELEGATION_UID_PROPERTY, false))));
        // Then should work again since we have set the flag to false
        try (CloseableDBSession session =
            DBSessionFactory.create(userSessionInformation, EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR)) {
            assertNotNull(session);
        }

        //Set the flag for instance scope to true
        setReservedDriverAttributeEntryKeys(InstanceScope.INSTANCE, Map.of(h2DriverDefinition.getId(),
            Map.of(ATTRIBUTE_JDBC_PROPERTIES.getId(), Map.of(DELEGATION_UID_PROPERTY, true))));
        //Expected since we set the flag in instance scope to true which should overwrite the default scope value
        m_expectedException.expect(IllegalStateException.class);
        m_expectedException.expectMessage(is("An attribute value contains a reserved key."));
        // When
        try (CloseableDBSession session =
            DBSessionFactory.create(userSessionInformation, EMPTY_VARIABLE_CONTEXT, EXECUTION_MONITOR)) {
            fail("Using reserved keyword should fail");
        }
    }

    private static void setAdditionalDriverAttributeValues(final IScopeContext instance,
        final Map<String, Map<String, Serializable>> driverAttributeValues) throws Exception {
        //access that private static field via reflection
        final Field field = DBDriverRegistry.class.getDeclaredField("PREFERENCE_PATH_ADDITIONAL_ATTRIBUTES");
        field.setAccessible(true); // Suppress Java language access checking
        // Remove "final" modifier
        final Field modifiersField = Field.class.getDeclaredField("modifiers");
        modifiersField.setAccessible(true);
        modifiersField.setInt(field, field.getModifiers() & ~Modifier.FINAL);
        // Get value
        final String driverNodePath = (String)field.get(null);
        final Preferences node = instance.getNode(DBDriverRegistry.getDriversNodeQualifier());
        if (node != null) {
            for (Entry<String, Map<String, Serializable>> e : driverAttributeValues.entrySet()) {
                final String driverId = e.getKey();
                final Preferences driverNode = node.node(driverId);

                final Preferences additionalAttributesNode = driverNode.node(driverNodePath);
                final Map<String, Serializable> attributeMap = e.getValue();
                for (Entry<String, Serializable> a : attributeMap.entrySet()) {
                    final String attributeId = a.getKey();
                    final Serializable value = a.getValue();
                    final Preferences typeNode = additionalAttributesNode.node(value.getClass().getTypeName());
                    final Preferences attributeNode = typeNode.node(attributeId);
                    attributeNode.put("value", value.toString());
                }
            }
        }

        //force reload of the preferences!!!
        DBDriverRegistry.getInstance().registerUserDrivers();
    }

    private static void setReservedDriverAttributeEntryKeys(final IScopeContext instance,
        final Map<String, Map<String, Map<String, Boolean>>> map) throws Exception {
        //access that private static field via reflection
        final Field field = DBDriverRegistry.class.getDeclaredField("PREFERENCE_PATH_RESERVED_ATTRIBUTES");
        field.setAccessible(true); // Suppress Java language access checking
        // Remove "final" modifier
        final Field modifiersField = Field.class.getDeclaredField("modifiers");
        modifiersField.setAccessible(true);
        modifiersField.setInt(field, field.getModifiers() & ~Modifier.FINAL);
        // Get value
        final String driverNodePath = (String)field.get(null);
        final Preferences node = instance.getNode(DBDriverRegistry.getDriversNodeQualifier());
        if (node != null) {
            for (Entry<String, Map<String, Map<String, Boolean>>> e : map.entrySet()) {
                final String driverId = e.getKey();
                final Preferences driverNode = node.node(driverId);

                final Preferences reservedAttributesNode = driverNode.node(driverNodePath);

                for (Entry<String, Map<String, Boolean>> entryKey : e.getValue().entrySet()) {
                    //use the wildcard key set loader
                    final Preferences typeNode = reservedAttributesNode.node("*");
                    final Preferences attributeNode = typeNode.node(entryKey.getKey());
                    for (Entry<String, Boolean> key : entryKey.getValue().entrySet()) {
                        attributeNode.putBoolean(key.getKey(), key.getValue());
                    }
                }
            }
        }

        //force reload of the preferences!!!
        DBDriverRegistry.getInstance().registerUserDrivers();
    }

    @AfterClass
    public static void cleanUp() throws Exception {
        //reset all preferences
        final Optional<Database<?>> h2 = getFirstAvailableDatabaseOf(H2.DB_TYPE);
        assumeTrue(h2.isPresent());
        final Database<?> h2Database = h2.get();
        final DBDriverDefinition h2DriverDefinition = h2Database.getDriver().getDriverDefinition();
        final Integer defaultValue = ATTRIBUTE_FETCH_SIZE.getDefaultValue();
        setAdditionalDriverAttributeValues(DefaultScope.INSTANCE,
            Map.of(h2DriverDefinition.getId(), Map.of(ATTRIBUTE_FETCH_SIZE.getId(), defaultValue)));
        setAdditionalDriverAttributeValues(InstanceScope.INSTANCE,
            Map.of(h2DriverDefinition.getId(), Map.of(ATTRIBUTE_FETCH_SIZE.getId(), defaultValue)));


        //Set the flag for default scope to false
        setReservedDriverAttributeEntryKeys(DefaultScope.INSTANCE, Map.of(h2DriverDefinition.getId(),
            Map.of(ATTRIBUTE_JDBC_PROPERTIES.getId(), Map.of(DELEGATION_UID_PROPERTY, false))));
        //Set the flag for instance scope to true
        setReservedDriverAttributeEntryKeys(InstanceScope.INSTANCE, Map.of(h2DriverDefinition.getId(),
            Map.of(ATTRIBUTE_JDBC_PROPERTIES.getId(), Map.of(DELEGATION_UID_PROPERTY, false))));
    }

}
