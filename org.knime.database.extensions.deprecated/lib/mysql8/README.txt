Copyright (c) 2000, 2018, Oracle and/or its affiliates. All rights reserved.

This is a release of MySQL Connector/J, a JDBC Type 4 driver for MySQL.

License information can be found in the LICENSE file.

This distribution may include materials developed by third parties.
For license and attribution notices for these materials, please refer to the
LICENSE file. 

For more information on MySQL Connector/J, visit 
  http://dev.mysql.com/doc/connector-j/8.0/en/

For additional downloads and the source of MySQL Connector/J, visit
  http://dev.mysql.com/downloads

MySQL Connector/J is brought to you by the MySQL team at Oracle.

The libraries in the jdbc folder are automatically downloaded from Maven
(https://mvnrepository.com/artifact/mysql/mysql-connector-java/8.0.27) using the dependencies specified in the
../fetch_jars/pom.xml file.

protobuf-java-2.6.0.jar is present in this directory for licensing transparency only. MySQL Connector/J 8.0.11
already bundles (shades) the Protocol Buffers runtime internally, so this JAR is not placed on the driver
classpath by the DriverLocator and is excluded from the fetch_jars pom.