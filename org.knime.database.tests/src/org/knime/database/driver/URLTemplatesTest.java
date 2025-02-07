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
package org.knime.database.driver;

import static java.util.Collections.unmodifiableMap;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;
import static org.knime.database.driver.URLTemplates.resolveDriverUrl;

import java.util.HashMap;
import java.util.Map;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.knime.database.util.BlankTokenValueException;
import org.knime.database.util.NestedTokenException;
import org.knime.database.util.NoSuchTokenException;

@SuppressWarnings("javadoc")
public class URLTemplatesTest {

    private static final Map<String, String> CONDITION_VARIABLE_VALUES;
    static {
        final Map<String, String> conditionVariableValues = new HashMap<>();
        conditionVariableValues.put("value0", "false");
        conditionVariableValues.put("value1", "true");
        conditionVariableValues.put("value2", "");
        CONDITION_VARIABLE_VALUES = unmodifiableMap(conditionVariableValues);
    }

    private static final Map<String, String> TOKEN_REPLACEMENTS;
    static {
        final Map<String, String> tokenReplacements = new HashMap<>();
        tokenReplacements.put("host", "localhost");
        tokenReplacements.put("port", "80");
        tokenReplacements.put("database", "sample");
        tokenReplacements.put("empty", "");
        tokenReplacements.put("whitespace", "\t");
        TOKEN_REPLACEMENTS = unmodifiableMap(tokenReplacements);
    }

    @Rule
    public ExpectedException m_expectedException = ExpectedException.none();

    @Test
    public void canResolveDriverUrls() throws Exception {
        // Given
        final String conditionalTemplate = "jdbc:mydb://<host>:[value0=true?<port>][value1=true?81]/<database>";
        // When - then
        assertThat(
            resolveDriverUrl("jdbc:mydb://<host>:<port>/<database>", CONDITION_VARIABLE_VALUES, TOKEN_REPLACEMENTS),
            is(equalTo("jdbc:mydb://localhost:80/sample")));
        assertThat(resolveDriverUrl("jdbc:mydb://<host>:<port>/<database>[empty]", CONDITION_VARIABLE_VALUES,
            TOKEN_REPLACEMENTS), is(equalTo("jdbc:mydb://localhost:80/sample")));
        assertThat(resolveDriverUrl(conditionalTemplate, CONDITION_VARIABLE_VALUES, TOKEN_REPLACEMENTS),
            is(equalTo("jdbc:mydb://localhost:81/sample")));
        final Map<String, String> inverseConditionVariableValues = new HashMap<>(CONDITION_VARIABLE_VALUES);
        inverseConditionVariableValues.put("value0", CONDITION_VARIABLE_VALUES.get("value1"));
        inverseConditionVariableValues.put("value1", CONDITION_VARIABLE_VALUES.get("value0"));
        assertThat(resolveDriverUrl(conditionalTemplate, inverseConditionVariableValues, TOKEN_REPLACEMENTS),
            is(equalTo("jdbc:mydb://localhost:80/sample")));
        assertThat(resolveDriverUrl("jdbc:mydb://<host>:<port>[value0?/<database>]", CONDITION_VARIABLE_VALUES,
            TOKEN_REPLACEMENTS), is(equalTo("jdbc:mydb://localhost:80/sample")));
        assertThat(resolveDriverUrl("jdbc:mydb://<host>:<port>[value2?/<database>]", CONDITION_VARIABLE_VALUES,
            TOKEN_REPLACEMENTS), is(equalTo("jdbc:mydb://localhost:80")));
        assertThat(resolveDriverUrl("jdbc:mydb://<host>:<port>[value2=?/<database>]", CONDITION_VARIABLE_VALUES,
            TOKEN_REPLACEMENTS), is(equalTo("jdbc:mydb://localhost:80/sample")));
    }

    @Test
    public void emptyMandatoryTokenValue() throws Exception {
        // Expect
        m_expectedException.expect(BlankTokenValueException.class);
        m_expectedException.expectMessage(is(equalTo("The token (empty) cannot be replaced with an empty value.")));
        m_expectedException.expect(hasProperty("token", equalTo("empty")));
        // When
        resolveDriverUrl("jdbc:mydb://<host>:<port>/<empty>", CONDITION_VARIABLE_VALUES, TOKEN_REPLACEMENTS);
    }

    @Test
    public void invalidConditionToken() throws Exception {
        // Expect
        m_expectedException.expect(NoSuchTokenException.class);
        m_expectedException.expectMessage(is(equalTo("The variable name (maybe empty) is not a valid reference in a"
            + " condition (maybe empty=?) of the driver URL template: \"jdbc:mydb://<host>:<port>/[maybe empty=?]\"")));
        m_expectedException.expect(hasProperty("token", equalTo("maybe empty")));
        // When
        resolveDriverUrl("jdbc:mydb://<host>:<port>/[maybe empty=?]", CONDITION_VARIABLE_VALUES, TOKEN_REPLACEMENTS);
    }

    @Test
    public void invalidExistenceConditionToken() throws Exception {
        // Expect
        m_expectedException.expect(NoSuchTokenException.class);
        m_expectedException.expectMessage(is(equalTo("The variable name (optional) is not a valid reference in a"
            + " condition (optional?) of the driver URL template: \"jdbc:mydb://<host>:<port>/[optional?]\"")));
        m_expectedException.expect(hasProperty("token", equalTo("optional")));
        // When
        resolveDriverUrl("jdbc:mydb://<host>:<port>/[optional?]", CONDITION_VARIABLE_VALUES, TOKEN_REPLACEMENTS);
    }

    @Test
    public void invalidToken() throws Exception {
        // Expect
        m_expectedException.expect(NoSuchTokenException.class);
        m_expectedException.expectMessage(is(equalTo("The token (value3) does not have a replacement.")));
        m_expectedException.expect(hasProperty("token", equalTo("value3")));
        // When
        resolveDriverUrl("jdbc:mydb://<host>:<port>/<value3>", CONDITION_VARIABLE_VALUES, TOKEN_REPLACEMENTS);
    }

    @Test
    public void tooDeepNesting() throws Exception {
        // Expect
        m_expectedException.expect(NestedTokenException.class);
        m_expectedException.expectMessage(
            is(equalTo("A token was found in the processed string after the allowed number of iterations (1):"
                + " \"jdbc:mydb://<host>:<port>/[value1=true?/<database>]<database>\"")));
        m_expectedException.expect(hasProperty("token", equalTo("value1=true")));
        // When
        resolveDriverUrl("jdbc:mydb://<host>:<port>/[value1=true?[value0?/<database>]]<database>",
            CONDITION_VARIABLE_VALUES, TOKEN_REPLACEMENTS);
    }

    @Test
    public void whitespaceOnlyMandatoryTokenValue() throws Exception {
        // Expect
        m_expectedException.expect(BlankTokenValueException.class);
        m_expectedException.expectMessage(is(equalTo("The token (whitespace) cannot be replaced with a blank value.")));
        m_expectedException.expect(hasProperty("token", equalTo("whitespace")));
        // When
        resolveDriverUrl("jdbc:mydb://<host>:<port>/<whitespace>", CONDITION_VARIABLE_VALUES, TOKEN_REPLACEMENTS);
    }

}
