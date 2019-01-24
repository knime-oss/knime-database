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

package org.knime.database.connection.logger;

import static org.junit.Assert.assertThat;

import java.math.BigDecimal;
import java.util.Map;

import org.hamcrest.Matchers;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

/**
 * @author Viktor Buria
 */
@SuppressWarnings("javadoc")
public class MethodCallTest {

    @Rule
    public MockitoRule m_mockitoRule = MockitoJUnit.rule();

    @Rule
    public final ExpectedException m_thrown = ExpectedException.none();

    @Mock
    private Loggable m_loggable;

    private MethodCall m_methodCall;

    @Before
    public void setUp() {
        m_methodCall = new MethodCall(m_loggable, "some name");
    }

    @Test
    @SuppressWarnings("unused")
    public void shouldThrowException_whenMethodNameIsBlank() {
        //expect
        m_thrown.expect(IllegalArgumentException.class);
        m_thrown.expectMessage("Method name is blank.");

        //when
        new MethodCall(m_loggable, "");
    }

    @Test
    public void shouldThrowException_whenParameterKeyIsBlank() {
        //expect
        m_thrown.expect(IllegalArgumentException.class);
        m_thrown.expectMessage("Parameter key is blank.");

        //when
        m_methodCall.addParameter("", null);
    }

    @Test
    public void shouldThrowException_whenParameterKeyAlreadyExists() {
        //given
        m_methodCall.addParameter("key1", null);

        //expect
        m_thrown.expect(IllegalArgumentException.class);
        m_thrown.expectMessage("Parameter key1 already exists.");

        //when
        m_methodCall.addParameter("key1", null);
    }

    @Test
    public void canReturnParameterValueAsSQLReplacement_whenParameterHasKEYSQL() {
        //given
        m_methodCall.addParameter(MethodCall.KEY_SQL, "some SQL string");

        //when
        final Map<String, String> parameters = m_methodCall.getAsStringParameters();
        assertThat(parameters.get(MethodCall.KEY_SQL), Matchers.is("<SQL>"));
    }

    @Test
    public void parameterCanStoreNullValue() {
        //given
        m_methodCall.addParameter("key1", null);

        //when
        final Map<String, String> parameters = m_methodCall.getAsStringParameters();
        assertThat(parameters.get("key1"), Matchers.nullValue());
    }

    @Test
    public void parameterCanStoreIntArray() {
        //given
        m_methodCall.addParameter("key1", new int[]{1, 2, 3});

        //when
        final Map<String, String> parameters = m_methodCall.getAsStringParameters();
        assertThat(parameters.get("key1"), Matchers.is("[1, 2, 3]"));
    }

    @Test
    public void parameterCanStoreStringArray() {
        //given
        m_methodCall.addParameter("key1", new String[]{"one", "two"});

        //when
        final Map<String, String> parameters = m_methodCall.getAsStringParameters();
        assertThat(parameters.get("key1"), Matchers.is("[one, two]"));
    }

    @Test
    public void parameterCanStoreAnyObject() {
        //given
        m_methodCall.addParameter("key1", new BigDecimal(123));

        //when
        final Map<String, String> parameters = m_methodCall.getAsStringParameters();
        assertThat(parameters.get("key1"), Matchers.is("123"));
    }

}
