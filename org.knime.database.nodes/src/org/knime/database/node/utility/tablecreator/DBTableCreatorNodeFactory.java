package org.knime.database.node.utility.tablecreator;

import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeView;

/**
 * Factory class for the database table creator node.
 *
 *
 * @author Mor Kalla
 */
public class DBTableCreatorNodeFactory extends NodeFactory<DBTableCreatorNodeModel> {

    @Override
    public DBTableCreatorNodeModel createNodeModel() {
        return new DBTableCreatorNodeModel();
    }

    @Override
    public int getNrNodeViews() {
        return 0;
    }

    @Override
    public NodeView<DBTableCreatorNodeModel> createNodeView(final int viewIndex,
        final DBTableCreatorNodeModel nodeModel) {
        return null;
    }

    @Override
    public boolean hasDialog() {
        return true;
    }

    @Override
    public NodeDialogPane createNodeDialogPane() {
        return new DBTableCreatorNodeDialog();
    }

}
