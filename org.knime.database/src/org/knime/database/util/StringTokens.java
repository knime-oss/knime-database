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
package org.knime.database.util;

import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;

import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Static utility methods for working with tokens in strings.
 *
 * @author Noemi Balassa
 */
public final class StringTokens {
    /**
     * Replaces all the tokens in a character sequence.
     *
     * @param input the input character sequence.
     * @param tokenRegex the regular expression that identifies the tokens, and optionally their contents, in the input.
     * @param allowedIterations the number of times the token matching is to be repeated. A value greater than {@code 1}
     *            may be used if {@code tokenRegex} makes it possible to nest tokens or the replacements may contain
     *            tokens. An exception is thrown if the number of iterations is exceeded.
     * @param replacementFunction the function that accepts the found token's name, its optional content, and returns
     *            the replacement of the token.
     * @return the processed string with all the tokens replaced.
     * @throws NestedTokenException if tokens are still found after the allowed number of matching iterations.
     * @throws StringTokenException if an error occurs during the replacement of the tokens.
     */
    public static String replaceAllTokens(final CharSequence input, final String tokenRegex,
        final int allowedIterations,
        final ThrowingBiFunction<String, Optional<String>, String, StringTokenException> replacementFunction)
        throws StringTokenException {
        requireNonNull(input, "input");
        final Pattern tokenPattern = Pattern.compile(requireNonNull(tokenRegex, "tokenRegex"));
        Matcher tokenMatcher = tokenPattern.matcher(input);
        final int groupCount = tokenMatcher.groupCount();
        if (groupCount < 1) {
            throw new IllegalArgumentException("tokenRegex must contain a capturing group for the token.");
        } else if (groupCount > 2) {
            throw new IllegalArgumentException("tokenRegex contains " + groupCount + " capturing groups. At most 2"
                + " capturing groups are allowed: the first for the token and the second for the token's content.");
        }
        final boolean mayHaveContent = groupCount == 2;
        if (allowedIterations < 1) {
            throw new IllegalArgumentException("allowedIterations must not be less than 1.");
        }
        requireNonNull(replacementFunction, "replacementFunction");
        StringBuilder buffer = new StringBuilder(input);
        StringBuilder intermediateBuffer = new StringBuilder(buffer.length());
        int iteration = 0;
        for (; iteration < allowedIterations; ++iteration, tokenMatcher = tokenPattern.matcher(buffer)) {
            if (!tokenMatcher.find()) {
                break;
            }
            int endIndex = 0;
            do {
                intermediateBuffer.append(buffer, endIndex, tokenMatcher.start());
                endIndex = tokenMatcher.end();
                intermediateBuffer.append(replacementFunction.apply(tokenMatcher.group(1),
                    mayHaveContent ? Optional.ofNullable(tokenMatcher.group(2)) : Optional.empty()));
            } while (tokenMatcher.find());
            intermediateBuffer.append(buffer, endIndex, buffer.length());
            // Swap
            final StringBuilder temporaryBuffer = buffer;
            buffer = intermediateBuffer;
            temporaryBuffer.setLength(0);
            intermediateBuffer = temporaryBuffer;
        }
        if (iteration == allowedIterations) {
            tokenMatcher = tokenPattern.matcher(buffer);
            if (tokenMatcher.find()) {
                throw new NestedTokenException(tokenMatcher.group(1),
                    "A token was found in the processed string after the allowed number of iterations ("
                        + allowedIterations + "): \"" + buffer + '"');
            }
        }
        return buffer.toString();
    }

    /**
     * Replaces all the tokens in a character sequence. Unlike when using the
     * {@link #replaceAllTokens(CharSequence, String, int, ThrowingBiFunction)} method, it is not possible to process
     * any content associated with a token. If any content is extracted by the token regular expression from the input,
     * an exception is thrown.
     *
     * @param input the input character sequence.
     * @param tokenRegex the regular expression that identifies the tokens in the input.
     * @param replacements the mapping of token names to their replacement values.
     * @param replacementOptional the indicator of whether blank replacement values are to be accepted.
     * @return the processed string with all the tokens replaced.
     * @throws BlankTokenValueException if {@code replacementOptional} is {@code false} and a token's replacement is
     *             blank.
     * @throws NestedTokenException if tokens are still found after the first and only matching iteration.
     * @throws NoSuchTokenException if a token is not present in the replacement mapping.
     * @throws StringTokenException if tokens are nested or a different token-related error occurs.
     */
    public static String replaceAllTokens(final CharSequence input, final String tokenRegex,
        final Map<String, String> replacements, final boolean replacementOptional) throws StringTokenException {
        requireNonNull(input, "input");
        requireNonNull(tokenRegex, "tokenRegex");
        requireNonNull(replacements, "replacements");
        return replaceAllTokens(input, tokenRegex, 1, (token, content) -> {
            if (content.isPresent()) {
                throw new IllegalArgumentException(
                    "The token \"" + token + "\" has content : \"" + content.get() + '"');
            }
            final String replacement = replacements.get(token);
            if (replacement == null) {
                throw new NoSuchTokenException(token, "The token (" + token + ") does not have a replacement.");
            } else if (!replacementOptional && isBlank(replacement)) {
                throw new BlankTokenValueException(token, "The token (" + token + ") cannot be replaced with a"
                    + (replacement.isEmpty() ? "n empty" : " blank") + " value.");
            }
            return replacement;
        });
    }

    private StringTokens() {
        throw new UnsupportedOperationException();
    }
}
