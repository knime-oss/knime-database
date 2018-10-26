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

package org.knime.database.port;

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertThat;
import static org.knime.database.node.TestConstants.EXTERNAL_TO_KNIME_TYPE_MAPPING;
import static org.knime.database.node.TestConstants.KNIME_TO_EXTERNAL_TYPE_MAPPING;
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
import java.sql.SQLType;

import org.apache.commons.io.FileUtils;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.knime.core.data.def.IntCell;
import org.knime.core.node.port.PortObjectSpecZipInputStream;
import org.knime.core.node.port.PortObjectSpecZipOutputStream;
import org.knime.database.DBDataObject;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.node.testing.framework.helper.DataHelper;
import org.knime.datatype.mapping.DataTypeMappingConfiguration;

@SuppressWarnings("javadoc")
public class DBPortSerializerTest {

    private static final DBSessionPortObjectSpec SESSION_PORT_OBJECT_SPEC =
        new DBSessionPortObjectSpec(TEST_SESSION_ID, KNIME_TO_EXTERNAL_TYPE_MAPPING, EXTERNAL_TO_KNIME_TYPE_MAPPING);

    private File m_portFile;

    @Before
    public void setUp() throws IOException {
        m_portFile = Files.createTempFile("db_port_", ".zip").toFile();
    }

    @After
    public void tearDown() {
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

        final DataTypeMappingConfiguration<SQLType> knimeToExternal = portObject.getKnimeToExternalTypeMapping();
        assertThat(knimeToExternal, notNullValue());
        assertThat(knimeToExternal.getTypeRules(), not(empty()));

        final DataTypeMappingConfiguration<SQLType> externalToKnime = portObject.getExternalToKnimeTypeMapping();
        assertThat(externalToKnime, notNullValue());
        assertThat(externalToKnime.getTypeRules(), not(empty()));
    }

    @Test
    public void canSaveDBDataPortObjectSpec() throws Exception {
        // given
        final DBDataObject dataObject = getDBDataObject();

        DBHelper.registerDefaultDBSession();

        final DBDataPortObjectSpec portObject;
        try {
            portObject = DBDataPortObjectSpec.create(SESSION_PORT_OBJECT_SPEC, () -> dataObject);
        } finally {
            DBHelper.disposeDatabase();
        }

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

        final DataTypeMappingConfiguration<SQLType> knimeToExternal = portObject.getKnimeToExternalTypeMapping();
        assertThat(knimeToExternal, notNullValue());
        assertThat(knimeToExternal.getTypeRules(), not(empty()));

        final DataTypeMappingConfiguration<SQLType> externalToKnime = portObject.getExternalToKnimeTypeMapping();
        assertThat(externalToKnime, notNullValue());
        assertThat(externalToKnime.getTypeRules(), not(empty()));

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
