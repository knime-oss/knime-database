This plugin contains code that is owned and copyright by Microsoft Corporation or its licensors. 
The library is protected by law, including without limitation copyright
laws and international treaty provisions. Except for the rights explicitly
granted to you in the MIT License, see (LICENSE.txt), all right, title and
interest in the library are reserved.

The Microsoft JDBC Driver for SQL Server is a Type 4 JDBC driver that
provides database connectivity through the standard JDBC application program
interfaces (APIs) available in the Java Platform, Enterprise Editions.


How to update the drivers:

Download the jdbc driver jar:
https://search.maven.org/artifact/com.microsoft.sqlserver/mssql-jdbc/8.2.0.jre8/jar

Download the jdbc auth dll files:
https://search.maven.org/artifact/com.microsoft.sqlserver/mssql-jdbc_auth/8.2.0.x64/dll
https://search.maven.org/artifact/com.microsoft.sqlserver/mssql-jdbc_auth/8.2.0.x86/dll

Replace the current files with the newly download ondes.
- update MANIFEST.MF to refer to the new native dlls
- update MSSQLServerOfficialDriverLocator.java to refer to the the mssql-jdbc-XXX.jar