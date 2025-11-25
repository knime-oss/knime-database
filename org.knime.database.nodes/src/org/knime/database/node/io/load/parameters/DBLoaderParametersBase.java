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
 *   Oct 24, 2025 (Paul Baernreuther): created
 */
package org.knime.database.node.io.load.parameters;

import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.NodeSettingsRO;
import org.knime.core.node.NodeSettingsWO;
import org.knime.core.webui.node.dialog.defaultdialog.dataservice.dbtablechooser.DBTableChooserDataService.DBTableAdapterProvider;
import org.knime.core.webui.node.dialog.defaultdialog.setting.dbtableselection.DBTableSelection;
import org.knime.database.model.impl.DefaultDBColumnContainer;
import org.knime.database.node.component.dbrowser.SettingsModelDBMetadata;
import org.knime.database.node.io.load.DBLoaderParameters;
import org.knime.database.node.io.load.node.DBLoaderNodeParameters;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.persistence.NodeParametersPersistor;
import org.knime.node.parameters.persistence.Persistor;

/**
 * Base class that all DB loader parameter classes can extend. It contains the target table which is
 * backwards-compatible to existing implementations.
 *
 * @author Paul Baernreuther
 * @since 5.10
 */
@DBTableAdapterProvider(value = DBLoaderNodeParameters.DBLoaderDBTableAdapter.class, allowViews = false)
@SuppressWarnings("restriction")
public class DBLoaderParametersBase implements DBLoaderParameters {

    @Widget(title = "Target Table", description = "The target database table to load the data into.")
    @Persistor(SettingsModelDBMetadataPersistor.class)
    DBTableSelection m_tableName = new DBTableSelection();

    static final class SettingsModelDBMetadataPersistor implements NodeParametersPersistor<DBTableSelection> {

        static final String CFG_KEY = "tableName";

        @Override
        public DBTableSelection load(final NodeSettingsRO settings) throws InvalidSettingsException {
            final var model = new SettingsModelDBMetadata(CFG_KEY);
            model.loadSettingsFrom(settings);
            final var catalog = model.getDatabase();
            var schema = model.getSchema();
            if (schema != null && schema.isEmpty()) {
                schema = null;
            }
            final var table = model.getTable();
            return new DBTableSelection(catalog, schema, table);
        }

        @Override
        public void save(final DBTableSelection param, final NodeSettingsWO settings) {
            final var model = new SettingsModelDBMetadata(CFG_KEY);
            final var schemaName = param.getSchemaName();
            model.setValues(new DefaultDBColumnContainer(param.getTableName(), schemaName == null ? "" : schemaName,
                param.getCatalogName()));
            model.saveSettingsTo(settings);
        }

        @Override
        public String[][] getConfigPaths() {
            return new String[][]{{CFG_KEY, "table"}, {CFG_KEY, "schema"}, {CFG_KEY, "database"}};
        }

    }

}
