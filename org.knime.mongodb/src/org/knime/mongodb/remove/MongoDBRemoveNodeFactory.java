package org.knime.mongodb.remove;

import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeView;

/**
 * <code>NodeFactory</code> for the "MongoDBRemove" Node.
 *
 *
 * @author Alexander Fillbrunn
 */
public class MongoDBRemoveNodeFactory
        extends NodeFactory<MongoDBRemoveNodeModel> {

    /**
     * {@inheritDoc}
     */
    @Override
    public MongoDBRemoveNodeModel createNodeModel() {
        return new MongoDBRemoveNodeModel();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getNrNodeViews() {
        return 0;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public NodeView<MongoDBRemoveNodeModel> createNodeView(final int viewIndex,
            final MongoDBRemoveNodeModel nodeModel) {
        return null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean hasDialog() {
        return true;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public NodeDialogPane createNodeDialogPane() {
        return new MongoDBRemoveNodeDialog();
    }

}

