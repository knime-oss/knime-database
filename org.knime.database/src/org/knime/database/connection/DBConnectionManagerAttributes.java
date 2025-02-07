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

package org.knime.database.connection;

import java.time.ZoneId;

import org.knime.database.attribute.Attribute;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.attribute.AttributeGroup;
import org.knime.database.connection.impl.DBConnectionManager;
import org.knime.database.util.DerivableProperties;

/**
 * {@link Attribute} definitions for the {@link DBConnectionManager}.
 *
 * @author Viktor Buria
 */
public final class DBConnectionManagerAttributes {

    /**
     * Default host name regular expression which matches the most common URLs e.g., Postgres, MySQL, SQL Server,
     * Oracle etc.
     */
    protected static final String DEFAULT_HOST_REGEX = ".*(?:@|//)([^:;,/\\\\]*).*";

    /**
     * Attribute that contains the JDBC properties.
     */
    public static final Attribute<DerivableProperties> ATTRIBUTE_JDBC_PROPERTIES;

    /**
     * Attribute that defines the fetch size to be applied to data retrieval operations.
     */
    public static final Attribute<Integer> ATTRIBUTE_FETCH_SIZE;

    /**
     * Attribute that contains the query for validating that a connection is usable.
     */
    public static final Attribute<String> ATTRIBUTE_VALIDATION_QUERY;

    /**
     * Metadata attribute group.
     * @since 4.7
     */
    public static final AttributeGroup ATTRIBUTE_GROUP_METADATA =
        new AttributeGroup("knime.db.connection.metadata.configure", "Metadata");

    /**
     * Attribute that enables or disables retrieving metadata in configure method for database nodes.
     */
    public static final Attribute<Boolean> ATTRIBUTE_METADATA_IN_CONFIGURE_ENABLED;

    /**
     * Attribute that defines a time interval in seconds to wait before canceling a metadata retrieval in configure
     * method.
     */
    public static final Attribute<Integer> ATTRIBUTE_METADATA_IN_CONFIGURE_TIMEOUT;

    /**
     * Attribute that enables or disables logger for JDBC operations.
     */
    public static final Attribute<Boolean> ATTRIBUTE_JDBC_LOGGER_ENABLED;

    /**
     * Attribute that enables or disables ERROR logging for JDBC operations.
     */
    public static final Attribute<Boolean> ATTRIBUTE_JDBC_LOGGER_LOG_ERRORS;

    /**
     * Attribute that indicates to attempt canceling JDBC statements upon node execution cancellation.
     */
    public static final Attribute<Boolean> ATTRIBUTE_STATEMENT_CANCELLATION_ENABLED;

    /**
     * Attribute that defines how frequently to check whether JDBC statement cancellation is to be attempted.
     * <p>
     * The time unit is milliseconds.
     * </p>
     */
    public static final Attribute<Integer> ATTRIBUTE_STATEMENT_CANCELLATION_POLLING_PERIOD;

    /**
     * Attribute that indicates to append the JDBC parameters to the URL rather than to pass them to the driver in a
     * properties object.
     */
    public static final Attribute<Boolean> ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL;

    /**
     * Attribute that holds the initial JDBC parameter separator in the JDBC URL e.g. the character that precedes the
     * parameters in the JDBC URL.
     */
    public static final Attribute<String> ATTRIBUTE_APPEND_JDBC_INITIAL_PARAMETER_SEPARATOR;

    /**
     * Attribute that holds the string to append after the last JDBC parameter, if any parameter has been appended.
     */
    public static final Attribute<String> ATTRIBUTE_APPEND_JDBC_LAST_PARAMETER_SUFFIX;

    /**
     * Attribute that holds the JDBC parameter separator e.g. a semicolon.
     */
    public static final Attribute<String> ATTRIBUTE_APPEND_JDBC_PARAMETER_SEPARATOR;

    /**
     * Attribute that indicates to append the user name and password to the URL rather than to pass them to the driver
     * in a properties object.
     */
    public static final Attribute<Boolean> ATTRIBUTE_APPEND_JDBC_USER_AND_PASSWORD_TO_URL;

    /**
     * Attribute that contains the time-zone of the connection.
     * <p>
     * This attribute is not currently used, see AP-11856 for details about the current date and time handling approach.
     * </p>
     */
    public static final Attribute<ZoneId> ATTRIBUTE_TIME_ZONE;

    /**
     * Attribute that indicates to assume sufficient transaction support and to attempt transaction operations.
     */
    public static final Attribute<Boolean> ATTRIBUTE_TRANSACTION_ENABLED;

    /**
     * Attribute that enables or disables the restoration of the database connection when an executed connector node
     * is loaded.
     */
    public static final Attribute<Boolean> ATTRIBUTE_RESTORE_CONNECTION;

    /**
     * Attribute that enables or disables the reconnection to the database if the connection has become invalid.
     */
    public static final Attribute<Boolean> ATTRIBUTE_RECONNECT;

    /**
     * Attribute defines the timeout to use when reconnecting to the database if the connection has become invalid.
     */
    public static final Attribute<Integer> ATTRIBUTE_RECONNECT_TIMEOUT;

    /**
     * The attribute defines the amount of time that a connection can remain idle before it is closed automatically.
     * @since 5.1
     */
    public static final Attribute<Integer> ATTRIBUTE_IDLE_CONNECTION_TIMEOUT;

    /**
     * Attribute that defines the connection initialization statement.
     * @since 4.5
     */
    public static final Attribute<String> ATTRIBUTE_INIT_STATEMENT;

    /**
     * Attribute that defines the name of the Kerberos service to use for constraint delegation.
     * @since 4.5
     */
    public static final Attribute<String> ATTRIBUTE_KERBEROS_CONSTRAINT_DELEGATION_SERVICE;

    /**
     * Attribute that defines the regular expression to detect the host name in the JDBC URL.
     * This is only necessary if the generic DB connector node is used to establish the connection.
     * @since 4.5
     */
    public static final Attribute<String> ATTRIBUTE_KERBEROS_CONSTRAINT_DELEGATION_HOST_REGEX;

    /**
     * Attribute that defines the regular expression to detect the host name in the JDBC URL.
     * This is only necessary if the generic DB connector node is used to establish the connection.
     * @since 5.1
     */
    public static final Attribute<String> ATTRIBUTE_KERBEROS_CONSTRAINT_DELEGATION_HOSTNAMES;

    /**
     * The {@link AttributeCollection} {@linkplain #getAttributes() of} {@link DBConnectionManager}.
     */
    private static final AttributeCollection ATTRIBUTES;

    private static final Boolean DEFAULT_CONNECTION_RESTORE = Boolean.FALSE;

    private static final Boolean DEFAULT_CONNECTION_RECONNECT = Boolean.FALSE;

    private static final Integer DEDAULT_CONNECTION_RECONNECT_TIMEOUT = 0;

    private static final Integer MINIMUM_CONNECTION_RECONNECT_TIMEOUT = 0;

    private static final Integer DEFAULT_IDLE_CONNECTION_TIMEOUT = 0;

    private static final Integer MINIMUM_IDLE_CONNECTION_TIMEOUT = 0;

    private static final int DEFAULT_FETCH_SIZE = 10_000;

    private static final String DEFAULT_VALIDATION_QUERY = "";

    private static final boolean DEFAULT_METADATA_IN_CONFIGURE_ENABLED = false;

    private static final int DEFAULT_METADATA_IN_CONFIGURE_TIMEOUT = 3;

    private static final int MINIMUM_METADATA_IN_CONFIGURE_TIMEOUT = 1;

    private static final int DEFAULT_STATEMENT_CANCELLATION_POLLING_PERIOD = 1_000;

    private static final int MAXIMUM_STATEMENT_CANCELLATION_POLLING_PERIOD = 5_000;

    private static final int MINIMUM_STATEMENT_CANCELLATION_POLLING_PERIOD = 100;

    static {
        final AttributeCollection.Builder builder = AttributeCollection.builder();
        // No group
        ATTRIBUTE_JDBC_PROPERTIES = builder.add(Accessibility.EDITABLE, "knime.db.connection.jdbc.properties",
            new DerivableProperties(), "JDBC Parameters", null);
        ATTRIBUTE_FETCH_SIZE =
            builder.add(Accessibility.EDITABLE, "knime.db.connection.jdbc.fetch_size", DEFAULT_FETCH_SIZE, "Fetch size",
                "Hint for the JDBC driver about the number of rows that should be fetched from the"
                    + " database when more rows are needed.<p><strong>Valid range:</strong> [0,)</p>",
                fetchSize -> fetchSize >= 0);

        // Connection
        ATTRIBUTE_VALIDATION_QUERY = builder.setGroup(new AttributeGroup("knime.db.connection", "Connection")).add(
            Accessibility.EDITABLE, "knime.db.connection.validation_query", DEFAULT_VALIDATION_QUERY,
            "Validation query",
            "The query to be executed for validating that a connection is ready for use."
                + "<br>If no query is specified KNIME calls the Connection.isValid() method to validate the connection."
                + "<br>Only errors are checked, no result is required.");
        ATTRIBUTE_TIME_ZONE = builder.add(Accessibility.HIDDEN, "knime.db.connection.time_zone", ZoneId.of("UTC"),
            "Time-zone", "Currently not used.");

        ATTRIBUTE_RESTORE_CONNECTION =
            builder.add(Accessibility.EDITABLE, "knime.db.connection.restore", DEFAULT_CONNECTION_RESTORE,
                "Restore database connection", "Enables or disables the restoration of the database connection "
                + "when an executed connector node is loaded.");

        ATTRIBUTE_RECONNECT =
                builder.add(Accessibility.EDITABLE, "knime.db.connection.reconnect", DEFAULT_CONNECTION_RECONNECT,
                    "Automatically reconnect to database", "Enables or disables the reconnection to the database if "
                    + "the connection is invalid. "
                    + "<br>Connection depending object will no longer exist after reconnection.");

        ATTRIBUTE_RECONNECT_TIMEOUT =
                builder.add(Accessibility.EDITABLE, "knime.db.connection.reconnect.timeout",
                    DEDAULT_CONNECTION_RECONNECT_TIMEOUT, "Reconnect to database timeout (seconds)",
                    "Time interval in seconds to wait before canceling the reconnection to the database."
                    + "<br>A value of <strong>0</strong> inidcates the standard connection timeout."
                    + "<p><strong>Valid range:</strong> [" + MINIMUM_CONNECTION_RECONNECT_TIMEOUT + ",)</p>",
                    value -> value >= MINIMUM_CONNECTION_RECONNECT_TIMEOUT);

        ATTRIBUTE_IDLE_CONNECTION_TIMEOUT =
                builder.add(Accessibility.EDITABLE, "knime.db.connection.idle.timeout",
                    DEFAULT_IDLE_CONNECTION_TIMEOUT, "Automatically close idle connection timeout (seconds)",
                    "Time interval in seconds that a database connection can remain idle "
                    + "before it gets closed automatically.<br>A value of <strong>0</strong> "
                    + "disables the automatic closing of idle connections."
                    + "<p><strong>Valid range:</strong> [" + MINIMUM_IDLE_CONNECTION_TIMEOUT + ",)</p>",
                    value -> value >= MINIMUM_IDLE_CONNECTION_TIMEOUT);

        ATTRIBUTE_INIT_STATEMENT = builder.add(Accessibility.HIDDEN, "knime.db.connection.init_statement", "",
            "Connection initialization statement", "This statement is executed by the framework right after the "
                + "connection to the database was established.");

        ATTRIBUTE_KERBEROS_CONSTRAINT_DELEGATION_SERVICE = builder.add(Accessibility.HIDDEN,
            "knime.db.connection.kerberos_delegation.service", "", "Service name for Kerberos constraint delegation",
            "The name of the service constraint delegation should be used for. Only relevant during Server execution.");
        ATTRIBUTE_KERBEROS_CONSTRAINT_DELEGATION_HOST_REGEX = builder.add(Accessibility.HIDDEN,
            "knime.db.connection.kerberos_delegation.host_regex", DEFAULT_HOST_REGEX,
            "JDBC Url hostname regex", "Regular expression to extract the host name from the JDBC URL. "
                + "Host name should be the first group. Only relevant during Server execution.");
        ATTRIBUTE_KERBEROS_CONSTRAINT_DELEGATION_HOSTNAMES = builder.add(Accessibility.HIDDEN,
            "knime.db.connection.kerberos_delegation.hostnames", "",
            "Hostname list", "Comma separated list of hostnames that should be used for constrained delegation. "
                + "Only relevant during Server execution.");
        // Metadata
        ATTRIBUTE_METADATA_IN_CONFIGURE_ENABLED =
            builder.setGroup(ATTRIBUTE_GROUP_METADATA).add(
                Accessibility.EDITABLE, "knime.db.connection.metadata.configure.enabled",
                DEFAULT_METADATA_IN_CONFIGURE_ENABLED, "Retrieve in configure",
                "Enables or disables retrieving metadata in configure method for database nodes.");
        ATTRIBUTE_METADATA_IN_CONFIGURE_TIMEOUT =
            builder.add(Accessibility.EDITABLE, "knime.db.connection.metadata.configure.timeout",
                DEFAULT_METADATA_IN_CONFIGURE_TIMEOUT, "Retrieve in configure timeout (seconds)",
                "Time interval in seconds to wait before canceling a metadata retrieval in configure method."
                    + "<p><strong>Valid range:</strong> [" + MINIMUM_METADATA_IN_CONFIGURE_TIMEOUT + ",)</p>",
                value -> value >= MINIMUM_METADATA_IN_CONFIGURE_TIMEOUT);

        // JDBC logger
        ATTRIBUTE_JDBC_LOGGER_ENABLED =
            builder.setGroup(new AttributeGroup("knime.db.connection.logger", "JDBC logger")).add(
                Accessibility.EDITABLE, "knime.db.connection.logger.enabled", false, "Enable",
                "Enables or disables logger for JDBC operations.");
        ATTRIBUTE_JDBC_LOGGER_LOG_ERRORS = builder.add(Accessibility.HIDDEN, "knime.db.connection.logger.log.errors",
            false, "Log errors", "Enables or disables ERROR logging for JDBC operations.");

        // Statement cancellation
        ATTRIBUTE_STATEMENT_CANCELLATION_ENABLED = builder
            .setGroup(new AttributeGroup("knime.db.connection.statement.cancellation", "JDBC statement cancellation"))
            .add(Accessibility.EDITABLE, "knime.db.connection.statement.cancellation.enabled", true, "Enable",
                "Enables or disables JDBC statement cancellation attempts when node execution is canceled.");
        ATTRIBUTE_STATEMENT_CANCELLATION_POLLING_PERIOD = builder.add(Accessibility.EDITABLE,
            "knime.db.connection.statement.cancellation.polling_period", DEFAULT_STATEMENT_CANCELLATION_POLLING_PERIOD,
            "Node cancellation polling interval (milliseconds)",
            "The amount of milliseconds to wait between two checking of whether the node execution has been canceled."
                + "<p><strong>Valid range:</strong> [100, 5000]</p>",
            value -> value >= MINIMUM_STATEMENT_CANCELLATION_POLLING_PERIOD
                && value <= MAXIMUM_STATEMENT_CANCELLATION_POLLING_PERIOD);

        //JDBC parameter
        ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL =
            builder.setGroup(new AttributeGroup("knime.db.connection.parameter", "JDBC parameter")).add(
                Accessibility.EDITABLE, "knime.db.connection.parameter.append", false, "Append JDBC parameter to URL",
                "Enables or disables appending of parameter to the JDBC URL "
                    + "instead of passing them as properties.");

        ATTRIBUTE_APPEND_JDBC_INITIAL_PARAMETER_SEPARATOR = builder.add(Accessibility.EDITABLE,
            "knime.db.connection.parameter.append.initial.separator", "?", "JDBC URL initial parameter separator",
            "The character that indicates the start of the parameters in the JDBC URL.");

        ATTRIBUTE_APPEND_JDBC_LAST_PARAMETER_SUFFIX = builder.add(Accessibility.HIDDEN,
            "knime.db.connection.parameter.append.last.suffix", "", "JDBC URL last parameter suffix",
            "The character to be appended after the last parameter in the JDBC URL.");

        ATTRIBUTE_APPEND_JDBC_PARAMETER_SEPARATOR =
            builder.add(Accessibility.EDITABLE, "knime.db.connection.parameter.append.separator", "&",
                "JDBC URL parameter separator", "The character that separates two JDBC parameter in the JDBC URL.");

        ATTRIBUTE_APPEND_JDBC_USER_AND_PASSWORD_TO_URL = builder.add(Accessibility.EDITABLE,
            "knime.db.connection.parameter.append.user_and_password", false, "Append user name and password to URL",
            "Enables or disables appending of the user name and password to the the JDBC URL instead of passing them "
                + "as properties.");

        // Transactions
        ATTRIBUTE_TRANSACTION_ENABLED =
            builder.setGroup(new AttributeGroup("knime.db.connection.transaction", "Transaction")).add(
                Accessibility.HIDDEN, "knime.db.connection.transaction.enabled", true, "Enable",
                "Enables or disables JDBC transaction operations.");

        ATTRIBUTES = builder.build();
    }

    /**
     * Gets the {@linkplain Attribute attributes} of {@link DBConnectionManager}.
     *
     * @return an {@link AttributeCollection} with the {@linkplain Attribute attributes} of {@link DBConnectionManager}.
     */
    public static AttributeCollection getAttributes() {
        return DBConnectionManagerAttributes.ATTRIBUTES;
    }

    private DBConnectionManagerAttributes() {
        throw new UnsupportedOperationException();
    }

}
