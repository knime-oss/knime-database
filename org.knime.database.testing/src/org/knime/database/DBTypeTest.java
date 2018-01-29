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

@SuppressWarnings("javadoc")
public class DBTypeTest {

    @Test
    public void shouldPresentAnyDBType_whenInputIsNull() {
        //when
        final Set<DBType> dbTypes = DBType.parseDBTypesString(null);

        //Then
        Assert.assertThat(dbTypes, Matchers.contains(DBType.ANY));
    }

    @Test
    public void shouldPresentAnyDBType_whenInputIsEmpty() {
        //when
        final Set<DBType> dbTypes = DBType.parseDBTypesString("");

        //Then
        Assert.assertThat(dbTypes, Matchers.contains(DBType.ANY));
    }

    @Test
    public void canParseSingleDBType() {
        //when
        final Set<DBType> dbTypes = DBType.parseDBTypesString("oracle");

        //Then
        Assert.assertThat(dbTypes, Matchers.contains(DBType.ORACLE));
    }

    @Test
    public void canParseManyDBTypes() {
        //when
        final Set<DBType> dbTypes = DBType.parseDBTypesString("h2,postgres");

        //Then
        Assert.assertThat(dbTypes, Matchers.containsInAnyOrder(DBType.H2, DBType.POSTGRES));
    }

    @Test
    public void canAcceptWhitespaces_whenParseValidInput() {
        //when
        final Set<DBType> dbTypes = DBType.parseDBTypesString(" h2,   oracle  ");

        //Then
        Assert.assertThat(dbTypes, Matchers.containsInAnyOrder(DBType.H2, DBType.ORACLE));
    }

}
