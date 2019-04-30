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
package org.knime.node.workflow.migration;

import static java.util.Objects.requireNonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;

/**
 * A message pertaining to the workflow migration process.
 *
 * @param <T> the type of the migration model element the message is associated with.
 * @author Noemi Balassa
 */
public class MigrationMessage<T> {
    /**
     * The severity of a workflow migration message.
     *
     * @author Noemi Balassa
     */
    public enum Severity {
            /**
             * The severity of an information message.
             */
            INFORMATION,
            /**
             * The severity of a warning message.
             */
            WARNING,
    }

    private final T m_relatedElement;

    private final Severity m_severity;

    private final String m_text;

    /**
     * Constructs a {@link MigrationMessage} object.
     *
     * @param relatedElement the migration model element associated with the message.
     * @param severity the severity of the message.
     * @param text the text of the message.
     * @throws IllegalArgumentException if {@code text} is blank.
     * @throws NullPointerException if {@code relatedElement}, {@code severity}, or {@code text} is {@code null}.
     */
    public MigrationMessage(final T relatedElement, final Severity severity, final String text) {
        m_relatedElement = requireNonNull(relatedElement, "relatedElement");
        m_severity = requireNonNull(severity, "severity");
        if (isBlank(requireNonNull(text, "text"))) {
            throw new IllegalArgumentException("text must not be blank.");
        }
        m_text = text;
    }

    /**
     * Gets the migration model element this message is associated with.
     *
     * @return an object of type {@link MigrationMessage T}.
     */
    public T getRelatedElement() {
        return m_relatedElement;
    }

    /**
     * Gets the severity of this message.
     *
     * @return a {@link Severity} constant.
     */
    public Severity getSeverity() {
        return m_severity;
    }

    /**
     * Gets the text of this message.
     *
     * @return a {@link String} object.
     */
    public String getText() {
        return m_text;
    }
}
