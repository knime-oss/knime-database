/*
 * ------------------------------------------------------------------------
 *
 *  Copyright by KNIME AG, Zurich, Switzerland
 *  Website: http://www.knime.com; Email: contact@knime.com
 *
 *  This program is free software; you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License, Version 3, as
 *  published by the Free Software Foundation.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program; if not, see <http://www.gnu.org/licenses>.
 *
 *  Additional permission under GNU GPL version 3 section 7:
 *
 *  KNIME interoperates with ECLIPSE solely via ECLIPSE's plug-in APIs.
 *  Hence, KNIME and ECLIPSE are both independent programs and are not
 *  derived from each other. Should, however, the interpretation of the
 *  GNU GPL Version 3 ("License") under any applicable laws result in
 *  KNIME and ECLIPSE being a combined program, KNIME AG herewith grants
 *  you the additional permission to use and propagate KNIME together with
 *  ECLIPSE with only the license terms in place for ECLIPSE applying to
 *  ECLIPSE and the GNU GPL Version 3 applying for KNIME, provided the
 *  license terms of ECLIPSE themselves allow for the respective use and
 *  propagation of ECLIPSE together with KNIME.
 *
 *  Additional permission relating to nodes for KNIME that extend the Node
 *  Extension (and in particular that are based on subclasses of NodeModel,
 *  NodeDialog, and NodeView) and that only interoperate with KNIME through
 *  standard APIs ("Nodes"):
 *  Nodes are deemed to be separate and independent programs and to not be
 *  covered works.  Notwithstanding anything to the contrary in the
 *  License, the License does not apply to Nodes, you are not required to
 *  license Nodes under the License, and you are granted a license to
 *  prepare and propagate Nodes, in each case even if such Nodes are
 *  propagated with or for interoperation with KNIME.  The owner of a Node
 *  may freely choose the license terms applicable to such Node, including
 *  when such Node is propagated with or for interoperation with KNIME.
 * ---------------------------------------------------------------------
 */
package org.knime.database.extension.mssql.agent;

import static java.lang.invoke.MethodHandles.publicLookup;
import static java.lang.invoke.MethodType.methodType;
import static java.util.Objects.requireNonNull;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles.Lookup;
import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

import org.apache.commons.lang3.exception.ExceptionUtils;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.ExecutionMonitor;
import org.knime.database.agent.loader.DBLoadTableParameters;
import org.knime.database.agent.loader.DBLoader;
import org.knime.database.driver.DBDriver;
import org.knime.database.extension.mssql.node.io.load.KNIME2SQLServerBulkRecord;
import org.knime.database.extension.mssql.node.io.load.SettingsModelMSSQLLoader;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionReference;

/**
 * MSSQL data loader.
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
public class MSSQLDBLoader implements DBLoader {

    private final DBSessionReference m_sessionReference;

    /**
     * Constructs a {@link MSSQLDBLoader} object.
     *
     * @param sessionReference the reference to the agent's session.
     */
    public MSSQLDBLoader(final DBSessionReference sessionReference) {
        m_sessionReference = requireNonNull(sessionReference, "sessionReference");
    }

    private static SQLException streamDriverTypeException() {
        return new SQLException("The required driver type could not be found. Loading from a stream is not possible.");
    }

    @SuppressWarnings("resource")
    @Override
    public void load(final ExecutionMonitor executionMonitor, final Object parameters) throws Exception {
        @SuppressWarnings("unchecked")
        final DBLoadTableParameters<KNIME2SQLServerBulkRecord> loadParameters =
            (DBLoadTableParameters<KNIME2SQLServerBulkRecord>)requireNonNull(parameters, "parameters");
        final DBSession session = m_sessionReference.get();
        final String destinationTableName = session.getDialect().createFullName(loadParameters.getTable());
        final DBDriver driver = session.getDriver();
        final Class<?> nativeConnectionClass =
            driver.getDriverClass("com.microsoft.sqlserver.jdbc.SQLServerConnection", false)
                .orElseThrow(MSSQLDBLoader::streamDriverTypeException);
        final KNIME2SQLServerBulkRecord record = loadParameters.getAdditionalSettings()
            .orElseThrow(() -> new IllegalArgumentException("Missing row input."));
        try (Connection connection = session.getConnectionProvider().getConnection(executionMonitor);) {
            //we must not close the native connection
            final Connection nativeConnection = (Connection)connection.unwrap(nativeConnectionClass);

            final Lookup lookup = publicLookup();

            //Create new SQLServerBulkCopyOptions instance and set all options
            final Object bulkCopyOption = createBulkCopyOptions(driver, lookup, record.getSettings());

            //create new ISQLServerBulkData or ISQLServerBulkRecord proxy class
            final Optional<Class<?>> optionalBulkRecordClass =
                driver.getDriverClass("com.microsoft.sqlserver.jdbc.ISQLServerBulkData", false);
            final Class<?> bulkRecordClass = optionalBulkRecordClass.isPresent()
                //SQL Server 8.x
                ? optionalBulkRecordClass.get()
                //SQL Server 7.x
                : driver.getDriverClass("com.microsoft.sqlserver.jdbc.ISQLServerBulkRecord", false)
                    .orElseThrow(MSSQLDBLoader::streamDriverTypeException);
            final Object bulkRecordProxy =
                Proxy.newProxyInstance(bulkRecordClass.getClassLoader(), new Class[]{bulkRecordClass}, record);

            //create new SQLServerBulkCopy instance
            final Class<?> bulkCopyClass =
                driver.getDriverClass("com.microsoft.sqlserver.jdbc.SQLServerBulkCopy", false)
                    .orElseThrow(MSSQLDBLoader::streamDriverTypeException);
            final Constructor<?> constructor = bulkCopyClass.getConstructor(Connection.class);
            final Object bulkCopy = constructor.newInstance(nativeConnection);

            //set bulk copy options
            final MethodHandle setBulkCopyOptionsHandle = lookup.findVirtual(bulkCopyClass, "setBulkCopyOptions",
                methodType(void.class, bulkCopyOption.getClass()));
            setBulkCopyOptionsHandle.invokeWithArguments(bulkCopy, bulkCopyOption);

            //set destination table name
            final MethodHandle setDestinationTableNameHandle =
                lookup.findVirtual(bulkCopyClass, "setDestinationTableName", methodType(void.class, String.class));
            setDestinationTableNameHandle.invokeWithArguments(bulkCopy, destinationTableName);

            //write to server using the bulk record/data proxy instance
            final MethodHandle writeToServerHandle =
                lookup.findVirtual(bulkCopyClass, "writeToServer", methodType(void.class, bulkRecordClass));
            writeToServerHandle.invokeWithArguments(bulkCopy, bulkRecordProxy);

        } catch (final Throwable throwable) {
            final Throwable rootCause = ExceptionUtils.getRootCause(throwable);
            if (rootCause instanceof CanceledExecutionException) {
                throw (CanceledExecutionException)rootCause;
            }
            if (rootCause instanceof LinkageError
                && rootCause.getMessage().startsWith("loader constraint violation:")) {
                //This happens when the user executes the node twice in the same KNIME session but with different
                //driver versions (e.g. built in and the user registered driver) since the constructor is cached and
                //thus the constructor of the first versions class loader is used instead of the new class loader
                throw new IllegalStateException(
                    "Please restart KNIME after changing the MS SQL Server JDBC driver version.", throwable);
            }
            if (throwable instanceof Exception) {
                throw (Exception)throwable;
            } else {
                throw new SQLException(throwable.getMessage(), throwable);
            }
        }
    }

    private static Object createBulkCopyOptions(final DBDriver driver, final Lookup lookup,
        final SettingsModelMSSQLLoader settings) throws Throwable {
        final Class<?> bulkCopyOptionClass =
            driver.getDriverClass("com.microsoft.sqlserver.jdbc.SQLServerBulkCopyOptions", false)
                .orElseThrow(MSSQLDBLoader::streamDriverTypeException);
        final Constructor<?> constructor = bulkCopyOptionClass.getConstructor();
        final Object bulkCopyOption = constructor.newInstance();

        final MethodHandle setBatchSizeHandle =
            lookup.findVirtual(bulkCopyOptionClass, "setBatchSize", methodType(void.class, int.class));
        setBatchSizeHandle.invokeWithArguments(bulkCopyOption, settings.getBatchSize());

        final MethodHandle setBulkCopyTimeoutHandle =
            lookup.findVirtual(bulkCopyOptionClass, "setBulkCopyTimeout", methodType(void.class, int.class));
        setBulkCopyTimeoutHandle.invokeWithArguments(bulkCopyOption, settings.getBulkCopyTimeout());

        final MethodHandle setCheckConstraintsHandle =
            lookup.findVirtual(bulkCopyOptionClass, "setCheckConstraints", methodType(void.class, boolean.class));
        setCheckConstraintsHandle.invokeWithArguments(bulkCopyOption, settings.isCheckConstraints());

        final MethodHandle setFireTriggersHandle =
            lookup.findVirtual(bulkCopyOptionClass, "setFireTriggers", methodType(void.class, boolean.class));
        setFireTriggersHandle.invokeWithArguments(bulkCopyOption, settings.isFireTriggers());

        final MethodHandle setKeepIdentiyHandle =
            lookup.findVirtual(bulkCopyOptionClass, "setKeepIdentity", methodType(void.class, boolean.class));
        setKeepIdentiyHandle.invokeWithArguments(bulkCopyOption, settings.isKeepIdentity());

        final MethodHandle setKeepNullsHandle =
            lookup.findVirtual(bulkCopyOptionClass, "setKeepNulls", methodType(void.class, boolean.class));
        setKeepNullsHandle.invokeWithArguments(bulkCopyOption, settings.isKeepNulls());

        final MethodHandle setTableLockHandle =
            lookup.findVirtual(bulkCopyOptionClass, "setTableLock", methodType(void.class, boolean.class));
        setTableLockHandle.invokeWithArguments(bulkCopyOption, settings.isTableLock());

        final MethodHandle setAllowEncryptedValueModificationsHandle = lookup.findVirtual(bulkCopyOptionClass,
            "setAllowEncryptedValueModifications", methodType(void.class, boolean.class));
        setAllowEncryptedValueModificationsHandle.invokeWithArguments(bulkCopyOption,
            settings.isAllowEncryptedValueModifications());

        return bulkCopyOption;
    }

}
