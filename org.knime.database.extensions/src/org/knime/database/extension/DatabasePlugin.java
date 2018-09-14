/* ------------------------------------------------------------------
 * This source code, its documentation and all appendant files
 * are protected by copyright law. All rights reserved.
 *
 * Copyright by KNIME AG, Zurich, Switzerland
 *
 * You may not modify, publish, transmit, transfer or sell, reproduce,
 * create derivative works from, distribute, perform, display, or in
 * any way exploit any of the content, in whole or in part, except as
 * otherwise expressly permitted in writing by the copyright owner or
 * as specified in the license file distributed with this product.
 *
 * If you have any questions please contact the copyright holder:
 * website: www.knime.com
 * email: contact@knime.com
 * ---------------------------------------------------------------------
 */

package org.knime.database.extension;

import org.eclipse.core.runtime.Plugin;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.knime.core.node.NodeLogger;
import org.knime.core.node.rowfilter.registry.OperatorValue;
import org.knime.database.agent.rowfilter.DBOperators;
import org.knime.database.agent.rowfilter.function.DBOperatorFunction;
import org.knime.database.agent.rowfilter.registry.DBOperatorRegistry;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.msaccess.agent.rowfilter.MSAccessDBOperatorFunctionBetween;
import org.knime.database.extension.msaccess.agent.rowfilter.MSAccessDBOperatorFunctionIn;
import org.knime.database.extension.msaccess.agent.rowfilter.MSAccessDBOperatorUnaryFunction;
import org.knime.database.extension.sqlite.SQLite;
import org.knime.database.extension.sqlite.agent.rowfilter.function.SQLiteDBOperatorFunctionBetween;
import org.knime.database.extension.sqlite.agent.rowfilter.function.SQLiteDBOperatorFunctionIn;
import org.knime.database.extension.sqlite.agent.rowfilter.function.SQLiteDBOperatorUnaryFunction;
import org.osgi.framework.BundleContext;
import org.osgi.service.prefs.BackingStoreException;

/**
 * KNIME database extensions plug-in.
 * 
 * @author Viktor Buria
 */
public class DatabasePlugin extends Plugin {
    private static final NodeLogger LOGGER = NodeLogger.getLogger(DatabasePlugin.class);

    private static DatabasePlugin plugin;

    /**
     * Gets the shared instance.
     *
     * @return the shared instance.
     */
    public static DatabasePlugin getInstance() {
        return plugin;
    }

    /**
     * Registers the operators for SQLite database Row Filter component.
     */
    private static void registerSQLiteRowFilterOperators() {
        // Functions
        final DBOperatorRegistry operatorRegistry = DBOperatorRegistry.getInstance(SQLite.DB_TYPE);

        final DBOperatorFunction unaryFunction = new SQLiteDBOperatorUnaryFunction();

        // EQUAL        
        operatorRegistry.addDateTimeOperator(DBOperators.EQUAL, OperatorValue.builder(unaryFunction).build());

        // NOT EQUAL        
        operatorRegistry.addDateTimeOperator(DBOperators.NOT_EQUAL, OperatorValue.builder(unaryFunction).build());

        // GREATER
        operatorRegistry.addDateTimeOperator(DBOperators.GREATER, OperatorValue.builder(unaryFunction).build());

        // GREATER OR EQUAL
        operatorRegistry.addDateTimeOperator(DBOperators.GREATER_OR_EQUAL,
            OperatorValue.builder(unaryFunction).build());

        // LESS
        operatorRegistry.addDateTimeOperator(DBOperators.LESS, OperatorValue.builder(unaryFunction).build());

        // LESS OR EQUAL
        operatorRegistry.addDateTimeOperator(DBOperators.LESS_OR_EQUAL, OperatorValue.builder(unaryFunction).build());

        // BETWEEN
        operatorRegistry.addDateTimeOperator(DBOperators.BETWEEN,
            OperatorValue.<DBOperatorFunction> builder(new SQLiteDBOperatorFunctionBetween()).build());

        // IN
        operatorRegistry.addDateTimeOperator(DBOperators.IN,
            OperatorValue.<DBOperatorFunction> builder(new SQLiteDBOperatorFunctionIn()).build());
    }

    /**
     * Registers the operators for Microsoft Access database Row Filter component.
     */
    private static void registerMSAccessRowFilterOperators() {
        // Functions
        final DBOperatorRegistry operatorRegistry = DBOperatorRegistry.getInstance(MSAccess.DB_TYPE);

        final DBOperatorFunction unaryFunction = new MSAccessDBOperatorUnaryFunction();

        // EQUAL        
        operatorRegistry.addDateTimeOperator(DBOperators.EQUAL, OperatorValue.builder(unaryFunction).build());

        // NOT EQUAL        
        operatorRegistry.addDateTimeOperator(DBOperators.NOT_EQUAL, OperatorValue.builder(unaryFunction).build());

        // GREATER
        operatorRegistry.addDateTimeOperator(DBOperators.GREATER, OperatorValue.builder(unaryFunction).build());

        // GREATER OR EQUAL
        operatorRegistry.addDateTimeOperator(DBOperators.GREATER_OR_EQUAL,
            OperatorValue.builder(unaryFunction).build());

        // LESS
        operatorRegistry.addDateTimeOperator(DBOperators.LESS, OperatorValue.builder(unaryFunction).build());

        // LESS OR EQUAL
        operatorRegistry.addDateTimeOperator(DBOperators.LESS_OR_EQUAL, OperatorValue.builder(unaryFunction).build());

        // BETWEEN
        operatorRegistry.addDateTimeOperator(DBOperators.BETWEEN,
            OperatorValue.<DBOperatorFunction> builder(new MSAccessDBOperatorFunctionBetween()).build());

        // IN
        operatorRegistry.addDateTimeOperator(DBOperators.IN,
            OperatorValue.<DBOperatorFunction> builder(new MSAccessDBOperatorFunctionIn()).build());
    }

    private static void setInstance(final DatabasePlugin instance) {
        plugin = instance;
    }

    /**
     * Constructs a {@link DatabasePlugin} object.
     */
    public DatabasePlugin() {
        setInstance(this);
    }

    @Override
    public void start(final BundleContext context) throws Exception {
        registerSQLiteRowFilterOperators();
        registerMSAccessRowFilterOperators();
    }

    @Override
    public void stop(final BundleContext context) throws Exception {
        plugin = null;
        // This plug-in does not extend AbstractUIPlugin, thus the preferences need to be explicitly saved.
        try {
            InstanceScope.INSTANCE.getNode(getBundle().getSymbolicName()).flush();
        } catch (final BackingStoreException exception) {
            // The message is inspired by the built-in Eclipse message.
            LOGGER.error("Problems saving the database plug-in preferences.", exception);
        } finally {
            super.stop(context);
        }
    }
}
