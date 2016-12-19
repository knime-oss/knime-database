package org.knime.mongodb.write;

import org.knime.core.data.json.JSONValue;
import org.knime.core.node.defaultnodesettings.DefaultNodeSettingsPane;
import org.knime.core.node.defaultnodesettings.DialogComponentBoolean;
import org.knime.core.node.defaultnodesettings.DialogComponentColumnNameSelection;
import org.knime.core.node.defaultnodesettings.DialogComponentPasswordField;
import org.knime.core.node.defaultnodesettings.DialogComponentString;

/**
 * <code>NodeDialog</code> for the "MongoDBWriter" Node.
 *
 * @author Alexander Fillbrunn
 */
public class MongoDBWriterNodeDialog extends DefaultNodeSettingsPane {

    /**
     * New pane for configuring the CoresetSampler node.
     */
    protected MongoDBWriterNodeDialog() {
        MongoDBWriterSettings settings = new MongoDBWriterSettings();

        DialogComponentString collection = new DialogComponentString(settings.getCollection(), "Collection");
        DialogComponentString db = new DialogComponentString(settings.getDb(), "Database");
        DialogComponentString host = new DialogComponentString(settings.getHost(), "Host");
        DialogComponentString port = new DialogComponentString(settings.getPort(), "Port");

        DialogComponentColumnNameSelection inCol = new DialogComponentColumnNameSelection(settings.getInColumn(),
                                            "Input column", 0, true, false, JSONValue.class);

        DialogComponentBoolean dropDB = new DialogComponentBoolean(settings.getDropDB(),
                                            "Drop/clear collection before inserting");

        DialogComponentString username = new DialogComponentString(settings.getUsername(), "Username");
        DialogComponentPasswordField password = new DialogComponentPasswordField(settings.getPassword(), "Password");
        DialogComponentString authdb = new DialogComponentString(settings.getAuthdb(), "Authentication Database");

        setHorizontalPlacement(true);
        createNewGroup("Credentials");
        addDialogComponent(username);
        addDialogComponent(password);
        setHorizontalPlacement(false);
        addDialogComponent(authdb);
        setHorizontalPlacement(true);
        createNewGroup("Connection");
        addDialogComponent(host);
        addDialogComponent(port);
        setHorizontalPlacement(false);
        addDialogComponent(db);
        addDialogComponent(collection);
        setHorizontalPlacement(false);
        addDialogComponent(inCol);
        addDialogComponent(dropDB);

    }
}

