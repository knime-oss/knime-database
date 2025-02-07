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

package org.knime.database.testing.framework.util;

import java.util.Objects;
import java.util.function.Predicate;

import org.knime.core.node.CanceledExecutionException;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.stubbing.Answer;

/**
 * Utility methods for testing with specific execution monitor behaviors.
 * 
 * @author Noemi Balassa
 */
public final class ExecutionMonitors {
    private static class CanceledExecutionExceptionAfterTheNthCallAnswer implements Answer<Void> {
        private volatile boolean m_aboveThreshold;

        private volatile int m_counter;

        private final Predicate<InvocationOnMock> m_predicate;

        private final int m_threshold;

        CanceledExecutionExceptionAfterTheNthCallAnswer(final Predicate<InvocationOnMock> predicate,
            final int threshold) {
            m_predicate = Objects.requireNonNull(predicate, "predicate");
            if (threshold < 0) {
                throw new IllegalArgumentException("threshold must not be negative.");
            }
            m_threshold = threshold;
        }

        @Override
        public Void answer(final InvocationOnMock invocation) throws Throwable {
            if (!m_predicate.test(invocation)) {
                return null;
            }
            if (!m_aboveThreshold) {
                synchronized (this) {
                    if (!m_aboveThreshold) {
                        if (++m_counter > m_threshold) {
                            m_aboveThreshold = true;
                        } else {
                            return null;
                        }
                    }
                }
            }
            throw new CanceledExecutionException();
        }
    }

    /**
     * Creates a {@link Predicate} testing that it is called on the same thread it is created on by this method.
     * 
     * @return a {@link Predicate} that tests being called on the same thread it was created on by this method.
     */
    public static Predicate<InvocationOnMock> calledOnCurrentThread() {
        final Thread currentThread = Thread.currentThread();
        return invocation -> Thread.currentThread() == currentThread;
    }

    /**
     * Creates an answer that throws a {@link CanceledExecutionException} after the n<sup>th</sup> call for which the
     * predicate is {@code true}.
     * 
     * @param predicate the {@link Predicate} that filters which calls to count.
     * @param threshold the call count threshold above which to throw the {@link CanceledExecutionException}.
     * @return an {@link Answer} object.
     */
    // This method previously had a slightly shorter name "canceledExecutionExceptionAfterTheNthCall" but that received
    // negative feedback because of including the unfamiliar "nth" adjective.
    public static Answer<Void> canceledExecutionExceptionAfterASpecifiedNumberOfCalls(
        final Predicate<InvocationOnMock> predicate, final int threshold) {
        return new CanceledExecutionExceptionAfterTheNthCallAnswer(predicate, threshold);
    }

    private ExecutionMonitors() {
        throw new UnsupportedOperationException();
    }
}
