package org.knime.mongodb.save;

import org.knime.core.node.NodeDialogPane;
import org.knime.core.node.NodeFactory;
import org.knime.core.node.NodeView;

/**
 * <code>NodeFactory</code> for the "MongoDBSave" Node.
 *
 *
 * @author Alexander Fillbrunn
 */
public class MongoDBSaveNodeFactory
        extends NodeFactory<MongoDBSaveNodeModel> {

    /**
     * {@inheritDoc}
     */
    @Override
    public MongoDBSaveNodeModel createNodeModel() {
        return new MongoDBSaveNodeModel();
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
    public NodeView<MongoDBSaveNodeModel> createNodeView(final int viewIndex,
            final MongoDBSaveNodeModel nodeModel) {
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
        return new MongoDBSaveNodeDialog();
    }

}

