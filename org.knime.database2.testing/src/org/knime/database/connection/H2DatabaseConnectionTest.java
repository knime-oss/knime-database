package org.knime.database.connection;

import static java.lang.Boolean.TRUE;
import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

import java.sql.Connection;
import java.sql.SQLException;

import org.junit.Test;
import org.knime.database.AbstractDatabaseTest;

public class H2DatabaseConnectionTest extends AbstractDatabaseTest {

	@Test
	public void canCreateH2Connection() throws SQLException {
		//when
		Connection actual = getConnection();
		
		//then
		assertThat(actual.isValid(5), is(TRUE));			
	}
	
	
}
