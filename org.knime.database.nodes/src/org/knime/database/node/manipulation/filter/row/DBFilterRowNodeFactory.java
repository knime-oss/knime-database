package org.knime.database.node.manipulation.filter.row;

import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeView;

/**
 * Factory class for the database row filter node.
 *
 * @author Mor Kalla
 */
public final class DBFilterRowNodeFactory extends NodeFactory<DBFilterRowNodeModel> {

    @Override
    public DBFilterRowNodeModel createNodeModel() {
        return new DBFilterRowNodeModel();
    }

    @Override
    public int getNrNodeViews() {
        return 0;
    }

    @Override
    public NodeView<DBFilterRowNodeModel> createNodeView(final int viewIndex, final DBFilterRowNodeModel nodeModel) {
        return null;
    }

    @Override
    public boolean hasDialog() {
        return true;
    }

    @Override
    public NodeDialogPane createNodeDialogPane() {
        return new DBFilterRowNodeDialog();
    }
}
