package org.knime.database.session.view;

import static org.junit.Assert.assertThat;

import org.hamcrest.Matchers;
import org.hamcrest.core.IsNot;
import org.hamcrest.core.StringContains;
import org.junit.Test;
import org.knime.database.session.CloseableDBSession;
import org.knime.database.testing.framework.AbstractParametrizedDBTest;
import org.knime.database.testing.framework.DBSessionTestHelper;
import org.knime.database.testing.framework.Database;

/**
 * Unit test for {@link DefaultDBSessionInformationProvider}.
 * 
 * @author Gal Rubinstein
 *
 */
@SuppressWarnings("javadoc")
public class DefaultDBSessionInformationProviderTest extends AbstractParametrizedDBTest {

    public DefaultDBSessionInformationProviderTest(final String testsetName, final Database<?> database) {
        super(testsetName, database);
    }

    @Test
    public void whenGivenInformation_thenMarkupGenerated() throws Exception {
        //given
        try (CloseableDBSession session = DBSessionTestHelper.createDBSession(getDatabase())) {
            //when
            DefaultDBSessionInformationProvider provider =
                new DefaultDBSessionInformationProvider(session.getSessionInformation());
            final String markup = provider.getInfoHtml();
            final String databaseTypeName = session.getDBType().getName();
            //then
            assertThat(markup, IsNot.not(Matchers.equalTo(DefaultDBSessionInformationProvider.NO_DATA_MARKUP)));
            assertThat(markup, StringContains.containsString(databaseTypeName));
        }
    }

    @Test
    public void whenInformationMissing_thenNAMarkupReturned() {
        //give
        DefaultDBSessionInformationProvider provider = new DefaultDBSessionInformationProvider(null);
        //when
        final String markup = provider.getInfoHtml();
        //then
        assertThat(markup, Matchers.equalTo(DefaultDBSessionInformationProvider.NO_DATA_MARKUP));
    }

}
