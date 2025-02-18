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

package org.knime.database.node.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.knime.database.node.TestConstants.EXTERNAL_TO_KNIME_MAPPING_DATA;
import static org.knime.database.node.TestConstants.KNIME_TO_EXTERNAL_MAPPING_DATA;
import static org.knime.database.node.TestConstants.TEST_SESSION_ID;
import static org.knime.database.node.util.DBNodeDialogHelper.asDBDataPortObjectSpec;
import static org.knime.database.node.util.DBNodeDialogHelper.asDBPortObject;
import static org.knime.database.node.util.DBNodeDialogHelper.asDBSessionPortObjectSpec;
import static org.knime.database.node.util.DBNodeDialogHelper.asDataTableSpec;
import static org.knime.database.node.util.DBNodeDialogHelper.getDBSession;
import static org.knime.database.node.util.DBNodeDialogHelper.getDBSessionSummary;
import static org.knime.database.node.util.DBNodeDialogHelper.isRemoteContext;

import java.sql.JDBCType;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.knime.core.data.DataColumnSpecCreator;
import org.knime.core.data.DataTableSpec;
import org.knime.core.data.def.StringCell;
import org.knime.core.node.NotConfigurableException;
import org.knime.database.DBDataObject;
import org.knime.database.DBTableSpec;
import org.knime.database.SQLQuery;
import org.knime.database.agent.metadata.impl.DefaultDBTableSpec;
import org.knime.database.model.DBColumn;
import org.knime.database.model.impl.DefaultDBColumn;
import org.knime.database.node.testing.framework.helper.DBHelper;
import org.knime.database.port.DBDataPortObject;
import org.knime.database.port.DBDataPortObjectSpec;
import org.knime.database.port.DBPortObject;
import org.knime.database.port.DBSessionPortObject;
import org.knime.database.port.DBSessionPortObjectSpec;
import org.knime.database.session.DBSessionID;

@SuppressWarnings("javadoc")
public class DBNodeDialogHelperTest {

    @SuppressWarnings("deprecation")
    private static final DBSessionPortObject VALID_SESSION_PO =
        new DBSessionPortObject(TEST_SESSION_ID, KNIME_TO_EXTERNAL_MAPPING_DATA, EXTERNAL_TO_KNIME_MAPPING_DATA);

    @SuppressWarnings("deprecation")
    private static final DBSessionPortObject INVALID_SESSION_PO =
        new DBSessionPortObject(new DBSessionID("notExistingDBsession"), KNIME_TO_EXTERNAL_MAPPING_DATA,
            EXTERNAL_TO_KNIME_MAPPING_DATA);

    private static final DBDataPortObject VALID_DB_DATA_PO;

    private static final DBDataPortObject INVALID_DB_DATA_PO;

    private static final DataTableSpec TABLE_SPEC;

    static {
        final DataColumnSpecCreator specCreator = new DataColumnSpecCreator("Test", StringCell.TYPE);
        specCreator.setName("Test2");
        specCreator.setType(StringCell.TYPE);
        TABLE_SPEC = new DataTableSpec(specCreator.createSpec());
        final DBTableSpec dbTableSpec = new DefaultDBTableSpec(new DBColumn[] {
            new DefaultDBColumn("Test", JDBCType.VARCHAR, "Varchar"),
            new DefaultDBColumn("Test2", JDBCType.VARCHAR, "Varchar")});
        final DBDataObject dbDataObject = new DBDataObject(new SQLQuery("SELECT * FROM TABLE"), TABLE_SPEC, dbTableSpec);
        VALID_DB_DATA_PO = new DBDataPortObject(VALID_SESSION_PO, dbDataObject);
        INVALID_DB_DATA_PO = new DBDataPortObject(INVALID_SESSION_PO, dbDataObject);
    }

    @BeforeEach
    public void setUpBeforeClass() throws Exception {
        DBHelper.registerDefaultDBSession();
    }

    @AfterEach
    public void tearDownAfterClass() throws Exception {
        DBHelper.disposeDatabase();
    }

    /**
     * Test method for
     * {@link org.knime.database.node.util.DBNodeDialogHelper#asDataTableSpec( org.knime.core.node.port.PortObjectSpec)}.
     * @throws NotConfigurableException
     */
    @Test
    public void testAsDataTableSpec() throws NotConfigurableException {
        assertThrows(NotConfigurableException.class, () -> asDataTableSpec(null));
        assertThrows(NotConfigurableException.class,
            () -> asDataTableSpec(VALID_SESSION_PO.getSpec()));
        final DataTableSpec tableSpec2 = asDataTableSpec(TABLE_SPEC);
        assertEquals(TABLE_SPEC, tableSpec2);
    }

    /**
     * Test method for
     * {@link org.knime.database.node.util.DBNodeDialogHelper#asDBDataPortObjectSpec(
     * org.knime.core.node.port.PortObjectSpec)}.
     * @throws NotConfigurableException
     */
    @Test
    public void testAsDBDataPortObjectSpecPortObjectSpec() throws NotConfigurableException {
        assertThrows(NotConfigurableException.class, () -> asDBDataPortObjectSpec(null));

        assertThrows(NotConfigurableException.class, () -> asDBDataPortObjectSpec(TABLE_SPEC));

        final NotConfigurableException exception = assertThrows(NotConfigurableException.class,
            () -> asDBDataPortObjectSpec(INVALID_DB_DATA_PO.getSpec()));
        assertEquals(exception.getMessage(), PortObjectSpecHelper.MSG_MISSING_CONNECTION);

        final DBDataPortObjectSpec spec = VALID_DB_DATA_PO.getSpec();
        final DBDataPortObjectSpec spec2 = asDBDataPortObjectSpec(spec);
        assertEquals(spec, spec2);
    }

    /**
     * Test method for
     * {@link org.knime.database.node.util.DBNodeDialogHelper#asDBDataPortObjectSpec(
     * org.knime.core.node.port.PortObjectSpec, boolean)}.
     * @throws NotConfigurableException
     */
    @Test
    public void testAsDBDataPortObjectSpecPortObjectSpecBoolean() throws NotConfigurableException {
        assertThrows(NotConfigurableException.class, () -> asDBDataPortObjectSpec(null, true));
        assertNull(asDBDataPortObjectSpec(null, false));

        assertThrows(NotConfigurableException.class, () -> asDBDataPortObjectSpec(TABLE_SPEC, true));
        assertThrows(NotConfigurableException.class, () -> asDBDataPortObjectSpec(TABLE_SPEC, false));

        final NotConfigurableException exception = assertThrows(NotConfigurableException.class,
            () -> asDBDataPortObjectSpec(INVALID_DB_DATA_PO.getSpec(), true));
        assertEquals(exception.getMessage(), PortObjectSpecHelper.MSG_MISSING_CONNECTION);
        final NotConfigurableException exception2 = assertThrows(NotConfigurableException.class,
            () -> asDBDataPortObjectSpec(INVALID_DB_DATA_PO.getSpec(), false));
        assertEquals(exception2.getMessage(), PortObjectSpecHelper.MSG_MISSING_CONNECTION);

        final DBDataPortObjectSpec spec = VALID_DB_DATA_PO.getSpec();
        final DBDataPortObjectSpec spec2 = asDBDataPortObjectSpec(spec, true);
        assertEquals(spec, spec2);
        final DBDataPortObjectSpec spec3 = asDBDataPortObjectSpec(spec, false);
        assertEquals(spec, spec3);
    }

    /**
     * Test method for
     * {@link org.knime.database.node.util.DBNodeDialogHelper#asDBDataPortObjectSpec(
     * org.knime.core.node.port.PortObjectSpec, boolean, boolean)}.
     * @throws NotConfigurableException
     */
    @Test
    public void testAsDBDataPortObjectSpecPortObjectSpecBooleanBoolean() throws NotConfigurableException {
        assertThrows(NotConfigurableException.class, () -> asDBDataPortObjectSpec(null, true, true));
        assertNull(asDBDataPortObjectSpec(null, false, false));

        assertThrows(NotConfigurableException.class, () -> asDBDataPortObjectSpec(TABLE_SPEC, true, true));
        assertThrows(NotConfigurableException.class, () -> asDBDataPortObjectSpec(TABLE_SPEC, true, false));

        final NotConfigurableException exception = assertThrows(NotConfigurableException.class,
            () -> asDBDataPortObjectSpec(INVALID_DB_DATA_PO.getSpec(), true, true));
        assertEquals(exception.getMessage(), PortObjectSpecHelper.MSG_MISSING_CONNECTION);
        final DBDataPortObjectSpec specI = INVALID_DB_DATA_PO.getSpec();
        final DBDataPortObjectSpec specI2 = asDBDataPortObjectSpec(specI, true, false);
        assertEquals(specI, specI2);

        final DBDataPortObjectSpec spec = VALID_DB_DATA_PO.getSpec();
        final DBDataPortObjectSpec spec2 = asDBDataPortObjectSpec(spec, true, true);
        assertEquals(spec, spec2);
        final DBDataPortObjectSpec spec3 = asDBDataPortObjectSpec(spec, true, false);
        assertEquals(spec, spec3);
    }

    /**
     * Test method for
     * {@link org.knime.database.node.util.DBNodeDialogHelper#asDBPortObject( org.knime.core.node.port.PortObjectSpec)}.
     * @throws NotConfigurableException
     */
    @Test
    public void testAsDBPortObjectPortObjectSpec() throws NotConfigurableException {
        assertThrows(NotConfigurableException.class, () -> asDBPortObject(null));

        assertThrows(NotConfigurableException.class, () -> asDBPortObject(TABLE_SPEC));

        final NotConfigurableException exception = assertThrows(NotConfigurableException.class,
            () -> asDBPortObject(INVALID_SESSION_PO.getSpec()));
        assertEquals(exception.getMessage(), PortObjectSpecHelper.MSG_MISSING_CONNECTION);

        final DBSessionPortObjectSpec spec = VALID_SESSION_PO.getSpec();
        final DBPortObject spec2 = asDBPortObject(spec);
        assertEquals(spec, spec2);
    }

    /**
     * Test method for
     * {@link org.knime.database.node.util.DBNodeDialogHelper#asDBPortObject(
     * org.knime.core.node.port.PortObjectSpec, boolean)}.
     * @throws NotConfigurableException
     */
    @Test
    public void testAsDBPortObjectPortObjectSpecBoolean() throws NotConfigurableException {
        assertThrows(NotConfigurableException.class, () -> asDBPortObject(null, true));
        assertNull(asDBPortObject(null, false));

        assertThrows(NotConfigurableException.class, () -> asDBPortObject(TABLE_SPEC, true));
        assertThrows(NotConfigurableException.class, () -> asDBPortObject(TABLE_SPEC, false));

        final NotConfigurableException exception = assertThrows(NotConfigurableException.class,
            () -> asDBPortObject(INVALID_SESSION_PO.getSpec(), true));
        assertEquals(exception.getMessage(), PortObjectSpecHelper.MSG_MISSING_CONNECTION);
        final NotConfigurableException exception2 = assertThrows(NotConfigurableException.class,
            () -> asDBPortObject(INVALID_SESSION_PO.getSpec(), false));
        assertEquals(exception2.getMessage(), PortObjectSpecHelper.MSG_MISSING_CONNECTION);

        final DBSessionPortObjectSpec spec = VALID_SESSION_PO.getSpec();
        final DBPortObject spec2 = asDBPortObject(spec, true);
        assertEquals(spec, spec2);
        final DBPortObject spec3 = asDBPortObject(spec, false);
        assertEquals(spec, spec3);
    }

    /**
     * Test method for
     * {@link org.knime.database.node.util.DBNodeDialogHelper#asDBPortObject(
     * org.knime.core.node.port.PortObjectSpec, boolean, boolean)}.
     * @throws NotConfigurableException
     */
    @Test
    public void testAsDBPortObjectPortObjectSpecBooleanBoolean() throws NotConfigurableException {
        assertNull(asDBPortObject(null, false, true));
        assertNull(asDBPortObject(null, false, false));

        assertThrows(NotConfigurableException.class, () -> asDBPortObject(TABLE_SPEC, false, true));
        assertThrows(NotConfigurableException.class, () -> asDBPortObject(TABLE_SPEC, false, false));

        final DBSessionPortObjectSpec spec = INVALID_SESSION_PO.getSpec();
        final NotConfigurableException exception = assertThrows(NotConfigurableException.class,
            () -> asDBPortObject(spec, false, true));
        assertEquals(exception.getMessage(), PortObjectSpecHelper.MSG_MISSING_CONNECTION);
        final DBPortObject dbPortObject = asDBPortObject(spec, false, false);
        assertEquals(dbPortObject, spec);


        final DBSessionPortObjectSpec oSpec = VALID_SESSION_PO.getSpec();
        final DBPortObject spec2 = asDBPortObject(oSpec, false, true);
        assertEquals(oSpec, spec2);
        final DBPortObject spec3 = asDBPortObject(oSpec, false, false);
        assertEquals(oSpec, spec3);
    }

    /**
     * Test method for
     * {@link org.knime.database.node.util.DBNodeDialogHelper#asDBSessionPortObjectSpec(
     * org.knime.core.node.port.PortObjectSpec)}.
     * @throws NotConfigurableException
     */
    @Test
    public void testAsDBSessionPortObjectSpecPortObjectSpec() throws NotConfigurableException {
        assertThrows(NotConfigurableException.class, () -> asDBSessionPortObjectSpec(null));

        assertThrows(NotConfigurableException.class, () -> asDBSessionPortObjectSpec(TABLE_SPEC));

        final NotConfigurableException exception = assertThrows(NotConfigurableException.class,
            () -> asDBSessionPortObjectSpec(INVALID_SESSION_PO.getSpec()));
        assertEquals(exception.getMessage(), PortObjectSpecHelper.MSG_MISSING_CONNECTION);

        final DBSessionPortObjectSpec spec = VALID_SESSION_PO.getSpec();
        final DBSessionPortObjectSpec spec2 = asDBSessionPortObjectSpec(spec);
        assertEquals(spec, spec2);
    }

    /**
     * Test method for
     * {@link org.knime.database.node.util.DBNodeDialogHelper#asDBSessionPortObjectSpec(
     * org.knime.core.node.port.PortObjectSpec, boolean)}.
     * @throws NotConfigurableException
     */
    @Test
    public void testAsDBSessionPortObjectSpecPortObjectSpecBoolean() throws NotConfigurableException {
        assertThrows(NotConfigurableException.class, () -> asDBSessionPortObjectSpec(null, true));
        assertNull(asDBSessionPortObjectSpec(null, false));

        assertThrows(NotConfigurableException.class, () -> asDBSessionPortObjectSpec(TABLE_SPEC, true));
        assertThrows(NotConfigurableException.class, () -> asDBSessionPortObjectSpec(TABLE_SPEC, false));

        final NotConfigurableException exception = assertThrows(NotConfigurableException.class,
            () -> asDBSessionPortObjectSpec(INVALID_SESSION_PO.getSpec(), true));
        assertEquals(exception.getMessage(), PortObjectSpecHelper.MSG_MISSING_CONNECTION);
        final NotConfigurableException exception2 = assertThrows(NotConfigurableException.class,
            () -> asDBSessionPortObjectSpec(INVALID_SESSION_PO.getSpec(), false));
        assertEquals(exception2.getMessage(), PortObjectSpecHelper.MSG_MISSING_CONNECTION);

        final DBSessionPortObjectSpec spec = VALID_SESSION_PO.getSpec();
        final DBSessionPortObjectSpec spec2 = asDBSessionPortObjectSpec(spec, true);
        assertEquals(spec, spec2);
        final DBSessionPortObjectSpec spec3 = asDBSessionPortObjectSpec(spec, false);
        assertEquals(spec, spec3);
    }

    /**
     * Test method for
     * {@link org.knime.database.node.util.DBNodeDialogHelper#asDBSessionPortObjectSpec(
     * org.knime.core.node.port.PortObjectSpec, boolean, boolean)}.
     * @throws NotConfigurableException
     */
    @Test
    public void testAsDBSessionPortObjectSpecPortObjectSpecBooleanBoolean() throws NotConfigurableException {
        assertThrows(NotConfigurableException.class, () -> asDBSessionPortObjectSpec(null, true, true));
        assertNull(asDBSessionPortObjectSpec(null, false, false));

        assertThrows(NotConfigurableException.class, () -> asDBSessionPortObjectSpec(TABLE_SPEC, true, true));
        assertThrows(NotConfigurableException.class, () -> asDBSessionPortObjectSpec(TABLE_SPEC, true, false));

        final NotConfigurableException exception = assertThrows(NotConfigurableException.class,
            () -> asDBSessionPortObjectSpec(INVALID_SESSION_PO.getSpec(), true, true));
        assertEquals(exception.getMessage(), PortObjectSpecHelper.MSG_MISSING_CONNECTION);
        final DBSessionPortObjectSpec specI = INVALID_SESSION_PO.getSpec();
        final DBSessionPortObjectSpec specI2 = asDBSessionPortObjectSpec(specI, true, false);
        assertEquals(specI, specI2);

        final DBSessionPortObjectSpec spec = VALID_SESSION_PO.getSpec();
        final DBSessionPortObjectSpec spec2 = asDBSessionPortObjectSpec(spec, true, true);
        assertEquals(spec, spec2);
        final DBSessionPortObjectSpec spec3 = asDBSessionPortObjectSpec(spec, true, false);
        assertEquals(spec, spec3);
    }

    /**
     * Test method for
     * {@link org.knime.database.node.util.DBNodeDialogHelper#getDBSession( org.knime.database.port.DBPortObject)}.
     */
    @Test
    public void testGetDBSessionDBPortObject() {
        assertEquals(Optional.empty(), getDBSession(null));
        assertEquals(Optional.empty(), getDBSession(INVALID_SESSION_PO));
        assertEquals(Optional.of(VALID_SESSION_PO.getDBSession()), getDBSession(VALID_SESSION_PO));
    }

    /**
     * Test method for
     * {@link org.knime.database.node.util.DBNodeDialogHelper#getDBSession(
     * org.knime.database.port.DBPortObject, boolean)}.
     * @throws NotConfigurableException
     */
    @Test
    public void testGetDBSessionDBPortObjectBoolean() throws NotConfigurableException {
        assertThrows(NotConfigurableException.class, () -> getDBSession(null, true));
        assertNull(getDBSession(null, false));

        assertThrows(NotConfigurableException.class, () -> getDBSession(INVALID_SESSION_PO, true));
        assertEquals(null, getDBSession(INVALID_SESSION_PO, false));

        assertEquals(VALID_SESSION_PO.getDBSession(), getDBSession(VALID_SESSION_PO, true));
        assertEquals(VALID_SESSION_PO.getDBSession(), getDBSession(VALID_SESSION_PO, false));
    }

    /**
     * Test method for
     * {@link org.knime.database.node.util.DBNodeDialogHelper#getDBSessionSummary(
     * org.knime.database.port.DBPortObject)}.
     */
    @Test
    public void testGetDBSessionSummaryDBPortObject() {
        assertEquals(Optional.empty(), getDBSessionSummary(null));
        assertEquals(Optional.empty(), getDBSessionSummary(INVALID_SESSION_PO));
        assertEquals(Optional.of(VALID_SESSION_PO.getSessionInformation()).get().getID(),
            getDBSessionSummary(VALID_SESSION_PO).get().getID());
    }

    /**
     * Test method for
     * {@link org.knime.database.node.util.DBNodeDialogHelper#getDBSessionSummary(
     * org.knime.database.port.DBPortObject, boolean)}.
     * @throws NotConfigurableException
     */
    @Test
    public void testGetDBSessionSummaryDBPortObjectBoolean() throws NotConfigurableException {

        assertThrows(NotConfigurableException.class, () -> getDBSessionSummary(null, true));
        assertNull(getDBSessionSummary(null, false));

        assertThrows(NotConfigurableException.class, () -> getDBSessionSummary(INVALID_SESSION_PO, true));
        assertEquals(null, getDBSessionSummary(INVALID_SESSION_PO, false));

        assertEquals(VALID_SESSION_PO.getSessionInformation().getID(),
            getDBSessionSummary(VALID_SESSION_PO, true).getID());
        assertEquals(VALID_SESSION_PO.getSessionInformation().getID(),
            getDBSessionSummary(VALID_SESSION_PO, false).getID());
    }

    /**
     * Test method for {@link org.knime.database.node.util.DBNodeDialogHelper#isRemoteContext()}.
     */
    @Test
    public void testIsRemoteContext() {
        //will be always false since the test does not run via remote job execution
        assertFalse(isRemoteContext());
    }

}
