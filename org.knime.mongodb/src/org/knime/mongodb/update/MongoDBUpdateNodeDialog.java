package org.knime.mongodb.update;

import org.knime.core.data.json.JSONValue;
import org.knime.core.node.defaultnodesettings.DefaultNodeSettingsPane;
import org.knime.core.node.defaultnodesettings.DialogComponentBoolean;
import org.knime.core.node.defaultnodesettings.DialogComponentColumnNameSelection;
import org.knime.core.node.defaultnodesettings.DialogComponentPasswordField;
import org.knime.core.node.defaultnodesettings.DialogComponentString;

/**
 * <code>NodeDialog</code> for the "MongoDBUpdate" Node.
 *
 * @author Alexander Fillbrunn
 */
public class MongoDBUpdateNodeDialog extends DefaultNodeSettingsPane {

    /**
     * New pane for configuring the CoresetSampler node.
     */
    protected MongoDBUpdateNodeDialog() {
        MongoDBUpdateSettings settings = new MongoDBUpdateSettings();

        DialogComponentString collection = new DialogComponentString(settings.getCollection(), "Collection");
        DialogComponentString db = new DialogComponentString(settings.getDb(), "Database");
        DialogComponentString host = new DialogComponentString(settings.getHost(), "Host");
        DialogComponentString port = new DialogComponentString(settings.getPort(), "Port");

        DialogComponentColumnNameSelection queryCol = new DialogComponentColumnNameSelection(settings.getQueryColumn(),
                                                               "Query column", 0, true, false, JSONValue.class);

        DialogComponentColumnNameSelection updateCol
                = new DialogComponentColumnNameSelection(settings.getUpdateColumn(),
                                                                "Update column", 0, true, false, JSONValue.class);

        DialogComponentBoolean upsert = new DialogComponentBoolean(settings.getUpsert(), "Upsert");
        DialogComponentBoolean multi = new DialogComponentBoolean(settings.getMulti(), "Update Multiple Documents");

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
        addDialogComponent(queryCol);
        addDialogComponent(updateCol);
        addDialogComponent(upsert);
        addDialogComponent(multi);
    }
}

