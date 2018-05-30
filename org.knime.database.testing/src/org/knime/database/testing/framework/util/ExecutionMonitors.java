/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME.com, Zurich, Switzerland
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
