package org.knime.mongodb.read;

import org.knime.core.node.defaultnodesettings.DefaultNodeSettingsPane;
import org.knime.core.node.defaultnodesettings.DialogComponentNumber;
import org.knime.core.node.defaultnodesettings.DialogComponentPasswordField;
import org.knime.core.node.defaultnodesettings.DialogComponentString;

/**
 * <code>NodeDialog</code> for the "MongoDBReader" Node.
 *
 *
 * This node dialog derives from {@link DefaultNodeSettingsPane} which allows
 * creation of a simple dialog with standard components. If you need a more
 * complex dialog please derive directly from
 * {@link org.knime.core.node.NodeDialogPane}.
 *
 * @author Alexander Fillbrunn
 */
public class MongoDBReaderNodeDialog extends DefaultNodeSettingsPane {

    /**
     * New pane for configuring the CoresetSampler node.
     */
    protected MongoDBReaderNodeDialog() {
        MongoDBReaderSettings settings = new MongoDBReaderSettings();

        DialogComponentString collection = new DialogComponentString(settings.getCollection(), "Collection");
        DialogComponentString db = new DialogComponentString(settings.getDb(), "Database");
        DialogComponentString host = new DialogComponentString(settings.getHost(), "Host");
        DialogComponentString port = new DialogComponentString(settings.getPort(), "Port");
        DialogComponentString query = new DialogComponentString(settings.getQuery(), "Query");
        DialogComponentString projection = new DialogComponentString(settings.getProjection(), "Projection");
        DialogComponentString sorting = new DialogComponentString(settings.getSorting(), "Sorting");

        DialogComponentNumber skip = new DialogComponentNumber(settings.getSkip(), "Skip", 1);
        DialogComponentNumber limit = new DialogComponentNumber(settings.getLimit(), "Limit (-1=no limit)", 1);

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
        createNewGroup("Query");
        addDialogComponent(query);
        addDialogComponent(projection);
        addDialogComponent(sorting);
        setHorizontalPlacement(true);
        addDialogComponent(skip);
        addDialogComponent(limit);
    }
}

