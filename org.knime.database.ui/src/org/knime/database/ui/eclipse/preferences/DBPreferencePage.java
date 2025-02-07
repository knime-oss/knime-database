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

package org.knime.database.ui.eclipse.preferences;

import static org.knime.workbench.core.WorkflowMigrationSettings.P_WORKFLOW_MIGRATION_NOTIFICATION_ENABLED;
import static org.knime.workbench.core.preferences.HeadlessPreferencesConstants.P_DATABASE_TIMEOUT;

import org.eclipse.jface.preference.BooleanFieldEditor;
import org.eclipse.jface.preference.FieldEditorPreferencePage;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.preference.IntegerFieldEditor;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;
import org.knime.database.ui.DatabaseUIPlugin;
import org.knime.database.ui.tableeditor.DatabaseDriverTableEditor;
import org.knime.workbench.core.KNIMECorePlugin;
import org.knime.workbench.core.preferences.HeadlessPreferencesConstants;

/**
 * Database preferences page.
 *
 * @author Tobias Koetter, KNIME.com
 */
public class DBPreferencePage extends FieldEditorPreferencePage implements IWorkbenchPreferencePage {

    private DatabaseDriverTableEditor m_databaseDriverTableEditor;

    /**
     * Constructs a {@link DBPreferencePage}.
     */
    public DBPreferencePage() {
        super("Database preferences", null, GRID);
        setDescription("Here you can load additional database drivers from Jar or Zip archives. Registered drivers"
            + " are available in the corresponding database specific connector nodes and the generic DB Connector node."
            + "\nDrivers that have [Profile] as prefix are automatically added via a "
            + "KNIME Server customization profile."
            + "These drivers can be edited but not deleted. To delete a profile driver go to the "
            + "Customization Profiles preferences page.");
    }

    @Override
    protected void createFieldEditors() {
        final Composite fieldEditorParent = getFieldEditorParent();
        m_databaseDriverTableEditor = new DatabaseDriverTableEditor(HeadlessPreferencesConstants.P_DATABASE_DRIVERS,
            "List of database driver preferences:", fieldEditorParent);
        addField(m_databaseDriverTableEditor);

        //This field was carried over from the legacy database preference page since it still might be needed to set
        //the global login timeout. The value is used in the KNIMECorePlugin class which indirectly calls
        //DriverManager.setLoginTimeout() via the DatabaseConnectionSettings.setDatabaseTimeout() method
        final IntegerFieldEditor loginTimeoutEditor = new IntegerFieldEditor(P_DATABASE_TIMEOUT,
            "Global maximum time to wait while connecting to a database in seconds",
            fieldEditorParent, 5) {
            @Override
            public IPreferenceStore getPreferenceStore() {
                // Use the old PreferenceStore for this value from the legacy database framework
                return KNIMECorePlugin.getDefault().getPreferenceStore();
            }
        };
        addField(loginTimeoutEditor);

        //This field was carried over from the legacy database preference page since it still might be needed to set
        //the workflow migration flag. The value is used in the KNIMECorePlugin class which calls the
        //WorkflowMigrationSettings.setNotificationEnabled() method to update the flag
        final BooleanFieldEditor migrateEditor = new BooleanFieldEditor(P_WORKFLOW_MIGRATION_NOTIFICATION_ENABLED,
            "Offer the migration of workflows that contain deprecated database nodes", fieldEditorParent) {
            @Override
            public IPreferenceStore getPreferenceStore() {
                // Use the old PreferenceStore for this value from the legacy database framework
                return KNIMECorePlugin.getDefault().getPreferenceStore();
            }
        };
        addField(migrateEditor);
    }

    /**
     * This will be called prior to createFieldEditors() !
     *
     * {@inheritDoc}
     */
    @Override
    public void init(final IWorkbench workbench) {
        setPreferenceStore(DatabaseUIPlugin.getInstance().getPreferenceStore());
    }
}
