Start docker machine with databases
***********************************
In your docker environment go to the knime-database/org.knime.database.testing/docker/ directory e.g.
cd /c/DEV/GIT/master/knime-database/org.knime.database.testing/docker/

Execute to setup/startup all databases:
docker-compose.exe up -d

For more docker commands see the README.md in the docker folder.


Database settings
*****************
The database.properties file specifies which databases should be used for testing and how they can be accessed.
This file allows you to enable/disable certain databases and to specify the host name and port the db is listening on.
For some databases that do not come with a built in driver e.g. Oracle you need to specify the path to the driver on 
your local hard driver e.g. knime.database.oracle.driver.path=C:\\KNIME\\JDBC\\oracle\\ojdbc8.jar


To run the tests
****************
Go to the knime-database directory e.g cd /c/DEV/GIT/master/knime-database/

Execute to run all tests including javadoc and spotbugs
mvn -Dmaven.javadoc.skip=false -Dspotbugs.skip=false clean verify

Execute to run all tests without javadoc and spotbugs
mvn -Dmaven.javadoc.skip=true -Dspotbugs.skip=true clean verify