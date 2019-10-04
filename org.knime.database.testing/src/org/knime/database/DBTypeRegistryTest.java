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

package org.knime.database;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.assertTrue;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.database.UrlTemplateValidator.UrlTemplateExample;
import org.knime.database.testing.framework.AbstractTest;

@SuppressWarnings("javadoc")
public class DBTypeRegistryTest extends AbstractTest {
    @Rule
    public ExpectedException m_expectedException = ExpectedException.none();

    @Test
    public void canRegisterExtensions() {
        // when
        final Collection<DBType> dbTypes = DBTypeRegistry.getInstance().getRegisteredDBTypes();
        // then
        assertThat(dbTypes, hasSize(10));
        final Set<String> dbTypeIds = dbTypes.stream().map(DBType::getId).collect(Collectors.toSet());
        assertThat(dbTypeIds, containsInAnyOrder("default", "h2", "mssqlserver", "mysql", "postgres", "sqlite", "db2",
            "oracle", "msaccess", "bigquery"));
    }

    @Test
    public void canRetrieveRegisteredDBTypeById() {
        // when
        final Optional<DBType> dbType = DBTypeRegistry.getInstance().getRegisteredDBType("postgres");
        // then
        assertThat(dbType, is(notNullValue()));
        assertTrue(dbType.isPresent());
        assertThat(dbType.get().getId(), is(equalTo("postgres")));
        assertThat(dbType.get().getName(), is(equalTo("PostgreSQL")));
    }

    @Test
    public void canRetrieveRegisteredDBTypeWithUrlTemplateValidator() {
        // when
        final Optional<DBType> optionalDbType = DBTypeRegistry.getInstance().getRegisteredDBType("postgres");
        // then
        assertThat(optionalDbType, is(notNullValue()));
        assertThat(optionalDbType.isPresent(), is(true));
        final DBType dbType = optionalDbType.get();
        assertThat(dbType.getId(), is(equalTo("postgres")));
        assertThat(dbType.getName(), is(equalTo("PostgreSQL")));
        final Optional<UrlTemplateValidator> optionalUrlTemplateValidator = dbType.getUrlTemplateValidator();
        assertThat(optionalUrlTemplateValidator, is(notNullValue()));
        assertThat(optionalUrlTemplateValidator.isPresent(), is(true));
        final UrlTemplateValidator urlTemplateValidator = optionalUrlTemplateValidator.get();
        final List<UrlTemplateExample> urlTemplateExamples = urlTemplateValidator.getExamples();
        assertThat(urlTemplateExamples, is(notNullValue()));
        assertThat(urlTemplateExamples, hasSize(1));
        final UrlTemplateExample urlTemplateExample = urlTemplateExamples.get(0);
        assertThat(urlTemplateExample, is(notNullValue()));
        assertThat(urlTemplateExample.getTitle(), is(equalTo("")));
        assertThat(urlTemplateExample.getTemplate(), is(equalTo("jdbc:postgresql://<host>:<port>/[database]")));
    }

    @Test
    public void shouldReturnEmpty_whenAskedForRegisteredWithUnegisteredId() {
        // when
        final Optional<DBType> dbType = DBTypeRegistry.getInstance().getRegisteredDBType("Not a registered ID.");
        // then
        assertFalse(dbType.isPresent());
    }

    @Test
    public void shouldReturnNonEmpty_whenAskedForRegisteredOrUnregisteredWithRegisteredId() {
        // when
        final DBType dbType = DBTypeRegistry.getInstance().getRegisteredOrUnregisteredDBType("postgres");
        // then
        assertThat(dbType, is(notNullValue()));
        assertThat(dbType.getId(), is(equalTo("postgres")));
        assertThat(dbType.getName(), is(equalTo("PostgreSQL")));
        assertTrue(dbType == DBTypeRegistry.getInstance().getRegisteredDBType("postgres").get());
    }

    @Test
    public void shouldReturnNonEmpty_whenAskedForRegisteredOrUnregisteredWithUnregisteredId() {
        // when
        final DBType dbType = DBTypeRegistry.getInstance().getRegisteredOrUnregisteredDBType("Not a registered ID.");
        // then
        assertThat(dbType, is(notNullValue()));
        assertThat(dbType.getId(), is(equalTo("Not a registered ID.")));
        assertThat(dbType.getName(), is(equalTo("Not a registered ID.")));
        assertThat(dbType.getDescription(), is(nullValue()));
    }

    @Test
    public void shouldReturnNonEmpty_whenAskedForUnregisteredWithUnregisteredId() {
        // when
        final DBType dbType = DBTypeRegistry.getInstance().getUnregisteredDBType("Not a registered ID.");
        // then
        assertThat(dbType, is(notNullValue()));
        assertThat(dbType.getId(), is(equalTo("Not a registered ID.")));
        assertThat(dbType.getName(), is(equalTo("Not a registered ID.")));
        assertThat(dbType.getDescription(), is(nullValue()));
    }

    @Test
    public void shouldThrowException_whenAskedForUnregisteredWithRegisteredId() {
        m_expectedException.expect(IllegalArgumentException.class);
        m_expectedException.expectMessage(is(
            "id has already been registered. Use getRegisteredDBType to acquire the corresponding DBType object: postgres"));
        // when
        DBTypeRegistry.getInstance().getUnregisteredDBType("postgres");
    }
}
