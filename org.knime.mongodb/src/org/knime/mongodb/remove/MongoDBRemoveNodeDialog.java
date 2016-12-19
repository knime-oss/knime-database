package org.knime.mongodb.remove;

import org.knime.core.data.json.JSONValue;
import org.knime.core.node.defaultnodesettings.DefaultNodeSettingsPane;
import org.knime.core.node.defaultnodesettings.DialogComponentColumnNameSelection;
import org.knime.core.node.defaultnodesettings.DialogComponentPasswordField;
import org.knime.core.node.defaultnodesettings.DialogComponentString;

/**
 * <code>NodeDialog</code> for the "MongoDBRemove" Node.
 *
 *
 * This node dialog derives from {@link DefaultNodeSettingsPane} which allows
 * creation of a simple dialog with standard components. If you need a more
 * complex dialog please derive directly from
 * {@link org.knime.core.node.NodeDialogPane}.
 *
 * @author Alexander Fillbrunn
 */
public class MongoDBRemoveNodeDialog extends DefaultNodeSettingsPane {

    /**
     * New pane for configuring the CoresetSampler node.
     */
    protected MongoDBRemoveNodeDialog() {
        MongoDBRemoveSettings settings = new MongoDBRemoveSettings();

        DialogComponentString collection = new DialogComponentString(settings.getCollection(), "Collection");
        DialogComponentString db = new DialogComponentString(settings.getDb(), "Database");
        DialogComponentString host = new DialogComponentString(settings.getHost(), "Host");
        DialogComponentString port = new DialogComponentString(settings.getPort(), "Port");

        DialogComponentColumnNameSelection queryCol = new DialogComponentColumnNameSelection(settings.getQueryColumn(),
                                                              "Query column", 0, true, false, JSONValue.class);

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
        closeCurrentGroup();
        addDialogComponent(queryCol);
    }
}

