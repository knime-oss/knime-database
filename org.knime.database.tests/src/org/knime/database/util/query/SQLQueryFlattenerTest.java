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

package org.knime.database.util.query;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;
import org.knime.database.SQLQuery;

/**
 *
 * @author Tobias Koetter, KNIME GmbH, Konstanz, Germany
 */
@SuppressWarnings("javadoc")
public class SQLQueryFlattenerTest {

    @Test
    public void doNotOptimizeSimpleSelect() {
        final SQLQuery inputSQL = new SQLQuery("SELECT * FROM table1 as t1");
        final SQLQueryFlattener flattener = new SQLQueryFlattener(inputSQL);
        assertFalse(flattener.optimized());
        assertEquals(inputSQL, flattener.getOptimizedQuery());
    }

    @Test
    public void doNotOptimizeMultiSubqueries() {
        final SQLQuery inputSQL = new SQLQuery("SELECT * FROM (SELECT * FROM (SELECT * FROM table2 as t2)) as t1");
        final SQLQueryFlattener flattener = new SQLQueryFlattener(inputSQL);
        assertFalse(flattener.optimized());
    }

    @Test
    public void preserveQuoting() {
        final SQLQueryFlattener flattener =
            new SQLQueryFlattener(new SQLQuery("SELECT `mycol`, 'COL1' as 'c' FROM (SELECT * FROM \"table1\") as t"));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT `mycol`, 'COL1' AS 'c' FROM \"table1\" AS t", sql.getQuery());
    }

    @Test
    public void preserveTableSchema() {
        final SQLQueryFlattener flattener =
            new SQLQueryFlattener(new SQLQuery("SELECT * FROM (SELECT * FROM \"myschema\".\"table1\") as t"));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT * FROM \"myschema\".\"table1\" AS t", sql.getQuery());
    }

    @Test
    public void preserveTableDatabaseAndSchema() {
        final SQLQueryFlattener flattener =
            new SQLQueryFlattener(new SQLQuery("SELECT * FROM (SELECT * FROM \"mydb\".\"myschema\".\"table1\") as t"));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT * FROM \"mydb\".\"myschema\".\"table1\" AS t", sql.getQuery());
    }

    @Test
    public void preserveOuterTableAlias() {
        final SQLQueryFlattener flattener =
            new SQLQueryFlattener(new SQLQuery("SELECT t.col1 FROM (SELECT t2.col1 FROM \"table1\" as t2) as t"));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT t.col1 FROM \"table1\" AS t", sql.getQuery());
    }

    @Test
    public void selectAllSubquery() {
        final SQLQueryFlattener flattener =
            new SQLQueryFlattener(new SQLQuery("SELECT * FROM (SELECT * FROM \"table1\") as t"));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT * FROM \"table1\" AS t", sql.getQuery());
    }

    @Test
    public void selectAllSubqueryWithOuterTableAlias() {
        final SQLQueryFlattener flattener =
            new SQLQueryFlattener(new SQLQuery("SELECT t.* FROM (SELECT t2.* FROM \"table1\" as t2) as t"));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT t.* FROM \"table1\" AS t", sql.getQuery());
    }

    @Test
    public void selectAllSubqueryWithInnerTableAlias() {
        final SQLQueryFlattener flattener =
            new SQLQueryFlattener(new SQLQuery("SELECT * FROM (SELECT t2.* FROM \"table1\" as t2) as t"));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT * FROM \"table1\" AS t", sql.getQuery());
    }

    @Test
    public void selectAllOuterWithInnerCols() {
        final SQLQueryFlattener flattener = new SQLQueryFlattener(
            new SQLQuery("SELECT * FROM (SELECT t2.`mycol`, t2.COL1 as c FROM \"table1\" as t2) as t"));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT t.`mycol`, t.COL1 AS c FROM \"table1\" AS t", sql.getQuery());
    }

    @Test
    public void selectAllWithCols() {
        final SQLQueryFlattener flattener = new SQLQueryFlattener(
            new SQLQuery("SELECT *, c as newc FROM (SELECT t2.`mycol`, t2.COL1 as c FROM \"table1\" as t2) as t"));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT t.`mycol`, t.COL1 AS c, t.COL1 AS newc FROM \"table1\" AS t", sql.getQuery());
    }

    @Test
    public void subqueryWithOuterCols() {
        final SQLQueryFlattener flattener =
            new SQLQueryFlattener(new SQLQuery("SELECT `mycol`, COL1 as c FROM (SELECT * FROM \"table1\") as t"));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT `mycol`, COL1 AS c FROM \"table1\" AS t", sql.getQuery());
    }

    @Test
    public void subqueryWithInnerCols() {
        final SQLQueryFlattener flattener =
            new SQLQueryFlattener(new SQLQuery("SELECT * FROM (SELECT `mycol`, COL1 as c FROM \"table1\") as t"));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT `mycol`, COL1 AS c FROM \"table1\" AS t", sql.getQuery());
    }

    @Test
    public void subqueryWithOuterInnerCols() {
        final SQLQueryFlattener flattener =
            new SQLQueryFlattener(new SQLQuery("SELECT c FROM (SELECT `mycol`, COL1 as c FROM \"table1\") as t"));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT COL1 AS c FROM \"table1\" AS t", sql.getQuery());
    }

    @Test
    public void aliasInOuterSelect() {
        final SQLQueryFlattener flattener = new SQLQueryFlattener(
            new SQLQuery("SELECT c as newc, c as secondnewc FROM (SELECT `mycol`, COL1 as c FROM table1) as t"));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT COL1 AS newc, COL1 AS secondnewc FROM table1 AS t", sql.getQuery());
    }

    @Test
    public void expressionsInSelect() {
        final SQLQuery inputSQL =
            new SQLQuery("SELECT c + 20 as newc FROM (SELECT `mycol`, COL1 as c FROM table1) as t");
        final SQLQueryFlattener f = new SQLQueryFlattener(inputSQL);
        final SQLQuery sql = f.getOptimizedQuery();
        assertFalse(f.optimized());
        assertEquals(inputSQL, sql);
    }

    @Test
    public void constantsInSelectNotSupported() {
        final SQLQuery inputSQL = new SQLQuery(
            "SELECT 20 as newc, 'CONSTANT' as myconstant, c FROM (SELECT `mycol`, COL1 as c FROM table1) as t");
        final SQLQueryFlattener f = new SQLQueryFlattener(inputSQL);
        final SQLQuery sql = f.getOptimizedQuery();
        assertFalse(f.optimized());
        assertEquals(inputSQL, sql);
    }

    @Test
    public void withOuterWhere() {
        SQLQueryFlattener flattener = new SQLQueryFlattener(
            new SQLQuery("SELECT a as newa, c as newc FROM (SELECT `mycol` as a, COL1 as c FROM \"table1\") as t "
                + "WHERE t.a = 1 and t.c = 'hallo'"));
        SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals(
            "SELECT `mycol` AS newa, COL1 AS newc FROM \"table1\" AS t WHERE t.`mycol` = 1 AND t.COL1 = 'hallo'",
            sql.getQuery());

        flattener = new SQLQueryFlattener(new SQLQuery("SELECT T.COL_0,T.COL_1,T.COL_2 "
            + "FROM (SELECT C0 AS COL_0, C1 AS COL_1, C2 AS COL_2 FROM PUBLIC.\"queryFlatteningTest\") AS T "
            + "WHERE COL_0 > 0.3 OR COL_1 <= 0.3"));
        sql = flattener.getOptimizedQuery();
        assertEquals("SELECT T.C0 AS COL_0, T.C1 AS COL_1, T.C2 AS COL_2 FROM PUBLIC.\"queryFlatteningTest\" AS T "
            + "WHERE C0 > 0.3 OR C1 <= 0.3", sql.getQuery());
    }

    @Test
    public void withInnerWhere() {
        SQLQueryFlattener flattener = new SQLQueryFlattener(new SQLQuery(
            "SELECT t.c as newc FROM (SELECT `mycol`, COL1 as c FROM \"table1\" WHERE COL1 = 1 and COL2 = 'hallo') as t"));
        SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT t.COL1 AS newc FROM \"table1\" AS t WHERE COL1 = 1 AND COL2 = 'hallo'", sql.getQuery());

        flattener = new SQLQueryFlattener(new SQLQuery(
            "SELECT t.c FROM (SELECT `mycol`, COL1 as c FROM \"table1\" WHERE COL1 = 1 and COL2 = 'hallo') as t"));
        sql = flattener.getOptimizedQuery();
        assertEquals("SELECT t.COL1 AS c FROM \"table1\" AS t WHERE COL1 = 1 AND COL2 = 'hallo'", sql.getQuery());
    }

    @Test
    public void withInnerAndOuterWhere() {
        //multi inner expression with parenthesis
        SQLQueryFlattener flattener = new SQLQueryFlattener(new SQLQuery("SELECT c as newc FROM ("
            + "SELECT `mycol`, COL1 as c, COL2 FROM \"table1\" as t2 WHERE t2.COL1 = 1 and t2.COL2 = 'hallo') AS t "
            + "WHERE t.COL2 > 15 AND t.c = 'DU DA'"));
        SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT COL1 AS newc FROM \"table1\" AS t " + "WHERE (t.COL2 > 15 AND t.COL1 = 'DU DA') AND ("
            + "t.COL1 = 1 AND t.COL2 = 'hallo')", sql.getQuery());

        //single inner expression without parenthesis
        flattener = new SQLQueryFlattener(new SQLQuery(
            "SELECT c as newc FROM (" + "SELECT `mycol`, COL1 as c, COL2 FROM \"table1\" as t2 WHERE t2.COL1 = 1) AS t "
                + "WHERE t.COL2 > 15 AND t.c = 'DU DA'"));
        sql = flattener.getOptimizedQuery();
        assertEquals("SELECT COL1 AS newc FROM \"table1\" AS t " + "WHERE (t.COL2 > 15 AND t.COL1 = 'DU DA') AND "
            + "t.COL1 = 1", sql.getQuery());
    }

    @Test
    public void withInnerAndOuterWhereNoAlias() {
        final SQLQueryFlattener flattener = new SQLQueryFlattener(new SQLQuery("SELECT c as newc FROM ("
            + "SELECT `mycol`, COL1 as c, COL3 FROM \"table1\" as t2 WHERE t2.COL1 = 1 and t2.COL2 = 'hallo')"
            + "WHERE COL3 > 15 AND COL1 = 'DU DA'"));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT COL1 AS newc FROM \"table1\" " + "WHERE (COL3 > 15 AND COL1 = 'DU DA') AND ("
            + "COL1 = 1 AND COL2 = 'hallo')", sql.getQuery());
    }

    @Test
    public void simpleOuterLimit() {
        final SQLQueryFlattener flattener =
            new SQLQueryFlattener(new SQLQuery("SELECT * FROM (SELECT * FROM \"test\")  AS \"t\" LIMIT 100"));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT * FROM \"test\" AS \"t\" LIMIT 100", sql.getQuery());
    }

    @Test
    public void simpleInnerLimit() {
        final SQLQueryFlattener flattener =
            new SQLQueryFlattener(new SQLQuery("SELECT * FROM (SELECT * FROM \"test\" as t2 LIMIT 100)  AS \"t\""));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT * FROM \"test\" AS \"t\" LIMIT 100", sql.getQuery());
    }

    @Test
    public void simpleInnerOuterLimit() {
        SQLQueryFlattener flattener = new SQLQueryFlattener(
            new SQLQuery("SELECT * FROM (SELECT * FROM \"test\" as t2 LIMIT 100)  AS \"t\" LIMIT 10"));
        SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT * FROM \"test\" AS \"t\" LIMIT 10", sql.getQuery());
        flattener = new SQLQueryFlattener(
            new SQLQuery("SELECT * FROM (SELECT * FROM \"test\" as t2 LIMIT 10)  AS \"t\" LIMIT 100"));
        sql = flattener.getOptimizedQuery();
        assertEquals("SELECT * FROM \"test\" AS \"t\" LIMIT 10", sql.getQuery());
    }

    @Test
    public void randomLimit() {
        final SQLQueryFlattener flattener = new SQLQueryFlattener(
            new SQLQuery("SELECT *  FROM (SELECT * FROM \"test\")  AS \"t\" ORDER BY RANDOM() LIMIT 100"));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT * FROM \"test\" AS \"t\" ORDER BY RANDOM() LIMIT 100", sql.getQuery());
    }

    @Test
    public void simpleOuterTop() {
        SQLQueryFlattener flattener =
            new SQLQueryFlattener(new SQLQuery("SELECT TOP 100 * FROM (SELECT * FROM \"test\")  AS \"t\""));
        SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT TOP 100 * FROM \"test\" AS \"t\"", sql.getQuery());
        flattener =
            new SQLQueryFlattener(new SQLQuery("SELECT TOP 100 PERCENT * FROM (SELECT * FROM \"test\")  AS \"t\""));
        sql = flattener.getOptimizedQuery();
        assertEquals("SELECT TOP 100 PERCENT * FROM \"test\" AS \"t\"", sql.getQuery());
    }

    @Test
    public void simpleInnerTop() {
        SQLQueryFlattener flattener =
            new SQLQueryFlattener(new SQLQuery("SELECT * FROM (SELECT TOP 100 * FROM \"test\" as t2)  AS \"t\""));
        SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT TOP 100 * FROM \"test\" AS \"t\"", sql.getQuery());
        flattener = new SQLQueryFlattener(
            new SQLQuery("SELECT * FROM (SELECT TOP 100 PERCENT * FROM \"test\" as t2)  AS \"t\""));
        sql = flattener.getOptimizedQuery();
        assertEquals("SELECT TOP 100 PERCENT * FROM \"test\" AS \"t\"", sql.getQuery());
    }

    @Test
    public void simpleInnerOuterTop() {
        SQLQueryFlattener flattener = new SQLQueryFlattener(
            new SQLQuery("SELECT TOP 10 * FROM (SELECT TOP 100 * FROM \"test\" as t2)  AS \"t\""));
        SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT TOP 10 * FROM \"test\" AS \"t\"", sql.getQuery());
        flattener = new SQLQueryFlattener(
            new SQLQuery("SELECT TOP 100 * FROM (SELECT TOP 10 * FROM \"test\" as t2)  AS \"t\""));
        sql = flattener.getOptimizedQuery();
        assertEquals("SELECT TOP 10 * FROM \"test\" AS \"t\"", sql.getQuery());
        //now with percent
        flattener = new SQLQueryFlattener(
            new SQLQuery("SELECT TOP 10 PERCENT * FROM (SELECT TOP 100 PERCENT * FROM \"test\" as t2)  AS \"t\""));
        sql = flattener.getOptimizedQuery();
        assertEquals("SELECT TOP 10 PERCENT * FROM \"test\" AS \"t\"", sql.getQuery());
        flattener = new SQLQueryFlattener(
            new SQLQuery("SELECT TOP 100 PERCENT * FROM (SELECT TOP 10 PERCENT * FROM \"test\" as t2)  AS \"t\""));
        sql = flattener.getOptimizedQuery();
        assertEquals("SELECT TOP 10 PERCENT * FROM \"test\" AS \"t\"", sql.getQuery());
    }

    @Test
    public void simpleJoin() {
        final SQLQueryFlattener flattener =
            new SQLQueryFlattener(new SQLQuery("SELECT \"t1\".\"Universe_0_0\" AS \"Universe_0_0\","
                + "\"t1\".\"Universe_0_1\" AS \"Universe_0_1\",\"t1\".\"Universe_1_0\" AS \"Universe_1_0\","
                + "\"t1\".\"Universe_1_1\" AS \"Universe_1_1\",\"t1\".\"Cluster Membership\" AS \"Cluster Membership\","
                + "\"t1\".\"myid\" AS \"myid\",\"t2\".\"Universe_0_1\" AS \"Universe_0_1 (#1)\","
                + "\"t2\".\"Universe_1_0\" AS \"Universe_1_0 (#1)\",\"t2\".\"Universe_1_1\" AS \"Universe_1_1 (#1)\","
                + "\"t2\".\"Cluster Membership\" AS \"Cluster Membership (#1)\"  "
                + "FROM (SELECT * FROM \"test\") \"t1\" " + "LEFT JOIN (SELECT * FROM \"test2\") \"t2\" "
                + "ON \"t1\".\"Universe_0_0\"=\"t2\".\"Universe_0_0\" " + "AND \"t1\".\"myid\"=\"t2\".\"myid\""));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT \"t1\".\"Universe_0_0\" AS \"Universe_0_0\", "
            + "\"t1\".\"Universe_0_1\" AS \"Universe_0_1\", \"t1\".\"Universe_1_0\" AS \"Universe_1_0\", "
            + "\"t1\".\"Universe_1_1\" AS \"Universe_1_1\", \"t1\".\"Cluster Membership\" AS \"Cluster Membership\", "
            + "\"t1\".\"myid\" AS \"myid\", \"t2\".\"Universe_0_1\" AS \"Universe_0_1 (#1)\", "
            + "\"t2\".\"Universe_1_0\" AS \"Universe_1_0 (#1)\", \"t2\".\"Universe_1_1\" AS \"Universe_1_1 (#1)\", "
            + "\"t2\".\"Cluster Membership\" AS \"Cluster Membership (#1)\" " + "FROM \"test\" \"t1\" "
            + "LEFT JOIN \"test2\" \"t2\" " + "ON \"t1\".\"Universe_0_0\" = \"t2\".\"Universe_0_0\" "
            + "AND \"t1\".\"myid\" = \"t2\".\"myid\"", sql.getQuery());
    }

    @Test
    public void union() {
        SQLQueryFlattener flattener = new SQLQueryFlattener(
            new SQLQuery("SELECT \"t1\".\"height\" FROM (SELECT * FROM \"public\".\"table1\") AS \"t1\" "
                + "UNION SELECT \"t2\".\"height\"FROM (SELECT * FROM \"public\".\"table2\") AS \"t2\""));
        SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT \"t1\".\"height\" FROM \"public\".\"table1\" AS \"t1\" "
            + "UNION SELECT \"t2\".\"height\" FROM \"public\".\"table2\" AS \"t2\"", sql.getQuery());

        //more complex union including where statements
        flattener = new SQLQueryFlattener(
            new SQLQuery("SELECT \"integers\", 'Bin 1' \"doubles\" FROM (SELECT * FROM \"binningTest\") AS \"T\" "
                + "WHERE \"doubles\" >= -8.1 AND \"doubles\" <= -7.2"
                + " UNION ALL SELECT \"integers\", 'Bin 2' \"doubles\" FROM (SELECT * FROM \"binningTest\") AS \"T\" "
                + "WHERE \"doubles\" > -7 AND \"doubles\" <= -5"
                + " UNION ALL SELECT \"integers\", 'Bin 3' \"doubles\" FROM (SELECT * FROM \"binningTest\") AS \"T\" "
                + "WHERE \"doubles\" > -5 AND \"doubles\" <= -3"
                + " UNION ALL SELECT \"integers\", 'Bin 4' \"doubles\" FROM (SELECT * FROM \"binningTest\") AS \"T\" "
                + "WHERE \"doubles\" > -3 AND \"doubles\" <= -1"
                + " UNION ALL SELECT \"integers\", 'Bin 5' \"doubles\" FROM (SELECT * FROM \"binningTest\") AS \"T\" "
                + "WHERE \"doubles\" > -1 AND \"doubles\" <= 9"
                + " UNION ALL SELECT \"integers\", NULL \"doubles\" FROM (SELECT * FROM \"binningTest\") AS \"T\" "
                + "WHERE \"doubles\" IS NULL"));
        sql = flattener.getOptimizedQuery();
        assertEquals("SELECT \"integers\", 'Bin 1' \"doubles\" FROM \"binningTest\" AS \"T\" "
            + "WHERE \"doubles\" >= -8.1 AND \"doubles\" <= -7.2"
            + " UNION ALL SELECT \"integers\", 'Bin 2' \"doubles\" FROM \"binningTest\" AS \"T\" "
            + "WHERE \"doubles\" > -7 AND \"doubles\" <= -5"
            + " UNION ALL SELECT \"integers\", 'Bin 3' \"doubles\" FROM \"binningTest\" AS \"T\" "
            + "WHERE \"doubles\" > -5 AND \"doubles\" <= -3"
            + " UNION ALL SELECT \"integers\", 'Bin 4' \"doubles\" FROM \"binningTest\" AS \"T\" "
            + "WHERE \"doubles\" > -3 AND \"doubles\" <= -1"
            + " UNION ALL SELECT \"integers\", 'Bin 5' \"doubles\" FROM \"binningTest\" AS \"T\" "
            + "WHERE \"doubles\" > -1 AND \"doubles\" <= 9"
            + " UNION ALL SELECT \"integers\", NULL \"doubles\" FROM \"binningTest\" AS \"T\" "
            + "WHERE \"doubles\" IS NULL", sql.getQuery());
    }

    @Test
    public void orderBy() {
        SQLQueryFlattener flattener = new SQLQueryFlattener(new SQLQuery(
            "SELECT * FROM (SELECT * FROM \"newtable\") AS \"t\" ORDER BY \"t\".\"ID\" DESC, \"t\".\"NAME\""));
        SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT * FROM \"newtable\" AS \"t\" ORDER BY \"t\".\"ID\" DESC, \"t\".\"NAME\"", sql.getQuery());

        //inner order by
        flattener = new SQLQueryFlattener(
            new SQLQuery("SELECT * FROM (SELECT * FROM \"newtable\" AS T2 ORDER BY T2.\"ID\" ASC) AS \"t\""));
        sql = flattener.getOptimizedQuery();
        assertEquals("SELECT * FROM \"newtable\" AS \"t\" ORDER BY \"t\".\"ID\" ASC", sql.getQuery());

        //inner and outer order by
        flattener = new SQLQueryFlattener(
            new SQLQuery("SELECT * FROM (SELECT * FROM \"newtable\" AS T2 ORDER BY T2.\"ID\" ASC) AS \"t\" "
                + "ORDER BY \"t\".\"ID\" DESC, \"t\".\"NAME\""));
        sql = flattener.getOptimizedQuery();
        assertEquals("SELECT * FROM \"newtable\" AS \"t\" ORDER BY \"t\".\"ID\" DESC, \"t\".\"NAME\"", sql.getQuery());
    }

    @Test
    public void simpleGroupBy() {
        final SQLQueryFlattener flattener = new SQLQueryFlattener(
            new SQLQuery("SELECT \"ID\", COUNT(*) AS \"COUNT(*)\", MAX(\"table_1217426327\".\"NAME\") AS \"MAX(NAME)\" "
                + "FROM (SELECT * FROM \"newtable\"" + ") AS \"table_1217426327\" GROUP BY \"ID\""));
        final SQLQuery sql = flattener.getOptimizedQuery();
        assertEquals("SELECT \"ID\", COUNT(*) AS \"COUNT(*)\", MAX(\"table_1217426327\".\"NAME\") AS \"MAX(NAME)\" "
            + "FROM \"newtable\" AS \"table_1217426327\" GROUP BY \"ID\"", sql.getQuery());
    }
}
