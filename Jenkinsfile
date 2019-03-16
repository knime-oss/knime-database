#!groovy
def BN = BRANCH_NAME == "master" || BRANCH_NAME.startsWith("releases/") ? BRANCH_NAME : "master"

library "knime-pipeline@$BN"

properties([
  parameters([
    stringParam(
      name: 'local-p2-repo.url',
      defaultValue: 'https://update.knime.org/analytics-platform/nightly/',
      description: 'KNIME Nightly Target Platform P2 update site url.'
    ),
    stringParam(
      name: 'central-repo.url',
      defaultValue: 'https://repo.maven.apache.org/maven2',
      description: 'Maven Central Repo URL.'
    ),
    booleanParam(
      name: 'TEST_IN_MEMORY_DATABASES_ONLY',
      defaultValue: 'false',
      description: 'Whether or not to test all in-memory databases, e.g. H2.'
    ),
    booleanParam(
      name: 'TEST_H2',
      defaultValue: 'true',
      description: 'Whether or not to test H2.'
    ),
    booleanParam(
      name: 'TEST_SQLITE',
      defaultValue: 'true',
      description: 'Whether or not to test SQLite.'
    ),
    booleanParam(
      name: 'TEST_MSACCESS',
      defaultValue: 'true',
      description: 'Whether or not to test MS Access.'
    ),
    booleanParam(
      name: 'TEST_MYSQL5',
      defaultValue: 'true',
      description: 'Whether or not to test MySQL 5.'
    ),
    booleanParam(
      name: 'TEST_MYSQL8',
      defaultValue: 'true',
      description: 'Whether or not to test MySQL 8.'
    ),
    booleanParam(
      name: 'TEST_POSTGRES',
      defaultValue: 'true',
      description: 'Whether or not to test Postgres.'
    ),
    booleanParam(
      name: 'TEST_DB2',
      defaultValue: 'false',
      description: 'Whether or not to test DB2.'
    ),
    booleanParam(
      name: 'TEST_ORACLE',
      defaultValue: 'true',
      description: 'Whether or not to test Oracle.'
    ),
    booleanParam(
      name: 'TEST_MSSQL',
      defaultValue: 'true',
      description: 'Whether or not to test MS-SQL.'
    ),
    booleanParam(
      name: 'SKIP_CHECKSTYLE',
      defaultValue: 'false',
      description: 'Enable or disable the Checkstyle runner.'
    ),
    booleanParam(
      name: 'SKIP_SPOTBUGS',
      defaultValue: 'false',
      description: 'Enable or disable the SpotBugs runner.'
    ),
    booleanParam(
      name: 'SKIP_JAVADOC',
      defaultValue: 'false',
      description: 'Enable or disable Javadoc generation.'
    )
  ]),

  disableConcurrentBuilds(),
  buildDiscarder(logRotator(numToKeepStr: '5'))
])

node {
  docker.withServer('tcp://proxy1:2375') {
    docker.image(slaves.DEFAULT_JAVA).inside("--network=knime-database_db-net") {
      stage('Clean Workspace') {
        cleanWs()
      }

      stage('Checkout Sources') {
        checkout scm
      }

      stage('Maven/Tycho Build') {
        try {
          withMavenJarsignerCredentials {
            sh '''
              #mvn --settings /var/cache/m2/settings.xml clean install
              mvn --settings /var/cache/m2/settings.xml clean compile -T 1C -Dcheckstyle.skip=${SKIP_CHECKSTYLE} -Dspotbugs.skip=${SKIP_SPOTBUGS} -Dmaven.javadoc.skip=${SKIP_JAVADOC}
            '''
          }
        } catch (ex) {
          if (currentBuild.result == null) {
            currentBuild.result = 'FAILED'
            /*
            emailext (
              subject: "FAILURE in ${env.JOB_NAME} [${env.BUILD_NUMBER}]",
              body: "Failure while building KNOSP update site. Check console output at ${env.BUILD_URL}/console",
              recipientProviders: [[$class: 'DevelopersRecipientProvider'], [$class: 'RequesterRecipientProvider']]
            )
            */
          }
          throw ex
        }
      }

      /*
      stage('Stage Build Artifacts') {
        sh '''
          #!/bin/bash -eux

          if [[ ! -d "/var/cache/build_artifacts/${JOB_NAME}/" ]]; then
            mkdir -p "/var/cache/build_artifacts/${JOB_NAME}/"
          else
            rm -Rf /var/cache/build_artifacts/${JOB_NAME}/*
          fi

          unzip ${WORKSPACE}/knime-core/org.knime.update.core/target/org.knime.update.core_*.zip -d /var/cache/build_artifacts/${JOB_NAME}
        '''
      }
      */

      /*
      stage('Integration Test: Provision Infrastructure') {
      }
      */

      stage('Integration Test: Run...') {
        // Set virtual display ID
        //env.DISPLAY = ':1'

        try {
          // Testing parameters. Parameters from the databases-default.properties could be overriding
          // by adding environment variables.
          /*
          def testParams = [
            'knime.database.in_memory_only=${TEST_IN_MEMORY_DATABASES_ONLY}',
            'knime.database.db2.enable=${TEST_DB2}',
            'knime.database.oracle.enable=${TEST_ORACLE}',
            'knime.database.mssqlserver.enable=${TEST_MSSQL}',
            'knime.database.db2.driver.path=~/ojdbc8.jar'
          ]
          echo "Testing parameters: ${testParams}"
          */

          // Run verification
          //withEnv(testParams) {
          withEnv([]) {
            sh '''
              curl -o ${WORKSPACE}/ojdbc8.jar https://jenkins.devops.knime.com/p2-sites/knime/_drivers/ojdbc8.jar
              mvn --settings /var/cache/m2/settings.xml verify --offline \
                -Dcheckstyle.skip=${SKIP_CHECKSTYLE} \
                -Dspotbugs.skip=${SKIP_SPOTBUGS} \
                -Dmaven.javadoc.skip=${SKIP_JAVADOC} \
                -Dtycho.testArgLine=" \
                  -Dknime.database.in_memory_only=${TEST_IN_MEMORY_DATABASES_ONLY} \
                  -Dknime.database.h2.enable=${TEST_H2} \
                  -Dknime.database.sqlite.enable=${TEST_SQLITE} \
                  -Dknime.database.msaccess.enable=${TEST_MSACCESS} \
                  -Dknime.database.mysql.mysql.MySQL%205.enable=${TEST_MYSQL5} \
                  -Dknime.database.mysql.mysql.MySQL%205.host=knime-database_mysql5_1 \
                  -Dknime.database.mysql.mysql.MySQL%208.enable=${TEST_MYSQL8} \
                  -Dknime.database.mysql.mysql.MySQL%208.host=knime-database_mysql8_1 \
                  -Dknime.database.postgres.enable=${TEST_POSTGRES} \
                  -Dknime.database.postgres.host=knime-database_postgres_1 \
                  -Dknime.database.db2.enable=${TEST_DB2} \
                  -Dknime.database.db2.host=knime-database_db2express_1 \
                  -Dknime.database.oracle.enable=${TEST_ORACLE} \
                  -Dknime.database.oracle.host=knime-database_oracle-xe-11g_1 \
                  -Dknime.database.oracle.driver.path=${WORKSPACE}/ojdbc8.jar \
                  -Dknime.database.mssqlserver.enable=${TEST_MSSQL} \
                  -Dknime.database.mssqlserver.host=knime-database_mssql-server_1 \
                  "
            '''
            /*
            if (isUnix()) {
                sh "'${mvnHome}/bin/mvn' verify --offline ${VALIDATION_SKIP}"
            } else {
                bat(/"${mvnHome}\bin\mvn" verify --offline "${VALIDATION_SKIP}"/)
            }
            */
          }
        } finally {
          junit '**/target/surefire-reports/TEST-*.xml'
        }
      }

      /*
      stage('Integration Test: Cleanup') {
      }
      */
    }

    /*
    docker.withServer('tcp://proxy1:2375') {
      stage('Integration Test: Checkout Sources') {
        checkout([
          $class: 'GitSCM',
          branches: [[name: 'refs/heads/master']],
          doGenerateSubmoduleConfigurations: false,
          extensions: [
            [$class: 'GitLFSPull'],
            [$class: 'CheckoutOption', timeout: 60],
            [$class: 'RelativeTargetDirectory', relativeTargetDir: 'docker']
          ],
          submoduleCfg: [],
          userRemoteConfigs: [[
            credentialsId: 'bitbucket-jenkins',
            url: 'https://bitbucket.org/KNIME/docker'
          ]]
        ])

        checkout([
          $class: 'GitSCM',
          branches: [[name: 'refs/heads/master']],
          doGenerateSubmoduleConfigurations: false,
          extensions: [
            [$class: 'GitLFSPull'],
            [$class: 'CheckoutOption', timeout: 60],
            [$class: 'RelativeTargetDirectory', relativeTargetDir: 'scripts']
          ],
          submoduleCfg: [],
          userRemoteConfigs: [[
            credentialsId: 'bitbucket-jenkins',
            url: 'https://bitbucket.org/KNIME/scripts'
          ]]
        ])
      }

      stage('Integration Test: Provision Infrastructure') {
        sh '''
          cp -R ${WORKSPACE}/scripts/* ${WORKSPACE}/docker/knime/executor/scripts/
        '''

        dir('./docker/knime/executor') {
          sh '''
            docker build -t knime/executor:${KNIME_VERSION}__${JOB_NAME}_b${BUILD_NUMBER} --build-arg KNIME_VERSION=${KNIME_VERSION} --build-arg KNIME_FILE=${KNIME_FILE} --build-arg KNIME_DOWNLOAD_URL=${KNIME_DOWNLOAD_URL} --build-arg KNIME_UPDATE_SITES=${KNIME_UPDATE_SITES} --build-arg KNIME_FEATURES=${KNIME_FEATURES} .
          '''
        }
      }

      stage('Integration Test: Run...') {
        sh '''
          sleep 30
        '''
      }

      stage('Integration Test: Cleanup') {
        sh '''
          docker rmi -f knime/executor:${KNIME_VERSION}__${JOB_NAME}_b${BUILD_NUMBER} .
        '''
      }

      stage('Deploy Build Artifacts') {
        sh '''
          sleep 10
        '''
      }

      stage('Publish P2 Update Site') {
        sh '''
          #!/bin/bash -eux

          #sleep 10

          if [[ ! -d "/var/cache/build_artifacts/${JOB_NAME}/" ]]; then
            mkdir -p "/var/cache/build_artifacts/${JOB_NAME}/"
          else
            rm -Rf /var/cache/build_artifacts/${JOB_NAME}/*
          fi

          unzip ${WORKSPACE}/knime-core/org.knime.update.core/target/org.knime.update.core_*.zip -d /var/cache/build_artifacts/${JOB_NAME}
        '''
      }
    }
    */
  }
}

/* vim: set ts=4: */
