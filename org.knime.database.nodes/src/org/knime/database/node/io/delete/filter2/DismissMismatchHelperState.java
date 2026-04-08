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
 *   Apr 22, 2026 (paulbaernreuther): created
 */
package org.knime.database.node.io.delete.filter2;

import java.util.function.Supplier;

import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.database.node.manipulation.filter.row2.DBRowFilterUtil;
import org.knime.database.node.manipulation.filter.row2.DBRowFilterUtil.AbstractTypeMismatchDismissedProvider;
import org.knime.database.node.webui.dbtableselection.DBTableSelection.SchemaNameValueRef;
import org.knime.database.node.webui.dbtableselection.DBTableSelection.TableNameValueRef;
import org.knime.node.parameters.NodeParameters;
import org.knime.node.parameters.NodeParametersInput;
import org.knime.node.parameters.persistence.NodeParametersPersistor;
import org.knime.node.parameters.updates.ParameterReference;
import org.knime.node.parameters.updates.StateComputationAbortException;
import org.knime.node.parameters.updates.StateProvider;
import org.knime.node.parameters.updates.ValueProvider;
import org.knime.node.parameters.updates.ValueReference;

final class DismissMismatchHelperState implements NodeParameters {

    @ValueReference(TableChangedCounter.class)
    @ValueProvider(IncrementIfTableChanges.class)
    int m_tableChangedCounter;

    interface TableChangedCounter extends ParameterReference<Integer> {
    }

    @ValueProvider(SetCurrentCounterDismissed.class)
    @ValueReference(LastDismissedTableCounter.class)
    int m_lastDismissedTableCounter = -1;

    interface LastDismissedTableCounter extends ParameterReference<Integer> {
    }

    @ValueProvider(CurrentCounterIsDismissedProvider.class)
    @ValueReference(DBRowFilterUtil.TypeMismatchDismissed.class)
    boolean m_typeMismatchDismissed;

    static final class IncrementIfTableChanges implements StateProvider<Integer> {

        private Supplier<Integer> m_currentCounterSupplier;

        @Override
        public void init(final StateProvider.StateProviderInitializer initializer) {
            m_currentCounterSupplier = initializer.getValueSupplier(TableChangedCounter.class);
            initializer.computeOnValueChange(SchemaNameValueRef.class);
            initializer.computeOnValueChange(TableNameValueRef.class);

        }

        @Override
        public Integer computeState(final NodeParametersInput parametersInput) throws StateComputationAbortException {
            return m_currentCounterSupplier.get() + 1;
        }

    }

    static final class SetCurrentCounterDismissed extends AbstractTypeMismatchDismissedProvider<Integer> {

        private Supplier<Integer> m_currentCounterSupplier;

        @Override
        public void init(final StateProviderInitializer initializer) {
            super.init(initializer);
            m_currentCounterSupplier = initializer.getValueSupplier(TableChangedCounter.class);
        }

        @Override
        public Integer computeState(final NodeParametersInput parametersInput) throws StateComputationAbortException {
            return m_currentCounterSupplier.get();
        }

    }

    static final class CurrentCounterIsDismissedProvider implements StateProvider<Boolean> {

        private Supplier<Integer> m_currentCounterSupplier;

        private Supplier<Integer> m_lastDismissedCounterSupplier;

        @Override
        public void init(final StateProviderInitializer initializer) {
            m_currentCounterSupplier = initializer.computeFromValueSupplier(TableChangedCounter.class);
            m_lastDismissedCounterSupplier = initializer.computeFromValueSupplier(LastDismissedTableCounter.class);
        }

        @Override
        public Boolean computeState(final NodeParametersInput parametersInput) throws StateComputationAbortException {
            final var current = m_currentCounterSupplier.get();
            final var lastDismissed = m_lastDismissedCounterSupplier.get();
            return current.equals(lastDismissed);
        }

    }

    static final class DoNotPersist implements NodeParametersPersistor<DismissMismatchHelperState> {
        @Override
        public DismissMismatchHelperState load(final NodeSettingsRO settings) {
            return new DismissMismatchHelperState();
        }

        @Override
        public void save(final DismissMismatchHelperState obj, final NodeSettingsWO settings) {
            // do not persist
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[0][0];
        }
    }
}
