package org.knime.database.node.manipulation.filter.row;

import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeView;

/**
 * Factory class for the database row filter node.
 *
 * @author Mor Kalla
 */
public final class DBRowFilterNodeFactory extends NodeFactory<DBRowFilterNodeModel> {

    @Override
    public DBRowFilterNodeModel createNodeModel() {
        return new DBRowFilterNodeModel();
    }

    @Override
    public int getNrNodeViews() {
        return 0;
    }

    @Override
    public NodeView<DBRowFilterNodeModel> createNodeView(final int viewIndex,
        final DBRowFilterNodeModel nodeModel) {
        return null;
    }

    @Override
    public boolean hasDialog() {
        return true;
    }

    @Override
    public NodeDialogPane createNodeDialogPane() {
        return new DBRowFilterNodeDialog();
    }
}
