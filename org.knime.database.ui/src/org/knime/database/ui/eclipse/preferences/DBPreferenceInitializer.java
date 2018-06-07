package org.knime.database.ui.eclipse.preferences;

import org.eclipse.core.runtime.preferences.AbstractPreferenceInitializer;
import org.eclipse.jface.preference.IPreferenceStore;
import org.knime.database.ui.DatabaseUIPlugin;

/**
 * Class used to initialize default db preference values.
 *
 * @author Tobias Koetter, KNIME
 */
public class DBPreferenceInitializer extends AbstractPreferenceInitializer {

    /**
     * {@inheritDoc}
     */
    @Override
    public void initializeDefaultPreferences() {
        final IPreferenceStore store = DatabaseUIPlugin.getInstance().getPreferenceStore();
        store.setDefault(DBPreferenceConstants.P_BOOLEAN, true);
        store.setDefault(DBPreferenceConstants.P_CHOICE, "choice2");
        store.setDefault(DBPreferenceConstants.P_STRING, "Default value");
    }

}
