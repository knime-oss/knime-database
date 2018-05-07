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

package org.knime.database;

import java.util.Set;

import org.hamcrest.Matchers;
import org.junit.Assert;
import org.junit.Test;
import org.knime.database.extension.h2.H2;
import org.knime.database.extension.oracle.Oracle;
import org.knime.database.extension.postgres.Postgres;

@SuppressWarnings("javadoc")
public class DBTypesTest {

    @Test
    public void shouldBeEmpty_whenInputIsNull() {
        //when
        final Set<DBType> dbTypes = DBTypes.parseDBTypesString(null);

        //Then
        Assert.assertThat(dbTypes, Matchers.empty());
    }

    @Test
    public void shouldBeEmpty_whenInputIsEmpty() {
        //when
        final Set<DBType> dbTypes = DBTypes.parseDBTypesString("");

        //Then
        Assert.assertThat(dbTypes, Matchers.empty());
    }

    @Test
    public void canParseSingleDBType() {
        //when
        final Set<DBType> dbTypes = DBTypes.parseDBTypesString("oracle");

        //Then
        Assert.assertThat(dbTypes, Matchers.contains(Oracle.DB_TYPE));
    }

    @Test
    public void canParseManyDBTypes() {
        //when
        final Set<DBType> dbTypes = DBTypes.parseDBTypesString("h2,postgres");

        //Then
        Assert.assertThat(dbTypes, Matchers.containsInAnyOrder(H2.DB_TYPE, Postgres.DB_TYPE));
    }

    @Test
    public void canAcceptWhitespaces_whenParseValidInput() {
        //when
        final Set<DBType> dbTypes = DBTypes.parseDBTypesString(" h2,   oracle  ");

        //Then
        Assert.assertThat(dbTypes, Matchers.containsInAnyOrder(H2.DB_TYPE, Oracle.DB_TYPE));
    }

}
