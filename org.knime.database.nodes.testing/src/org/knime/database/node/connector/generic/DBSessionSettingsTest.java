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
import org.knime.database.api.DBDialect;
import org.knime.database.api.DBType;
import org.knime.database.api.agent.KNIMEDBProperties;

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
        assertThat(actualSessionSettings.getDBTypeName(), is(sessionSettings.getDBTypeName()));
        assertThat(actualSessionSettings.getDBDialectName(), is(sessionSettings.getDBDialectName()));
        assertThat(actualSessionSettings.getDriverName(), is(sessionSettings.getDriverName()));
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
        sessionSettings.setDBTypeName("invalid db type");

        final NodeSettings nodeSettings = new NodeSettings("node_settings");
        sessionSettings.saveSettingsTo(nodeSettings);

        // when
        sessionSettings.validateSettings(nodeSettings);
    }

    @Test(expected = InvalidSettingsException.class)
    public void shouldThrowException_whenDriverNameIsInvalid() throws InvalidSettingsException {
        // given
        final DBSessionSettings sessionSettings = createValidSessionSettings();
        sessionSettings.setDriverName("invalid driver");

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
        sessionSettings.setDBTypeName(DBType.H2.getName());
        sessionSettings.setDBDialectName(DBDialect.SQL_92.getName());
        sessionSettings.setDriverName("H2 driver");
        sessionSettings.setDBUrl("jdbc:h2:mem:test");
        sessionSettings.setJdbcProperties(Collections.singletonMap("jdbc_key", "jdbc_value"));
        sessionSettings.setAdvancedProperties(KNIMEDBProperties.DEFAULT_PROPERTIES.asMap());
        return sessionSettings;
    }

}
