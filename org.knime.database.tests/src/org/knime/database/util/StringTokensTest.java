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
package org.knime.database.util;

import static java.util.Collections.singletonMap;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;
import static org.knime.database.util.StringTokens.replaceAllTokens;

import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

@SuppressWarnings("javadoc")
public class StringTokensTest {

    private static final String TOKEN_REGEX_SIMPLE = "<([^<>]*)>";

    @Test
    public void canReplaceAllTokens() throws Exception {
        // Given
        final Map<String, String> replacements = new HashMap<>();
        replacements.put("first", "0");
        replacements.put("second", "1");
        // When - then
        assertThat(replaceAllTokens("A string without any tokens.", TOKEN_REGEX_SIMPLE, replacements, false),
            is(equalTo("A string without any tokens.")));
        assertThat(replaceAllTokens("<first> + <second> = <second>", TOKEN_REGEX_SIMPLE, replacements, false),
            is(equalTo("0 + 1 = 1")));
        assertThat(replaceAllTokens("{first} * {first} + {second} * {second} = {second}", "\\{([^\\{\\}]*)\\}",
            replacements, false), is(equalTo("0 * 0 + 1 * 1 = 1")));
        assertThat(replaceAllTokens("[first] * [first] + [second] * [second] = [second]", "\\[([^\\[\\]]*)\\]",
            replacements, false), is(equalTo("0 * 0 + 1 * 1 = 1")));
        assertThat(replaceAllTokens("<second> * <first> = 0", TOKEN_REGEX_SIMPLE, replacements, false),
            is(equalTo("1 * 0 = 0")));
        assertThat(replaceAllTokens("2 * <first> = <first>", TOKEN_REGEX_SIMPLE, replacements, false),
            is(equalTo("2 * 0 = 0")));
        assertThat(replaceAllTokens("0 / <first> is not defined.", TOKEN_REGEX_SIMPLE, replacements, false),
            is(equalTo("0 / 0 is not defined.")));
        assertThat(replaceAllTokens("<>? <>!", TOKEN_REGEX_SIMPLE,
            singletonMap("", "Empty tokens can be replaced, too"), false),
            is(equalTo("Empty tokens can be replaced, too? Empty tokens can be replaced, too!")));
    }

}
