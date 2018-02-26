package org.knime.database.ui.eclipse.preferences;

/**
 * Constant definitions for db preferences keys in preference store.
 *
 * @author Tobias Koetter, KNIME
 */
public final class DBPreferenceConstants {

    public static final String P_PATH = "pathPreference";

    public static final String P_BOOLEAN = "booleanPreference";

    public static final String P_CHOICE = "choicePreference";

    public static final String P_STRING = "stringPreference";

    private DBPreferenceConstants() {
        throw new UnsupportedOperationException();
    }

}
