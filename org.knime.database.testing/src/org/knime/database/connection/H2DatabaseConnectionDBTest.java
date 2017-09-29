package org.knime.database.connection;

import static java.lang.Boolean.TRUE;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

import java.sql.Connection;

import org.junit.Test;

public class H2DatabaseConnectionDBTest {

	@Test
	public void canCreateH2Connection() throws Exception {
		//when
		H2DatabaseConnectionHelper h2DatabaseConnectionHelper = new H2DatabaseConnectionHelper();
		Connection actual = h2DatabaseConnectionHelper.getConnectionFromConnectionManager();

		//then
		assertThat(actual.isValid(5), is(TRUE));
	}


}
