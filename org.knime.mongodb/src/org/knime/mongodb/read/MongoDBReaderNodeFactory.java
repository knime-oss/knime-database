package org.knime.mongodb.read;

import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeView;

/**
 * <code>NodeFactory</code> for the "MongoDBReader" Node.
 *
 *
 * @author Alexander Fillbrunn
 */
public class MongoDBReaderNodeFactory
        extends NodeFactory<MongoDBReaderNodeModel> {

    /**
     * {@inheritDoc}
     */
    @Override
    public MongoDBReaderNodeModel createNodeModel() {
        return new MongoDBReaderNodeModel();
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
    public NodeView<MongoDBReaderNodeModel> createNodeView(final int viewIndex,
            final MongoDBReaderNodeModel nodeModel) {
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
        return new MongoDBReaderNodeDialog();
    }

}

