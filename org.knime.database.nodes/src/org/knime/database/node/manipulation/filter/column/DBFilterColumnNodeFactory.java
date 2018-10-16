package org.knime.database.node.manipulation.filter.column;

import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeView;

/**
 * Factory class for the Database column filter node.
 *
 * @author Gal Rubinstein
 */
public final class DBFilterColumnNodeFactory extends NodeFactory<DBFilterColumnNodeModel> {

    @Override
    public DBFilterColumnNodeModel createNodeModel() {
        return new DBFilterColumnNodeModel();
    }

    @Override
    public int getNrNodeViews() {
        return 0;
    }

    @Override
    public NodeView<DBFilterColumnNodeModel> createNodeView(final int viewIndex,
        final DBFilterColumnNodeModel nodeModel) {
        return null;
    }

    @Override
    public boolean hasDialog() {
        return true;
    }

    @Override
    public NodeDialogPane createNodeDialogPane() {
        return new DBFilterColumnNodeDialog();
    }
}
