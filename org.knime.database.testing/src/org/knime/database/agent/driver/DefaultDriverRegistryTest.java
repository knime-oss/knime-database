/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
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

package org.knime.database.agent.driver;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.notNullValue;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.Assert;
import org.junit.Test;
import org.knime.database.DBType;
import org.knime.database.driver.impl.DefaultDriverRegistry;

@SuppressWarnings("javadoc")
public class DefaultDriverRegistryTest {

    @Test
    @SuppressWarnings("boxing")
    public void canRetrieveRegisteredDBTypes() {
        // given
        final DefaultDriverRegistry driverRegistry = DefaultDriverRegistry.getInstance();

        // when
        final List<DBType> dbTypes = driverRegistry.getRegisteredDBTypes();

        // then
        Assert.assertThat(dbTypes, notNullValue());
        Assert.assertThat(dbTypes.size(), greaterThan(1));
        final Set<String> types = dbTypes.stream().map(DBType::getName).collect(Collectors.toSet());
        Assert.assertThat(types, hasItems("h2", "sqllite"));
    }

}
