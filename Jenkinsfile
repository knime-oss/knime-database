#!groovy
def BN = BRANCH_NAME == "master" || BRANCH_NAME.startsWith("releases/") ? BRANCH_NAME : "master"

library "knime-pipeline@$BN"

properties([
    pipelineTriggers([
        upstream("knime-workbench/${env.BRANCH_NAME.replaceAll('/', '%2F')}" +
            ", knime-kerberos/${env.BRANCH_NAME.replaceAll('/', '%2F')}")
    ]),
	parameters(workflowTests.getConfigurationsAsParameters()),
    buildDiscarder(logRotator(numToKeepStr: '5')),
    disableConcurrentBuilds()
])

def ecrPrefix = "910065342149.dkr.ecr.eu-west-1.amazonaws.com/"

buildConfigurations = [
  Tycho: {
    knimetools.defaultTychoBuild('org.knime.update.database')
  },
  InMemory: {
    inMemoryDbTest()
  },
 Postgres: {
    dbTest(
      dbName: "postgres",
      containerImage: ecrPrefix + "knime/postgres:12",
      envArgs: ["POSTGRES_USER=knime01", "POSTGRES_PASSWORD=password"],
      ports: [5432],
    )
 },

  Mysql5: {
    dbTest(
      dbName: "mysql.5",
      genericName: "mysql",
      containerImage: ecrPrefix + "knime/mysql5",
      envArgs: ["MYSQL_ROOT_PASSWORD=root", "MYSQL_DATABASE=knime01", "MYSQL_USER=knime01", "MYSQL_PASSWORD=password" ],
      ports: [3306],
    )
  },
  Mysql8: {
    dbTest(
      dbName: "mysql.8",
      genericName: "mysql",
      containerImage: ecrPrefix + "knime/mysql8",
      envArgs: [ "MYSQL_ROOT_PASSWORD=root", "MYSQL_DATABASE=knime01", "MYSQL_USER=knime01", "MYSQL_PASSWORD=password" ],
      port: [3306],
    )
  },
]

try { 
    // parallel build steps
    parallel buildConfigurations

    withEnv([ "KNIME_POSTGRES_USER=knime01", "KNIME_POSTGRES_PASSWORD=password",
              "KNIME_MYSQL_USER=root", "KNIME_MYSQL_PASSWORD=password",
              "KNIME_MONGODB_USER=root", "KNIME_MONGODB_PASSWORD=password"
    ]) {
        workflowTests.runTests(
            dependencies: [
                repositories: [
                    'knime-database',
                    'knime-kerberos',
                    'knime-testing-internal',
                    'knime-filehandling',
                    'knime-jep',
                    'knime-chemistry',
                    'knime-stats',
                    'knime-datageneration',
                    'knime-pmml-translation',
                    'knime-timeseries',
                    'knime-distance',
                    'knime-jfreechart',
                    'knime-virtual',
                    'knime-excel',
                    'knime-js-base',
                    'knime-ensembles',
                    'knime-expressions',
                    'knime-streaming'
                ]
            ],
            sidecarContainers: [
                [ image: "${dockerTools.ECR}/knime/postgres:12", namePrefix: "POSTGRES", port: 5432, 
                    envArgs: [
                        "POSTGRES_USER=${env.KNIME_POSTGRES_USER}", "POSTGRES_PASSWORD=${env.KNIME_POSTGRES_PASSWORD}",
                        "POSTGRES_DB=knime_testing"
                    ]
                ],
                [ image: "${dockerTools.ECR}/knime/mysql5", namePrefix: "MYSQL", port: 3306, 
                    envArgs: ["MYSQL_ROOT_PASSWORD=${env.KNIME_MYSQL_PASSWORD}"]
                ],
                [ image: "mongo:3.6-xenial", namePrefix: "MONGODB", port: 27017, 
                    envArgs: ["MONGO_INITDB_ROOT_USERNAME=${env.KNIME_MONGODB_USER}", "MONGO_INITDB_ROOT_PASSWORD=${env.KNIME_MONGODB_PASSWORD}"]
                ]                
            ]
        )
    }

    // finally: run sonarqube
    stage('Sonarqube analysis') {
        env.lastStage = env.STAGE_NAME
        configs = workflowTests.ALL_CONFIGURATIONS.collect() + ['mysql.5', 'mysql.8', 'postgres', 'in-memory-dbs']
        workflowTests.runSonar(configs)
    }
} catch (ex) {
    currentBuild.result = 'FAILURE'
    throw ex
} finally {
    notifications.notifyBuild(currentBuild.result);
}

// build function definitions

def inMemoryDbTest(){
  node("maven && java11") {
    try {
      // Run verification
      stage("Testing in memory databases"){
        env.lastStage = env.STAGE_NAME
        checkout scm

        withMaven(options: [artifactsPublisher(disabled: true)]) {
          withCredentials([usernamePassword(credentialsId: 'ARTIFACTORY_CREDENTIALS', passwordVariable: 'ARTIFACTORY_PASSWORD', usernameVariable: 'ARTIFACTORY_LOGIN')]) {

            def testParams = "-Dknime.h2.enable=true -Dknime.sqlite.enable=true -Dknime.msaccess.enable=true"

            withEnv(["TEST_PARAMS=${testParams}","DB_NAME=in-memory-dbs" ]) {
              sh '''
                mvn -Dmaven.test.failure.ignore=true -Dknime.p2.repo=${P2_REPO} ${TEST_PARAMS} clean verify -P test

                dirs_with_runs=$(find . -name jacoco.exec -exec dirname {} \\;)

                if [[ -n $dirs_with_runs ]]; then
                    reports=$(find . -name jacoco.xml | grep "${dirs_with_runs}" | cut -c3-)

                    for r in $reports
                    do
                        cp "$r" "jacoco-junit-${DB_NAME}-${r//\\//-}"
                    done
                fi
              '''
            }
            // stash coverage data
            stash name: 'in-memory-dbs', includes: 'jacoco-*.xml'

             // Collect test results
             junit allowEmptyResults: true, testResults: '**/target/surefire-reports/TEST-*.xml'
          }
        }
      }
    } catch (ex) {
        currentBuild.result = 'FAILURE'
        throw ex
    } 
  }
}

def dbTest(Map args = [:]) {
  node("maven && java11") {
    def sidecars = dockerTools.createSideCarFactory()
    
    try {
      // verification
      stage("Testing: ${args.dbName}"){
        env.lastStage = env.STAGE_NAME

        checkout scm

        String containerImage = args.containerImage
        List envArgs = args.envArgs as List
        String dbName = args.dbName
        List ports = args.ports as List

        // launch sidecar container with database
        sh """
		      set +x
		      \$(aws ecr get-login --region eu-west-1 --no-include-email)
		      set -x
	      """
        def container = sidecars.createSideCar(containerImage, dbName, envArgs, ports).start()
     
        withMaven(options: [artifactsPublisher(disabled: true)]) {
          withCredentials([usernamePassword(credentialsId: 'ARTIFACTORY_CREDENTIALS', passwordVariable: 'ARTIFACTORY_PASSWORD', usernameVariable: 'ARTIFACTORY_LOGIN')]) {

            // define maven properties to override
		    def testParams
            if(args?.genericName){
             // we need to enable both the generic database and the specific subinstance, the host parameter is set to the generic property  
                testParams = "-Dknime.${args.genericName}.enable=true -Dknime.${args.genericName}.host=${container.getContainerIP()} -Dknime.${args.dbName}.enable=true "
            } else {
              // regular case, we can just enable the database and set the host parameter
                testParams = "-Dknime.${args.dbName}.enable=true -Dknime.${args.dbName}.host=${container.getContainerIP()}"
            }

            // run tests and collect coverage results
            withEnv(["TEST_PARAMS=${testParams}", "DB_NAME=${dbName}"]) {
              sh '''
              mvn -Dmaven.test.failure.ignore=true -Dknime.p2.repo=${P2_REPO} ${TEST_PARAMS} clean verify -P test
              dirs_with_runs=$(find . -name jacoco.exec -exec dirname {} \\;)

              if [[ -n $dirs_with_runs ]]; then
                  reports=$(find . -name jacoco.xml | grep "${dirs_with_runs}" | cut -c3-)

                  for r in $reports
                  do
                      cp "$r" "jacoco-junit-${DB_NAME}-${r//\\//-}"
                  done
              fi
              '''
            }

            // stash coverage data
            stash name: dbName, includes: 'jacoco-*.xml'

             // Collect test results
            junit allowEmptyResults: true, testResults: '**/target/surefire-reports/TEST-*.xml'
          }
        }
      }
    } catch (ex) {
        currentBuild.result = 'FAILURE'
        throw ex
    } finally {
        // Stop and remove all sidecar containers
        sidecars.close()
    }
  }
}
/* vim: set shiftwidth=4 expandtab smarttab: */
