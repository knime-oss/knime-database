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

package org.knime.database.port;

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertThat;
import static org.knime.database.node.TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA;
import static org.knime.database.node.TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA;
import static org.knime.database.node.TestConstants.TEST_DB_TYPE;
import static org.knime.database.node.TestConstants.TEST_SESSION_ID;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Constructor;
import java.nio.file.Files;
import java.sql.JDBCType;
import java.sql.SQLException;

import org.apache.commons.io.FileUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.Assert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.knime.core.data.def.IntCell;
import org.knime.core.node.CanceledExecutionException;
import org.knime.core.node.port.PortObjectSpecZipInputStream;
import org.knime.core.node.port.PortObjectSpecZipOutputStream;
import org.knime.database.DBDataObject;
import org.knime.database.datatype.mapping.DBTypeMappingRegistry;
import org.knime.database.datatype.mapping.DBTypeMappingService;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.datatype.mapping.DataTypeMappingDirection;
import org.knime.node.datatype.mapping.DataTypeMappingConfigurationData;

@SuppressWarnings("javadoc")
public class DBPortSerializerTest {

    private static final DBSessionPortObjectSpec SESSION_PORT_OBJECT_SPEC =
        new DBSessionPortObjectSpec(TEST_SESSION_ID, KNIME_TO_EXTERNAL_MAPPING_DATA, EXTERNAL_TO_KNIME_MAPPING_DATA);

    private File m_portFile;

    @BeforeEach
    public void setUp() throws CanceledExecutionException, IOException, SQLException {
        m_portFile = Files.createTempFile("db_port_", ".zip").toFile();

        DBHelper.registerDefaultDBSession();
    }

    @AfterEach
    public void tearDown() throws SQLException {
        DBHelper.disposeDatabase();

        FileUtils.deleteQuietly(m_portFile);
    }

    @Test
    public void canSaveDBSessionPortObjectSpec() throws Exception {
        // given
        final DBSessionPortObjectSpec.Serializer serializer = new DBSessionPortObjectSpec.Serializer();

        // when
        try (OutputStream fileOutput = new FileOutputStream(m_portFile);
                PortObjectSpecZipOutputStream output = createPortObjectSpecZipOutputStream(fileOutput)) {
            serializer.savePortObjectSpec(SESSION_PORT_OBJECT_SPEC, output);
        }
        // then
        assertThat(m_portFile.exists(), equalTo(true));
        Assert.assertThat(FileUtils.sizeOf(m_portFile), greaterThan(0L));
    }

    @Test
    public void canLoadDBSessionPortObjectSpec() throws Exception {
        // given
        canSaveDBSessionPortObjectSpec();

        final DBSessionPortObjectSpec.Serializer serializer = new DBSessionPortObjectSpec.Serializer();

        // when
        final DBSessionPortObjectSpec portObject;
        try (InputStream fileInput = new FileInputStream(m_portFile);
                PortObjectSpecZipInputStream input = createPortObjectSpecZipInputStream(fileInput)) {
            portObject = serializer.loadPortObjectSpec(input);
        }
        // then
        assertThat(portObject, notNullValue());

        assertThat(portObject.getSessionID(), equalTo(TEST_SESSION_ID));

        final DataTypeMappingConfigurationData knimeToExternal = portObject.getKnimeToExternalTypeMapping();
        assertThat(knimeToExternal, notNullValue());
        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(TEST_DB_TYPE);
        assertThat(knimeToExternal.resolve(mappingService, DataTypeMappingDirection.KNIME_TO_EXTERNAL).getTypeRules(),
            not(empty()));

        final DataTypeMappingConfigurationData externalToKnime = portObject.getExternalToKnimeTypeMapping();
        assertThat(externalToKnime, notNullValue());
        assertThat(externalToKnime.resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME).getTypeRules(),
            not(empty()));
    }

    @Test
    public void canSaveDBDataPortObjectSpec() throws Exception {
        // given
        final DBDataObject dataObject = getDBDataObject();

        final DBDataPortObjectSpec portObject =
            DBDataPortObjectSpec.create(null, SESSION_PORT_OBJECT_SPEC, () -> dataObject);

        final DBDataPortObjectSpec.Serializer serializer = new DBDataPortObjectSpec.Serializer();

        // when
        try (OutputStream fileOutput = new FileOutputStream(m_portFile);
                PortObjectSpecZipOutputStream output = createPortObjectSpecZipOutputStream(fileOutput)) {
            serializer.savePortObjectSpec(portObject, output);
        }
        // then
        assertThat(m_portFile.exists(), equalTo(true));
        Assert.assertThat(FileUtils.sizeOf(m_portFile), greaterThan(0L));
    }

    @Test
    public void canLoadDBDataPortObjectSpec() throws Exception {
        // given
        canSaveDBDataPortObjectSpec();

        final DBDataPortObjectSpec.Serializer serializer = new DBDataPortObjectSpec.Serializer();

        // when
        final DBDataPortObjectSpec portObject;
        try (InputStream fileInput = new FileInputStream(m_portFile);
                PortObjectSpecZipInputStream input = createPortObjectSpecZipInputStream(fileInput)) {
            portObject = serializer.loadPortObjectSpec(input);
        }
        // then
        assertThat(portObject, notNullValue());

        assertThat(portObject.getSessionID(), equalTo(TEST_SESSION_ID));

        final DataTypeMappingConfigurationData knimeToExternal = portObject.getKnimeToExternalTypeMapping();
        assertThat(knimeToExternal, notNullValue());
        final DBTypeMappingService<?, ?> mappingService =
            DBTypeMappingRegistry.getInstance().getDBTypeMappingService(TEST_DB_TYPE);
        assertThat(knimeToExternal.resolve(mappingService, DataTypeMappingDirection.KNIME_TO_EXTERNAL).getTypeRules(),
            not(empty()));

        final DataTypeMappingConfigurationData externalToKnime = portObject.getExternalToKnimeTypeMapping();
        assertThat(externalToKnime, notNullValue());
        assertThat(externalToKnime.resolve(mappingService, DataTypeMappingDirection.EXTERNAL_TO_KNIME).getTypeRules(),
            not(empty()));

        final DBDataObject dataObject = portObject.getData();
        assertThat(dataObject, notNullValue());
        assertThat(dataObject.getQuery().getQuery(), equalTo("SELECT * FROM USER_TABLE"));
    }

    private static PortObjectSpecZipOutputStream createPortObjectSpecZipOutputStream(final OutputStream output)
        throws Exception {
        final Constructor<PortObjectSpecZipOutputStream> constructor =
            PortObjectSpecZipOutputStream.class.getDeclaredConstructor(OutputStream.class);
        constructor.setAccessible(true);

        return constructor.newInstance(output);
    }

    private static PortObjectSpecZipInputStream createPortObjectSpecZipInputStream(final InputStream input)
        throws Exception {
        final Constructor<PortObjectSpecZipInputStream> constructor =
            PortObjectSpecZipInputStream.class.getDeclaredConstructor(InputStream.class);
        constructor.setAccessible(true);

        return constructor.newInstance(input);
    }

    private static DBDataObject getDBDataObject() {
        return DataHelper.dbDataObjectBuilder("SELECT * FROM USER_TABLE").with("ID", IntCell.TYPE, JDBCType.INTEGER)
            .build();
    }

}
