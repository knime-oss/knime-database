package org.knime.mongodb.write;

import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeView;

/**
 * <code>NodeFactory</code> for the "MongoDBWriter" Node.
 *
 *
 * @author Alexander Fillbrunn
 */
public class MongoDBWriterNodeFactory
        extends NodeFactory<MongoDBWriterNodeModel> {

    /**
     * {@inheritDoc}
     */
    @Override
    public MongoDBWriterNodeModel createNodeModel() {
        return new MongoDBWriterNodeModel();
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
    public NodeView<MongoDBWriterNodeModel> createNodeView(final int viewIndex,
            final MongoDBWriterNodeModel nodeModel) {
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
        return new MongoDBWriterNodeDialog();
    }

}

