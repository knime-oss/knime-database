package org.knime.database.test;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Properties;

import org.knime.database.api.DBType;

/**
 *
 * @author Viktor Buria, KNIME.com
 */
public class OracleDatabase extends AbstractDatabase<OracleDBValidator> {

	public static OracleBuilder builder() {
		return new OracleBuilder();
	}

	private OracleDatabase(final DBType dbType, final String url, final Properties jdbcProperties,
			final OracleDBValidator dbValidator) {
		super(dbType, url, jdbcProperties, dbValidator);
	}

	@Override
	protected void cleanDatabase() throws SQLException {
		getValidator().getConnection().createStatement().execute(
				"BEGIN\r\n" +
				"   FOR cur_rec IN (SELECT object_name, object_type\r\n" +
				"                     FROM user_objects\r\n" +
				"                    WHERE object_type IN\r\n" +
				"                             ('TABLE',\r\n" +
				"                              'VIEW',\r\n" +
				"                              'PACKAGE',\r\n" +
				"                              'PROCEDURE',\r\n" +
				"                              'FUNCTION',\r\n" +
				"                              'SEQUENCE',\r\n" +
				"                              'SYNONYM',\r\n" +
				"                              'PACKAGE BODY'\r\n" +
				"                             ))\r\n" +
				"   LOOP\r\n" +
				"      BEGIN\r\n" +
				"         IF cur_rec.object_type = 'TABLE'\r\n" +
				"         THEN\r\n" +
				"            EXECUTE IMMEDIATE    'DROP '\r\n" +
				"                              || cur_rec.object_type\r\n" +
				"                              || ' \"'\r\n" +
				"                              || cur_rec.object_name\r\n" +
				"                              || '\" CASCADE CONSTRAINTS';\r\n" +
				"         ELSE\r\n" +
				"            EXECUTE IMMEDIATE    'DROP '\r\n" +
				"                              || cur_rec.object_type\r\n" +
				"                              || ' \"'\r\n" +
				"                              || cur_rec.object_name\r\n" +
				"                              || '\"';\r\n" +
				"         END IF;\r\n" +
				"      EXCEPTION\r\n" +
				"         WHEN OTHERS\r\n" +
				"         THEN\r\n" +
				"            DBMS_OUTPUT.put_line (   'FAILED: DROP '\r\n" +
				"                                  || cur_rec.object_type\r\n" +
				"                                  || ' \"'\r\n" +
				"                                  || cur_rec.object_name\r\n" +
				"                                  || '\"'\r\n" +
				"                                 );\r\n" +
				"      END;\r\n" +
				"   END LOOP;\r\n" +
				"END;");
	}

	public static class OracleBuilder extends AbstractRemoteBuilder<OracleBuilder, OracleDatabase> {

		private static final String DB_URL_PREFIX = "jdbc:oracle:thin:@";
		private static final String PROP_INIT_SQL = "INIT";

		private String m_schema = "XE";

		private OracleBuilder() {
			super(DBType.ORACLE, "knime01", "password", "localhost", 1521);
		}

		@Override
		public OracleBuilder withInitialScript(final String script) {
			Objects.requireNonNull(script);
			return withProperty(PROP_INIT_SQL, script);
		}

		public OracleBuilder withSchema(final String schema) {
			Objects.requireNonNull(schema);
			m_schema = schema;
			return this;
		}

		@Override
		@SuppressWarnings("resource")
		public OracleDatabase build() throws SQLException {
			final String jdbcUrl = DB_URL_PREFIX + m_host + ":" + m_port + "/" + m_schema;
			final Connection validatorConnection = createConnection(m_dbType, jdbcUrl, m_jdbcProperties);
			final OracleDBValidator dbValidator = new OracleDBValidator(validatorConnection);
			return new OracleDatabase(m_dbType, jdbcUrl, m_jdbcProperties, dbValidator);
		}

	}

}
