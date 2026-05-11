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
 *
 * History
 *   Jun 17, 2025 (Martin Sillye, TNG Technology Consulting GmbH): created
 */
package org.knime.database.node.connector.server;

import java.util.Locale;

import org.knime.database.DBType;
import org.knime.database.node.connector.SpecificDBConnectorNodeSettings;
import org.knime.node.parameters.Advanced;
import org.knime.node.parameters.Widget;
import org.knime.node.parameters.layout.Layout;
import org.knime.node.parameters.modification.Modification;
import org.knime.node.parameters.widget.number.NumberInputWidget;
import org.knime.node.parameters.widget.number.NumberInputWidgetValidation;
import org.knime.node.parameters.widget.text.TextInputWidget;
import org.knime.node.parameters.widget.text.TextInputWidgetValidation.PatternValidation.IsNotBlankValidation;

/**
 * Base settings for a server based DB Connector node.
 *
 * @author Martin Sillye, TNG Technology Consulting GmbH
 * @since 5.6
 */
@SuppressWarnings("restriction")
public abstract class UnauthenticatedServerDBConnectorNodeSettings extends SpecificDBConnectorNodeSettings {

    /**
     * @param dbType the database type of the connector node
     * @param port a non-negative integer used as default port
     */
    protected UnauthenticatedServerDBConnectorNodeSettings(final DBType dbType, final int port) {
        super(dbType);
        m_port = port;
    }

    /**
     * Use this modification to modify the descriptions of the host and port settings in the server settings dialog.
     */
    protected abstract static class ServerSettingsDescriptionModification implements Modification.Modifier {

        @Override
        public void modify(final Modification.WidgetGroupModifier group) {
            group.find(HostRef.class).modifyAnnotation(Widget.class).withProperty("description",
                String.format(HostRef.HOST_DESCRIPTION, HostRef.getAOrAnDBType(getDBTypeName()))).modify();
            group.find(PortRef.class).modifyAnnotation(Widget.class)
                .withProperty("description", String.format(PortRef.PORT_DESCRIPTION, getDBTypeName(), getDefaultPort()))
                .modify();
        }

        /**
         * @return the db type as it should be displayed in server settings descriptions.
         */
        protected abstract String getDBTypeName();

        /**
         * Returns the default port for the database type.
         *
         * @return the default port
         */
        protected abstract int getDefaultPort();

    }

    interface HostRef extends Modification.Reference {

        /** Description for the host setting in server settings dialog. */
        String HOST_DESCRIPTION = """
                The hostname (or IP address) of %s server. The corresponding driver URL template variable is \
                <tt>host</tt>.
                """;

        static String getAOrAnDBType(final String dbTypeName) {
            return dbTypeName.toLowerCase(Locale.ENGLISH).matches("^[aeiou].*") ? "an " + dbTypeName
                : "a " + dbTypeName;
        }

    }

    interface PortRef extends Modification.Reference {

        /** Description for the port setting in server settings dialog. */
        String PORT_DESCRIPTION = """
                The port on which the %s server is listening. The default port is %d. The corresponding \
                driver URL template variable is <tt>port</tt>.
                """;

    }

    /**
     * The host.
     */
    @Widget(title = "Hostname", description = """
            The hostname (or IP address) of the server. The corresponding driver URL template variable /
            is <tt>host</tt>.
            """)
    @TextInputWidget(patternValidation = IsNotBlankValidation.class)
    @Layout(LocationSection.class)
    @Modification.WidgetReference(HostRef.class)
    public String m_host;

    static final class MaxPortValidation extends NumberInputWidgetValidation.MaxValidation {
        @Override
        public double getMax() {
            return UnauthenticatedServerDBConnectorSettings.DATABASE_PORT_MAX_VALUE;
        }
    }

    /**
     * The port.
     */
    @Widget(title = "Port", description = """
            The port on which the server is listening. The default port is 5432. The corresponding \
            driver URL template variable is port.
            """)
    @Layout(LocationSection.class)
    @Advanced
    @NumberInputWidget(minValidation = NumberInputWidgetValidation.MinValidation.IsPositiveIntegerValidation.class,
        maxValidation = MaxPortValidation.class)
    @Modification.WidgetReference(PortRef.class)
    public int m_port;

    /**
     * The database name.
     */
    @Widget(title = "Database name", description = """
            The name of the database you want to connect to. The corresponding driver URL template variable is \
            database.
            """)
    @TextInputWidget(patternValidation = IsNotBlankValidation.class)
    @Layout(LocationSection.class)
    @Modification.WidgetReference(DatabaseNameRef.class)
    public String m_databaseName;

    /**
     * Reference interface for the database name field. Can be used in a {@link Modification.Modifier} to hide
     * or modify the database name widget, for database types where a database name is not applicable.
     * @since 5.12
     */
    protected interface DatabaseNameRef extends Modification.Reference {
    }

}
