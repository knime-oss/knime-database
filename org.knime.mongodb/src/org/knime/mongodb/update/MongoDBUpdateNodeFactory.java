package org.knime.mongodb.update;

import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeView;

/**
 * <code>NodeFactory</code> for the "MongoDBUpdate" Node.
 *
 *
 * @author Alexander Fillbrunn
 */
public class MongoDBUpdateNodeFactory
        extends NodeFactory<MongoDBUpdateNodeModel> {

    /**
     * {@inheritDoc}
     */
    @Override
    public MongoDBUpdateNodeModel createNodeModel() {
        return new MongoDBUpdateNodeModel();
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
    public NodeView<MongoDBUpdateNodeModel> createNodeView(final int viewIndex,
            final MongoDBUpdateNodeModel nodeModel) {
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
        return new MongoDBUpdateNodeDialog();
    }

}

