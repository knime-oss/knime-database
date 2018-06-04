package org.knime.database.node.manipulation.filter.column;

import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeView;

/**
 * Factory class for the Database column filter node.
 *
 * @author Gal Rubinstein
 */
public final class DBColumnFilterNodeFactory extends NodeFactory<DBColumnFilterNodeModel> {

    @Override
    public DBColumnFilterNodeModel createNodeModel() {
        return new DBColumnFilterNodeModel();
    }

    @Override
    public int getNrNodeViews() {
        return 0;
    }

    @Override
    public NodeView<DBColumnFilterNodeModel> createNodeView(final int viewIndex,
        final DBColumnFilterNodeModel nodeModel) {
        return null;
    }

    @Override
    public boolean hasDialog() {
        return true;
    }

    @Override
    public NodeDialogPane createNodeDialogPane() {
        return new DBColumnFilterNodeDialogPane();
    }
}
