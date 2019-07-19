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

package org.knime.database.driver;

import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;
import static org.knime.database.util.StringTokens.replaceAllTokens;

import java.util.Map;

import org.knime.database.util.BlankTokenValueException;
import org.knime.database.util.NoSuchTokenException;
import org.knime.database.util.StringTokenException;

/**
 * Static utility methods for working with driver URL templates.
 *
 * @author Noemi Balassa
 */
public final class URLTemplates {

    /**
     * The name of the <em>database</em> (name/ID) URL template variable.
     */
    public static final String VARIABLE_NAME_DATABASE = "database";

    /**
     * The name of the <em>file</em> URL template variable.
     */
    public static final String VARIABLE_NAME_FILE = "file";

    /**
     * The name of the <em>host</em> URL template variable.
     */
    public static final String VARIABLE_NAME_HOST = "host";

    /**
     * The name of the <em>location</em> URL template variable.
     */
    public static final String VARIABLE_NAME_LOCATION = "location";

    /**
     * The name of the <em>port</em> URL template variable.
     */
    public static final String VARIABLE_NAME_PORT = "port";

    /**
     * Resolves a driver URL from a template.
     * <p>
     * The same variable mapping may be used as the argument for both {@code variableValues} and
     * {@code tokenReplacements}. The two parameters make it possible to limit what purposes certain variables or tokens
     * can be used for.
     * </p>
     *
     * @param template the template of the driver URL. It may contain conditional tokens, e.g.
     *            {@code [variable name=required value?content to keep only if the condition is true]}, and simple
     *            tokens, e.g. {@code <token name>}. Conditional tokens may contain simple tokens in their content, e.g.
     *            {@code [variable name=required value?content including <token name>]}.
     * @param variableValues the values associated with the variable names that can be used in conditions.
     * @param tokenReplacements the values associated with the names that can be used as simple tokens.
     * @return the resolved driver URL.
     * @throws BlankTokenValueException if {@code replacementOptional} is {@code false} and a token's replacement is
     *             blank.
     * @throws NoSuchTokenException if a token is not present in the replacement or variable mapping.
     * @throws StringTokenException if the same kind of tokens (conditional, optional, or mandatory) are nested or a
     *             different token-related error occurs.
     */
    public static String resolveDriverUrl(final CharSequence template, final Map<String, String> variableValues,
        final Map<String, String> tokenReplacements) throws StringTokenException {
        requireNonNull(template, "template");
        requireNonNull(variableValues, "variableValues");
        requireNonNull(tokenReplacements, "tokenReplacements");
        final String variableNameRegex = "[a-zA-Z0-9\\-_ ]*";
        // Process conditional tokens
        final String optionalTemplate = replaceAllTokens(template,
            "\\[(" + variableNameRegex + "(?:=[^\\[\\]\\?]*)?)\\?((?:[^\\[\\]]*|\\[" + variableNameRegex + "\\])*)\\]",
            1, (token, content) -> {
                final int operatorIndex = token.indexOf('=');
                final boolean presenceTest = operatorIndex < 0;
                final String variableName = presenceTest ? token : token.substring(0, operatorIndex);
                final String actualVariableValue = variableValues.get(variableName);
                if (actualVariableValue == null) {
                    throw new NoSuchTokenException(variableName, "The variable name (" + variableName
                        + ") is not a valid reference in the driver URL template: \"" + template + '"');
                }
                return (presenceTest ? !isBlank(actualVariableValue) // Some non-blank value is sufficient.
                    : token.substring(operatorIndex + 1) // The exact value is required.
                        .equals(actualVariableValue)) // Forced line break.
                            ? content.get() // The regular expression ensures that there is some non-null content.
                            : ""; // The whole token is removed.
            });
        // Process simple optional tokens
        final String unconditionalTemplate =
            replaceAllTokens(optionalTemplate, "\\[(" + variableNameRegex + ")\\]", tokenReplacements, true);
        // Process simple mandatory tokens
        final String result =
            replaceAllTokens(unconditionalTemplate, "<(" + variableNameRegex + ")>", tokenReplacements, false);
        return result;
    }

    private URLTemplates() {
        throw new UnsupportedOperationException();
    }

}
