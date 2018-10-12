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
 *   Oct 7, 2017 (Tobias): created
 */
package org.knime.database.port;

import java.io.IOException;
import java.util.Objects;
import java.util.zip.ZipEntry;

import javax.swing.JComponent;

import org.knime.core.data.DataTableSpec;
import org.knime.core.data.util.NonClosableInputStream;
import org.knime.core.data.util.NonClosableOutputStream;
import org.knime.core.node.InvalidSettingsException;
import org.knime.core.node.ModelContent;
import org.knime.core.node.ModelContentRO;
import org.knime.core.node.config.Config;
import org.knime.core.node.port.PortObjectSpec;
import org.knime.core.node.port.PortObjectSpecZipInputStream;
import org.knime.core.node.port.PortObjectSpecZipOutputStream;
import org.knime.database.DBDataObject;
import org.knime.database.DBTableSpec;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.impl.DefaultDBTableSpec;
import org.knime.database.connection.impl.DBConnectionManagerAttributes;
import org.knime.database.session.DBSession;
import org.knime.database.session.DBSessionID;
import org.knime.database.session.DBSessionInformation;

/**
 * {@link PortObjectSpec} implementation that contains {@link DBSessionInformation} to connect to a database and a
 * {@link DBDataObject} that represents a data object within the database.
 *
 * @author Tobias Koetter, KNIME
 */
public final class DBDataPortObjectSpec extends AbstractDBSessionPortObject implements PortObjectSpec {

    /**
     * Creates a data port object specification.
     *
     * @param sessionID the {@linkplain DBSessionInformation database session information}
     * @param dataSupplier the data object supplier
     * @return the {@link DBDataPortObjectSpec} object
     * @throws InvalidSettingsException if settings are invalid
     */
    public static DBDataPortObjectSpec create(final DBSessionID sessionID, final DBDataObjectSupplier dataSupplier)
        throws InvalidSettingsException {
        Objects.requireNonNull(dataSupplier, "dataSupplier");

        final DBSessionPortObjectSpec sessionSpec = new DBSessionPortObjectSpec(sessionID);

        final DBSession session = sessionSpec.getDBSession();

        if (session.getAttributeValues().get(DBConnectionManagerAttributes.ATTRIBUTE_RETRIEVE_METADATA_IN_CONFIGURE)) {
            try {
                final DBDataObject data = dataSupplier.get();
                if (data != null) {
                    return new DBDataPortObjectSpec(session.getID(), data);
                }
            } catch (InvalidSettingsException e) {
                throw e;
            } catch (Exception e) {
                throw new InvalidSettingsException(e);
            }
        }
        return null;
    }

    /**
     * Supplier interface for the {@link DBDataObject}.
     *
     * @author Viktor Buria
     */
    @FunctionalInterface
    public interface DBDataObjectSupplier {

        /**
         * Gets the data object.
         *
         * @return the {@link DBDataObject} object
         * @throws Exception if an exception occurs
         */
        DBDataObject get() throws Exception;
    }

    /**
     * A serializer for {@link DBDataPortObjectSpec}s.
     *
     * @author Tobias Koetter, KNIME
     * @noreference This class is not intended to be referenced by clients.
     */
    public static class Serializer extends PortObjectSpecSerializer<DBDataPortObjectSpec> {

        private static final String ZIP_ENTRY = "DBDataObject";

        private static final String CFG_DATA = "DBData";

        private static final String CFG_SESSION = "DBSession";

        private static final String CFG_QUERY = "sqlQuery";

        private static final String CFG_KNIME_SPEC = "knimeSpec";

        private static final String CFG_DB_SPEC = "dbSpec";

        @SuppressWarnings("resource")
        @Override
        public DBDataPortObjectSpec loadPortObjectSpec(final PortObjectSpecZipInputStream in) throws IOException {
            final ZipEntry ze = in.getNextEntry();
            if (!ze.getName().equals(ZIP_ENTRY)) {
                throw new IOException(String.format("Key \"%s\" does not match expected zip entry name", ze.getName()));
            }
            final ModelContentRO model = ModelContent.loadFromXML(new NonClosableInputStream.Zip(in));
            try {
                final DBSessionID sessionID = DBSessionID.fromConfigRO(model);
                final Config dataConfig = model.getConfig(CFG_DATA);
                final String sql = dataConfig.getString(CFG_QUERY);
                final Config knimeSpecConfig = dataConfig.getConfig(CFG_KNIME_SPEC);
                final DataTableSpec knimeSpec = DataTableSpec.load(knimeSpecConfig);
                final Config dbSpecConfig = dataConfig.getConfig(CFG_DB_SPEC);
                final DBTableSpec dbSpec = DefaultDBTableSpec.load(dbSpecConfig);
                return new DBDataPortObjectSpec(sessionID, new DBDataObject(new SQLQuery(sql), knimeSpec, dbSpec));
            } catch (InvalidSettingsException e) {
                throw new IOException(e);
            }
        }

        @SuppressWarnings("resource")
        @Override
        public void savePortObjectSpec(final DBDataPortObjectSpec portObjectSpec,
            final PortObjectSpecZipOutputStream out) throws IOException {
            final ModelContent model = new ModelContent(CFG_SESSION);
            portObjectSpec.getSessionID().saveToConfigWO(model);
            final DBDataObject dbDataObject = portObjectSpec.getData();
            final Config dataConfig = model.addConfig(CFG_DATA);
            dataConfig.addString(CFG_QUERY, dbDataObject.getQuery().getQuery());
            final Config knimeSpecConfig = dataConfig.addConfig(CFG_KNIME_SPEC);
            final DataTableSpec tableSpec = dbDataObject.getKNIMETableSpec();
            tableSpec.save(knimeSpecConfig);
            final Config dbSpecConfig = dataConfig.addConfig(CFG_DB_SPEC);
            final DefaultDBTableSpec dbTableSpec = (DefaultDBTableSpec)dbDataObject.getDBTableSpec();
            dbTableSpec.save(dbSpecConfig);
            out.putNextEntry(new ZipEntry(ZIP_ENTRY));
            model.saveToXML(new NonClosableOutputStream.Zip(out));
        }
    }

    private final DBDataObject m_data;

    /**
     * Constructs a {@link DBDataPortObjectSpec}.
     *
     * @param sessionID the {@linkplain DBSessionInformation database session information}
     * @param data the {@linkplain DBDataObject database object}
     */
    DBDataPortObjectSpec(final DBSessionID sessionID, final DBDataObject data) {
        super(sessionID);
        m_data = Objects.requireNonNull(data, "data");
    }

    @Override
    public JComponent[] getViews() {
        return new JComponent[]{new DBDataSpecificationView(m_data), getDBSessionInfoView(), getDBDataObjectView()};
    }

    /**
     * Gets a database data object.
     *
     * @return the {@link DBDataObject}
     */
    public DBDataObject getData() {
        return m_data;
    }

    /**
     * Gets a database data view.
     *
     * @return the {@link DBDataObjectView}
     */
    protected DBDataObjectView getDBDataObjectView() {
        return new DBDataObjectView(getData());
    }
}
