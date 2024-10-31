https://jdbc.postgresql.org/

The libraries in the jdbc folder are automatically downloaded from Maven 
(https://mvnrepository.com/artifact/org.postgresql/postgresql/42.3.1) using the dependencies specified in the
../fetch_jars/pom.xml files. We need to use several fetch jar projects to download different versions of the same driver.

PostgreSQL JDBC Driver (PgJDBC for short) allows Java programs to connect to a PostgreSQL database using standard, database independent Java code. Is an open source JDBC driver written in Pure Java (Type 4), and communicates in the PostgreSQL native network protocol. Because of this, the driver is platform independent; once compiled, the driver can be used on any system.