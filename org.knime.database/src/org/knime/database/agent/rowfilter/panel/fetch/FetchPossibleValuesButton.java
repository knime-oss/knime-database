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

package org.knime.database.agent.rowfilter.panel.fetch;

import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;

import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.SwingUtilities;

import org.knime.core.node.ExecutionMonitor;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.util.InvocationTargetRuntimeException;
import org.knime.core.node.util.ViewUtils;
import org.knime.core.util.SwingWorkerWithContext;

/**
 * Fetching possible values button component.
 * <p>
 * Uploads possible values to registered consumers by by pressing the "fetch" button.
 * </p>
 *
 * @author Viktor Buria
 */
public class FetchPossibleValuesButton {

    private static final NodeLogger LOGGER = NodeLogger.getLogger(FetchPossibleValuesButton.class);

    private static final Icon ICON_FETCH = DBFetchIcons.FETCH_VALUES.get();

    private static final Icon ICON_CANCEL_FETCHING = DBFetchIcons.FETCH_STOP.get();

    private static final Icon ICON_FETCHING_SUCCESSFUL = DBFetchIcons.FETCH_SUCCESSFUL.get();

    private static final Icon ICON_FETCHING_NOT_POSSIBLE = DBFetchIcons.FETCH_NOT_POSSIBLE.get();

    private static final int FETCH_BUTTON_WIDTH = ICON_FETCH.getIconWidth() + 10;

    private static final int FETCH_BUTTON_HEIGHT = ICON_FETCH.getIconHeight() + 8;

    private final AtomicReference<ExecutionMonitor> m_executionMonitor = new AtomicReference<>();

    private final JButton m_fetchButton;

    private Function<ExecutionMonitor, PossibleValues> m_valuesSupplier;

    private List<Consumer<List<String>>> m_valuesConsumers = new ArrayList<>();

    /**
     * Constructs a {@link FetchPossibleValuesButton} object.
     *
     * @param valuesSupplier the {@link Function} to retrieve the possible values from a database.
     */
    public FetchPossibleValuesButton(final Function<ExecutionMonitor, PossibleValues> valuesSupplier) {
        m_valuesSupplier = Objects.requireNonNull(valuesSupplier);

        m_fetchButton = new JButton();
        m_fetchButton.setPreferredSize(new Dimension(FETCH_BUTTON_WIDTH, FETCH_BUTTON_HEIGHT));

        setReadyToFetch();

        m_fetchButton.addActionListener(e -> {
            final ExecutionMonitor exec = new ExecutionMonitor();
            if (m_executionMonitor.compareAndSet(null, exec)) {
                m_fetchButton.setIcon(ICON_CANCEL_FETCHING);
                m_fetchButton.setToolTipText("Cancel fetching");
                new SwingWorkerWithContext<PossibleValues, Void>() {
                    @Override
                    protected PossibleValues doInBackgroundWithContext() throws Exception {
                        LOGGER.debug("Fetching in the background started.");
                        final PossibleValues values = m_valuesSupplier.apply(exec);
                        LOGGER.debug("Fetching in the background ended. Canceled: " + values.isCanceled());
                        return values;
                    }

                    @Override
                    protected void doneWithContext() {
                        if (m_executionMonitor.get() != exec) {
                            return;
                        }
                        try {
                            final PossibleValues values = get();
                            if (values.hasError()) {
                                setError(values.getErrorMessage());
                            } else if (values.isCanceled()) {
                                setReadyToFetch();
                            } else {
                                values.getValues().ifPresent(FetchPossibleValuesButton.this::consumeValues);
                                m_fetchButton.setIcon(ICON_FETCHING_SUCCESSFUL);
                                m_fetchButton.setToolTipText("Fetch successful");
                            }
                        } catch (ExecutionException | InterruptedException exception) {
                            setError(exception.getMessage());
                        }
                        if (!m_executionMonitor.compareAndSet(exec, null)) {
                            LOGGER.warn("The execution monitor has been replaced on a thred other than the EDT.");
                        }
                    }
                }.execute();
            } else {
                cancel();
            }
        });
    }

    /**
     * Cancels any operation currently being executed.
     */
    public void cancel() {
        final Runnable action = () -> {
            final ExecutionMonitor exec = m_executionMonitor.getAndSet(null);
            if (exec != null) {
                exec.getProgressMonitor().setExecuteCanceled();
                setReadyToFetch();
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            try {
                ViewUtils.invokeAndWaitInEDT(action);
            } catch (final InvocationTargetRuntimeException exception) {
                final Throwable cause = exception.getCause();
                LOGGER.error("Fetching cancellation error.", cause == null ? exception : cause);
            }
        }
    }

    /**
     * Gets fetching values button as {@link JButton} component.
     *
     * @return the {@link JButton} object
     */
    public JButton getButton() {
        return m_fetchButton;
    }

    /**
     * Resets state of the "fetch" button.
     */
    public void reset() {
        setReadyToFetch();
    }

    /**
     * Sets consumer function to accept possible values.
     *
     * @param valuesConsumer the {@link Consumer} for fetched values
     */
    public void addValuesConsumer(final Consumer<List<String>> valuesConsumer) {
        m_valuesConsumers.add(valuesConsumer);
    }

    /**
     * Consume fetched values by registered consumers.
     *
     * @param values the {@link List} of given values
     */
    private void consumeValues(final List<String> values) {
        m_valuesConsumers.forEach(consumer -> consumer.accept(values));
    }

    private void setReadyToFetch() {
        m_fetchButton.setIcon(ICON_FETCH);
        m_fetchButton.setToolTipText("Fetch possible values");
    }

    private void setError(final String errorMessage) {
        m_fetchButton.setIcon(ICON_FETCHING_NOT_POSSIBLE);
        m_fetchButton.setToolTipText("Cannot fetch: " + errorMessage);
    }

}
