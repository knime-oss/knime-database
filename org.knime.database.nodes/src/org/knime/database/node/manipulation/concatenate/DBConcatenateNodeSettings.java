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
 *   Jan 23, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.manipulation.concatenate;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.webui.node.dialog.defaultdialog.DefaultNodeSettings;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.NodeSettingsPersistor;
import org.knime.core.webui.node.dialog.defaultdialog.persistence.api.Persistor;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Label;
import org.knime.core.webui.node.dialog.defaultdialog.widget.ValueSwitchWidget;
import org.knime.core.webui.node.dialog.defaultdialog.widget.Widget;

/**
 * The settings for the "DB Concatenate" node.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 */
@SuppressWarnings("restriction")
public class DBConcatenateNodeSettings implements DefaultNodeSettings {

    enum ColumnSetOperation {
            @Label("Union")
            UNION,

            @Label("Intersection")
            INTERSECTION;
    }

    enum RowStrategy {
            @Label("Keep all")
            KEEP_ALL,

            @Label("Remove duplicates")
            REMOVE_DUPLICATES;
    }

    @Widget(title = "How to combine input columns", description = """
            Choose the output column selection process:<ul>
            <li><b>Union</b>: Use all columns from all input tables. Fill rows with missing values if they miss cells
                for some columns.</li>
            <li><b>Intersection</b>: Use only the columns that appear in every input table. Any other column is ignored
                and won't appear in the output table.</li>
            </ul>
            """)
    @ValueSwitchWidget
    @Persistor(ColumnSetOperationPersistor.class)
    ColumnSetOperation m_columnSetOperation = ColumnSetOperation.UNION;

    @Widget(title = "Row handling", description = """
            Choose how to handle RowIDs:
            <ul>
                <li><b>Keep all:</b> Keeps duplicated rows in the output table. <i>Union All</i> \
                SQL operator will be used</li>
                <li><b>Remove duplicates:</b> Removes duplicated rows from the output table. <i>Union</i> \
                SQL operator will be used. </li>
            </ul>
            """)
    @ValueSwitchWidget
    @Persistor(RowStrategyPersistor.class)
    RowStrategy m_strategy = RowStrategy.KEEP_ALL;

    private static final class ColumnSetOperationPersistor implements NodeSettingsPersistor<ColumnSetOperation> {

        private static final String KEY = "intersectionOfColumns";

        @Override
        public ColumnSetOperation load(final NodeSettingsRO settings) throws InvalidSettingsException {
            if (settings.getBoolean(KEY)) {
                return ColumnSetOperation.INTERSECTION;
            } else {
                return ColumnSetOperation.UNION;
            }
        }

        @Override
        public void save(final ColumnSetOperation obj, final NodeSettingsWO settings) {
            settings.addBoolean(KEY, obj == ColumnSetOperation.INTERSECTION);
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{{KEY}};
        }
    }

    private static final class RowStrategyPersistor implements NodeSettingsPersistor<RowStrategy> {

        private static final String KEY = "unionOfRows";

        @Override
        public RowStrategy load(final NodeSettingsRO settings) throws InvalidSettingsException {
            if (settings.getBoolean(KEY)) {
                return RowStrategy.REMOVE_DUPLICATES;
            } else {
                return RowStrategy.KEEP_ALL;
            }
        }

        @Override
        public void save(final RowStrategy obj, final NodeSettingsWO settings) {
            settings.addBoolean(KEY, obj == RowStrategy.REMOVE_DUPLICATES);
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{{KEY}};
        }
    }
}
