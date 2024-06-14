/*
 * ------------------------------------------------------------------------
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
 * ------------------------------------------------------------------------
 */

package org.knime.database.extension.mssql;

import static java.util.Collections.singleton;

import java.util.Collection;
import java.util.Optional;

import org.knime.core.node.message.Message;
import org.knime.core.node.message.MessageBuilder;
import org.knime.database.DBType;
import org.knime.database.attribute.AttributeCollection;
import org.knime.database.attribute.AttributeCollection.Accessibility;
import org.knime.database.connection.DBConnectionManagerAttributes;
import org.knime.database.driver.AbstractDriverLocator;
import org.knime.database.driver.DBDriverLocator;

/**
 * This class contains a Microsoft SQL Server driver definition. The definition will be used by Eclipse extensions API
 * to create a database driver instance.
 *
 * @author Viktor Buria, KNIME AG, Zurich, Switzerland
 */
public class MSSQLServerDriverLocator extends AbstractDriverLocator {

    private static final Message DEPRECATED_MESSAGE;

    static {
        final MessageBuilder builder = Message.builder();
        builder.withSummary("Selected database driver no longer supported.");
        builder.addTextIssue("The selected database driver is outdated and might contain security vulnerabilities. "
            + "It will be moved to a separate extension that requires manual installation with one of the next "
            + "releases.");
        builder.addResolutions("Install the KNIME Microsoft JDBC Driver For SQL Server extension.");
        builder.addResolutions("Register your own driver.");
        DEPRECATED_MESSAGE = builder.build().get();
    }

    /**
     * Driver id.
     */
    public static final String DRIVER_ID = "jTDS for Microsoft SQL Server";

    /**
     * The {@link AttributeCollection} {@linkplain #getAttributes() of} Microsoft SQL Server drivers.
     */
    public static final AttributeCollection ATTRIBUTES;

    static {
        final AttributeCollection.Builder builder =
                AttributeCollection.builder(DBConnectionManagerAttributes.getAttributes());
        builder.add(Accessibility.EDITABLE, DBConnectionManagerAttributes.ATTRIBUTE_VALIDATION_QUERY, "SELECT 0");
        //change only visibility but keep the default values
        builder.add(Accessibility.HIDDEN, DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_PARAMETER_TO_URL);
        builder.add(Accessibility.HIDDEN,
            DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_INITIAL_PARAMETER_SEPARATOR);
        builder.add(Accessibility.HIDDEN, DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_PARAMETER_SEPARATOR);
        builder.add(Accessibility.HIDDEN, DBConnectionManagerAttributes.ATTRIBUTE_APPEND_JDBC_USER_AND_PASSWORD_TO_URL);
        ATTRIBUTES = builder.build();
    }

    /**
     * Default Constructor.
     */
    public MSSQLServerDriverLocator() {
        super(ATTRIBUTES);
    }

    @Override
    public String getDriverId() {
        return DRIVER_ID;
    }

    @Override
    public String getDriverName() {
        return DBDriverLocator.appendDeprecatedName(DRIVER_ID, isDeprecated());
    }

    @Override
    public String getDriverClassName() {
        return "net.sourceforge.jtds.jdbc.Driver";
    }

    @Override
    public DBType getDBType() {
        return MSSQLServer.DB_TYPE;
    }

    @Override
    public Collection<String> getDriverPaths() {
        return singleton("lib/jtds/jtds-1.3.1.jar");
    }

    @Override
    public String getURLTemplate() {
        return "jdbc:jtds:sqlserver://<host>:<port>/[database]";
    }

    @Override
    public boolean isDeprecated() {
        return true;
    }

    @Override
    public Optional<Message> getDeprecatedMessage() {
        return Optional.ofNullable(DEPRECATED_MESSAGE);
    }
}
