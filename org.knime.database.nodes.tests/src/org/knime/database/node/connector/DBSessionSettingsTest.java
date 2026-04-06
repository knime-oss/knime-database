/*
 * ------------------------------------------------------------------------
 *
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
 * ---------------------------------------------------------------------
 */

package org.knime.database.node.connector;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.Assert.assertTrue;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.knime.database.node.TestConstants.TEST_DB_TYPE;
import static org.knime.database.node.TestConstants.TEST_DIALECT;
import static org.knime.database.node.TestConstants.TEST_DRIVER;
import static org.knime.database.node.TestConstants.TEST_JDBC_URL;

import java.io.Serializable;
import java.util.Collection;

import org.junit.jupiter.api.Test;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.database.DBTypeRegistry;
import org.knime.database.attribute.Attribute;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.driver.DBDriverRegistry;
import org.knime.database.driver.DBDriverWrapper;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.node.TestConstants;
import org.knime.database.node.connector.generic.DBConnectorSettings;

@SuppressWarnings("javadoc")
public class DBSessionSettingsTest {
    private static final String TEST_ATTRIBUTE_VALUE = "dummy";

    private static DBConnectorSettings createValidSessionSettings() {
        final DBConnectorSettings sessionSettings = new DBConnectorSettings();
        sessionSettings.setDBType(TEST_DB_TYPE.getId());
        sessionSettings.setDialect(TEST_DIALECT);
        sessionSettings.setDriver(TEST_DRIVER);
        sessionSettings.setUseLatestDriver(false);
        sessionSettings.setDBUrl(TEST_JDBC_URL);
        final Collection<Attribute<?>> attributes = SQL92DBSQLDialect.ATTRIBUTES.getEditableAttributes();
        final Attribute<String> attribute =
            getAttribute(SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY, attributes);
        attribute.setValue(TEST_ATTRIBUTE_VALUE, Attribute.InvalidValueAction.THROW_EXCEPTION);
        assert attribute.isDefaultValueDifferent() : "Unexpected default value.";
        sessionSettings.transferAttributeValuesIn(attributes);
        return sessionSettings;
    }

    private static <T extends Serializable> Attribute<T> getAttribute(final Attribute<T> attribute,
        final Collection<Attribute<?>> attributes) {
        final String attributeId = attribute.getId();
        final Attribute<?> found =
            attributes.stream().filter(a -> attributeId.equals(a.getId())).findFirst().orElse(null);
        @SuppressWarnings("unchecked") // Checked at runtime before the cast.
        final Attribute<T> result =
            found == null || attribute.getValueType() == found.getValueType() ? (Attribute<T>)found : null;
        return result;
    }

    @Test
    public void canSaveAndLoadSettings() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();

        // when
        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        final DBConnectorSettings actualSessionSettings = new DBConnectorSettings();
        actualSessionSettings.loadValidatedSettingsFrom(nodeSettings);

        // then
        assertThat(actualSessionSettings.getDBType(), is(sessionSettings.getDBType()));
        assertThat(actualSessionSettings.getDialect(), is(sessionSettings.getDialect()));
        assertThat(actualSessionSettings.getDriver(), is(sessionSettings.getDriver()));
        assertThat(actualSessionSettings.getDBUrl(), is(sessionSettings.getDBUrl()));
        final Collection<Attribute<?>> attributes = SQL92DBSQLDialect.ATTRIBUTES.getEditableAttributes();
        actualSessionSettings.transferAttributeValuesOut(attributes);
        final Attribute<String> attribute =
            getAttribute(SQL92DBSQLDialect.ATTRIBUTE_SYNTAX_CREATE_TABLE_TEMPORARY, attributes);
        assertTrue(attribute.isDefaultValueDifferent());
        assertThat(attribute.getValue(), is(TEST_ATTRIBUTE_VALUE));
    }

    @Test
    public void canValidateSettings() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();
        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // when
        sessionSettings.loadSettingsFrom(nodeSettings);
        sessionSettings.validate(TestConstants.EMPTY_VARIABLE_CONTEXT);
    }

    @Test
    public void canValidateNodeSettings() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();
        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // when
        sessionSettings.validateSettings(nodeSettings);
    }

    @Test
    public void returnLatestDriver_andDriverIdIsInvalid() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();
        sessionSettings.setDriver("driver ID is invalid");
        sessionSettings.setUseLatestDriver(true);

        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // when
        sessionSettings.loadSettingsFrom(nodeSettings);
        sessionSettings.validate(TestConstants.EMPTY_VARIABLE_CONTEXT);

        // then
        final DBDriverWrapper latestDriver = DBDriverRegistry.getInstance().getLatestDriver(
            DBTypeRegistry.getInstance().getRegisteredDBType(sessionSettings.getDBType()).orElseThrow());
        assertEquals(latestDriver.getDriverDefinition().getId(), sessionSettings.getDriver());

    }

    @Test
    public void shouldThrowException_whenDbTypeIsInvalid() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();
        sessionSettings.setDBType("invalid db type");

        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // when
        sessionSettings.loadSettingsFrom(nodeSettings);

        assertThrows(InvalidSettingsException.class,
            () -> sessionSettings.validate(TestConstants.EMPTY_VARIABLE_CONTEXT));

    }

    @Test
    public void shouldThrowException_whenNodeSettingsDbTypeIsInvalid() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();
        sessionSettings.setDBType("invalid db type");

        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // validateSettings passes: "invalid db type" is non-blank; registry checks deferred to configure time (AP-22158)
        assertDoesNotThrow(() -> sessionSettings.validateSettings(nodeSettings),
            "validateSettings should pass for non-blank DB type ID");
        // validate(VariableContext) fails at configure time: "invalid db type" is not a registered DB type
        assertThrows(InvalidSettingsException.class,
            () -> sessionSettings.validate(TestConstants.EMPTY_VARIABLE_CONTEXT),
            "validate should fail when DB type is not registered");
    }

    @Test
    public void shouldThrowException_whenDriverIdIsInvalid() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();
        sessionSettings.setDriver("driver ID is invalid");

        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // when
        sessionSettings.loadSettingsFrom(nodeSettings);

        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> sessionSettings.validate(TestConstants.EMPTY_VARIABLE_CONTEXT));

        // then
        assertEquals("Could not find the [driver ID is invalid] database driver.", exception.getMessage(),
            "Should have the correct exception message");
    }

    @Test
    public void shouldThrowException_whenNodeSettingsDriverIdIsInvalid() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();
        sessionSettings.setDriver("driver ID is invalid");

        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // validateSettings passes: "driver ID is invalid" is non-blank; registry checks deferred to configure time (AP-22158)
        assertDoesNotThrow(() -> sessionSettings.validateSettings(nodeSettings),
            "validateSettings should pass for non-blank driver ID");
        // validate(VariableContext) fails at configure time: driver ID is not found in the registry
        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> sessionSettings.validate(TestConstants.EMPTY_VARIABLE_CONTEXT),
            "validate should fail when driver ID is not registered");
        assertEquals("Could not find the [driver ID is invalid] database driver.", exception.getMessage(),
            "Should have the correct exception message");
    }

    @Test
    public void shouldThrowException_whenDriverIsIncompatible() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();
        final String sqliteDriverId =
                DBDriverRegistry.getInstance().getLatestDriver(SQLite.DB_TYPE).getDriverDefinition().getId();
        sessionSettings.setDriver(sqliteDriverId);

        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // when
        sessionSettings.loadSettingsFrom(nodeSettings);

        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> sessionSettings.validate(TestConstants.EMPTY_VARIABLE_CONTEXT));

        // then
        assertEquals(
            String.format("The [%s] database driver is not compatible with the [H2] database type.", sqliteDriverId),
            exception.getMessage(), "Should have the correct exception message");
    }

    @Test
    public void shouldThrowException_whenNodeSettingsDriverIsIncompatible() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();
        final String sqliteDriverId =
                DBDriverRegistry.getInstance().getLatestDriver(SQLite.DB_TYPE).getDriverDefinition().getId();
        sessionSettings.setDriver(sqliteDriverId);

        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // validateSettings passes: sqliteDriverId is non-blank; compatibility checks deferred to configure time (AP-22158)
        assertDoesNotThrow(() -> sessionSettings.validateSettings(nodeSettings),
            "validateSettings should pass for non-blank driver ID");
        // validate(VariableContext) fails at configure time: SQLite driver is incompatible with H2 DB type
        InvalidSettingsException exception = assertThrows(InvalidSettingsException.class,
            () -> sessionSettings.validate(TestConstants.EMPTY_VARIABLE_CONTEXT),
            "validate should fail when driver is incompatible with DB type");
        assertEquals(
            String.format("The [%s] database driver is not compatible with the [H2] database type.", sqliteDriverId),
            exception.getMessage(), "Should have the correct exception message");
    }

    @Test
    public void shouldThrowException_whenUrlIsInvalid() throws InvalidSettingsException {
        // given
        final DBConnectorSettings sessionSettings = createValidSessionSettings();
        sessionSettings.setDBUrl("");

        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // when
        ((DBSessionSettings)sessionSettings).loadSettingsFrom(nodeSettings);
        assertThrows(InvalidSettingsException.class,
            () -> sessionSettings.validate(TestConstants.EMPTY_VARIABLE_CONTEXT));
    }

    @Test
    public void shouldThrowException_whenNodeSettingsUrlIsInvalid() throws InvalidSettingsException {
        // given
        final DBConnectorSettings sessionSettings = createValidSessionSettings();
        sessionSettings.setDBUrl("");

        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // when
        assertThrows(InvalidSettingsException.class, () -> sessionSettings.validateSettings(nodeSettings));
    }

}
