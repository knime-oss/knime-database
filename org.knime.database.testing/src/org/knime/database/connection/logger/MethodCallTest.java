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
        final Map<String, String> paramiters = m_methodCall.getAsStringParameters();
        assertThat(paramiters.get(MethodCall.KEY_SQL), Matchers.is("<SQL>"));
    }

    @Test
    public void paramiterCanStoreNullValue() {
        //given
        m_methodCall.addParameter("key1", null);

        //when
        final Map<String, String> paramiters = m_methodCall.getAsStringParameters();
        assertThat(paramiters.get("key1"), Matchers.nullValue());
    }

    @Test
    public void paramiterCanStoreIntArray() {
        //given
        m_methodCall.addParameter("key1", new int[]{1, 2, 3});

        //when
        final Map<String, String> paramiters = m_methodCall.getAsStringParameters();
        assertThat(paramiters.get("key1"), Matchers.is("[1, 2, 3]"));
    }

    @Test
    public void paramiterCanStoreStringArray() {
        //given
        m_methodCall.addParameter("key1", new String[]{"one", "two"});

        //when
        final Map<String, String> paramiters = m_methodCall.getAsStringParameters();
        assertThat(paramiters.get("key1"), Matchers.is("[one, two]"));
    }

    @Test
    public void paramiterCanStoreAnyObject() {
        //given
        m_methodCall.addParameter("key1", new BigDecimal(123));

        //when
        final Map<String, String> paramiters = m_methodCall.getAsStringParameters();
        assertThat(paramiters.get("key1"), Matchers.is("123"));
    }

}
