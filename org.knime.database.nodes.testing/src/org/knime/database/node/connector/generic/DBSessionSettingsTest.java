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

package org.knime.database.node.connector.generic;

import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;

import java.util.Collections;

import org.junit.Test;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettings;
import org.knime.database.DBType;
import org.knime.database.KNIMEDBProperties;
import org.knime.database.dialect.impl.SQL92DBSQLDialect;

@SuppressWarnings("javadoc")
public class DBSessionSettingsTest {

    @Test
    public void canSaveAndLoadSettings() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();

        // when
        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        final DBSessionSettings actualSessionSettings = new DBSessionSettings();
        actualSessionSettings.loadSettingsFrom(nodeSettings);

        // then
        assertThat(actualSessionSettings.getDBType(), is(sessionSettings.getDBType()));
        assertThat(actualSessionSettings.getDialect(), is(sessionSettings.getDialect()));
        assertThat(actualSessionSettings.getDriver(), is(sessionSettings.getDriver()));
        assertThat(actualSessionSettings.getDBUrl(), is(sessionSettings.getDBUrl()));
        assertThat(actualSessionSettings.getJdbcProperties(), is(sessionSettings.getJdbcProperties()));
        assertThat(actualSessionSettings.getAdvancedProperties(), is(sessionSettings.getAdvancedProperties()));
    }

    @Test
    public void canValidateSettings() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();
        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // when
        sessionSettings.validateSettings(nodeSettings);
    }

    @Test(expected = InvalidSettingsException.class)
    public void shouldThrowException_whenDBTypeIsInvalid() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();
        sessionSettings.setDBType("invalid db type");

        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // when
        sessionSettings.validateSettings(nodeSettings);
    }

    @Test(expected = InvalidSettingsException.class)
    public void shouldThrowException_whenDriverNameIsInvalid() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();
        sessionSettings.setDriver("invalid driver");

        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // when
        sessionSettings.validateSettings(nodeSettings);
    }

    @Test(expected = InvalidSettingsException.class)
    public void shouldThrowException_whenUrlIsInvalid() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();
        sessionSettings.setDBUrl("");

        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // when
        sessionSettings.validateSettings(nodeSettings);
    }

    @Test(expected = InvalidSettingsException.class)
    public void shouldThrowException_whenAdvancedParametersAreInvalid() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();
        sessionSettings.setAdvancedProperties(Collections.emptyMap());

        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // when
        sessionSettings.validateSettings(nodeSettings);
    }

    private DBSessionSettings createValidSessionSettings() {
        final DBSessionSettings sessionSettings = new DBSessionSettings();
        sessionSettings.setDBType(DBType.H2.getName());
        sessionSettings.setDialect(SQL92DBSQLDialect.getInstance().getName());
        sessionSettings.setDriver("H2 driver");
        sessionSettings.setDBUrl("jdbc:h2:mem:test");
        sessionSettings.setJdbcProperties(Collections.singletonMap("jdbc_key", "jdbc_value"));
        sessionSettings.setAdvancedProperties(KNIMEDBProperties.DEFAULT_PROPERTIES.asMap());
        return sessionSettings;
    }

}
