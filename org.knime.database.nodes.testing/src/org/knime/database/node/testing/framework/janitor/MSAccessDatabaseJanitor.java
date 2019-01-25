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
 */
package org.knime.database.node.testing.framework.janitor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import org.knime.core.node.NodeLogger;
import org.knime.core.node.workflow.FlowVariable;
import org.knime.core.util.PathUtils;
import org.knime.database.DBType;
import org.knime.database.attribute.Attribute;
import org.knime.database.extension.msaccess.MSAccess;
import org.knime.database.extension.msaccess.MSAccessDriverLocator;
import org.knime.database.util.DerivableProperties;

/**
 * Creates temporary databases for testing and sets workflow variables accordingly.
 *
 * @author Mor Kalla
 */
public class MSAccessDatabaseJanitor extends AbstractDatabaseJanitor {

    private static final String INITIAL_DATABASE = "";

    private static final String DB_HOST = "";

    private static final int DB_PORT = -1;

    private static final String DB_USERNAME = "";

    private static final String DB_PASSWORD = "";

    private static final String DEFAULT_SCHEMA = "";

    private static final String DATABASE_TYPE = MSAccess.DB_TYPE.getId();

    private final Path m_tempDir;

    /**
     * Creates a new janitor for MS Access.
     */
    public MSAccessDatabaseJanitor() {
        super(INITIAL_DATABASE, DB_HOST, DB_PORT, DB_USERNAME, DB_PASSWORD, DATABASE_TYPE, DATABASE_TYPE,
            MSAccessDriverLocator.DRIVER_ID, DEFAULT_SCHEMA);
        try {
            m_tempDir = PathUtils.createTempDir("msaccess-tests");
        } catch (final IOException ex) {
            throw new RuntimeException(ex);
        }
    }

    @Override
    public List<FlowVariable> getFlowVariables() {
        final List<FlowVariable> flowvariables = super.getFlowVariables();
        flowvariables
            .add(new FlowVariable(getVariablePrefix() + "db-file", m_tempDir.resolve(getDatabaseName()).toString()));
        return flowvariables;
    }

    @Override
    protected void createDatabase(final String initialDatabase, final String username, final String password,
        final String dbName) throws Exception {
        try (Connection conn = getConnection(m_tempDir.resolve(dbName).toString(), username, password)) {
            executeStatements(conn, "CREATE TABLE xxx (id INTEGER)", "DROP TABLE xxx");
            NodeLogger.getLogger(getClass()).info("Created temporary testing database " + dbName);
        }
    }

    @Override
    protected void dropDatabase(final String initialDatabase, final String username, final String password,
        final String dbName) throws SQLException {
        try {
            Files.deleteIfExists(m_tempDir.resolve(dbName));
        } catch (final Exception ex) {
            //ignore exception since the file is automatically deleted when the JVM is shutdown
        }
    }

    @Override
    protected DBType getDBType() {
        return MSAccess.DB_TYPE;
    }

    @Override
    public String getName() {
        return "NEW MS Access test databases";
    }

    @Override
    public String getID() {
        return "org.knime.database.node.testing.framework.janitor.MSAccessDatabaseJanitor";
    }

    @Override
    protected String getJdbcUrl(final String dbName) {
        final StringBuilder buf = new StringBuilder("jdbc:ucanaccess://" + m_tempDir.resolve(dbName));
        final Attribute<DerivableProperties> props = MSAccessDriverLocator.ATTRIBUTE_JDBC_PROPERTIES;
        jdbcParameter(props, p -> {
            buf.append(";");
            buf.append(p.getLeft());
            buf.append("=");
            buf.append(p.getRight());
            });
        buf.append(";openExclusive=true");
        return  buf.toString();
    }
}
