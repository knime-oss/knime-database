/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.node.connector;

import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertTrue;
import static org.knime.database.node.TestConstants.TEST_DB_TYPE;
import static org.knime.database.node.TestConstants.TEST_DIALECT;
import static org.knime.database.node.TestConstants.TEST_DRIVER;
import static org.knime.database.node.TestConstants.TEST_JDBC_URL;

import java.io.Serializable;
import java.util.Collection;

import org.junit.Test;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.database.attribute.Attribute;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;
import org.knime.database.node.TestConstants;
import org.knime.database.util.DerivableProperties;

@SuppressWarnings("javadoc")
public class DBSessionSettingsTest {
    private static final String TEST_ATTRIBUTE_VALUE = "dummy";

    private static DBSessionSettings createValidSessionSettings() {
        final DBSessionSettings sessionSettings = new DBSessionSettings();
        sessionSettings.setDBType(TEST_DB_TYPE.getId());
        sessionSettings.setDialect(TEST_DIALECT);
        sessionSettings.setDriver(TEST_DRIVER);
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

        final DBSessionSettings actualSessionSettings = new DBSessionSettings();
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
        sessionSettings.validateSettings(nodeSettings, TestConstants.EMPTY_VARIABLE_CONTEXT,
            DerivableProperties.INCLUDING_EXTERNAL_RESOURCES);
    }

    @Test(expected = InvalidSettingsException.class)
    public void shouldThrowException_whenDBTypeIsInvalid() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();
        sessionSettings.setDBType("invalid db type");

        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // when
        sessionSettings.validateSettings(nodeSettings, TestConstants.EMPTY_VARIABLE_CONTEXT,
            DerivableProperties.INCLUDING_EXTERNAL_RESOURCES);
    }

    @Test(expected = InvalidSettingsException.class)
    public void shouldThrowException_whenDriverIdIsInvalid() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();
        sessionSettings.setDriver("driver ID is invalid");

        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // when
        sessionSettings.validateSettings(nodeSettings, TestConstants.EMPTY_VARIABLE_CONTEXT,
            DerivableProperties.INCLUDING_EXTERNAL_RESOURCES);
    }

    @Test(expected = InvalidSettingsException.class)
    public void shouldThrowException_whenUrlIsInvalid() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();
        sessionSettings.setDBUrl("");

        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // when
        sessionSettings.validateSettings(nodeSettings, TestConstants.EMPTY_VARIABLE_CONTEXT,
            DerivableProperties.INCLUDING_EXTERNAL_RESOURCES);
    }

}
