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
 *
 * History
 *   Aug 29, 2018 (Viktor Buria): created
 */
package org.knime.database.agent.rowfilter.panel.fetch;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Contains possible values from a database and provides support for the data fetching cancellation.
 *
 * @author Viktor Buria
 */
public final class PossibleValues {

    private final List<String> m_values;

    private final boolean m_canceled;

    private final boolean m_error;

    private final String m_errorMessage;

    /**
     * Factory method to construct a container object with the values.
     *
     * @param values the {@link List} of values to store
     * @return the {@link PossibleValues}
     */
    public static PossibleValues withValues(final List<String> values) {
        return new PossibleValues(Objects.requireNonNull(values, "values"), false, false, null);
    }

    /**
     * Factory method to construct a container object with the operation canceled state.
     *
     * @return the {@link PossibleValues}
     */
    public static PossibleValues canceled() {
        return new PossibleValues(null, true, false, null);
    }

    /**
     * Factory method to construct a container object with an error.
     *
     * @param errorMessage the error message
     * @return the {@link PossibleValues}
     */
    public static PossibleValues withError(final String errorMessage) {
        return new PossibleValues(null, false, true, errorMessage);
    }

    private PossibleValues(final List<String> values, final boolean canceled, final boolean error,
        final String errorMessage) {
        m_values = values;
        m_canceled = canceled;
        m_error = error;
        m_errorMessage = errorMessage;
    }

    /**
     * Gest possible values if any.
     *
     * @return the {@link Optional} container object with values
     */
    public Optional<List<String>> getValues() {
        return Optional.ofNullable(m_values);
    }

    /**
     * Returns state of the cancellation process.
     *
     * @return {@code true} if operation was canceled, {@code false} otherwise.
     */
    public boolean isCanceled() {
        return m_canceled;
    }

    /**
     * Returns state of the fetching process.
     *
     * @return {@code true} if operation has an error, {@code false} otherwise.
     */
    public boolean hasError() {
        return m_error;
    }

    /**
     * Gets an error message if any.
     *
     * @return the error message; could be {@code null}.
     */
    public String getErrorMessage() {
        return m_errorMessage;
    }

}
