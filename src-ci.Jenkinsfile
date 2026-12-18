def commitHash = 'NONEXISTENTCOMMITHASH'
//def targetTuples = [['amd64', 'amd64'], ['arm64', 'aarch64'], ['riscv', 'riscv64']]
def targetTuples = [['amd64', 'amd64']]
def kernconfs = ['GENERIC']

pipeline {
  agent { label 'orchestrator' }
  stages {
    stage('build') {
      agent { label 'builder' }
      steps {
        script {
          dir ("/usr/src") {
            def scmVars = checkout poll: false,
              scm: scmGit(branches: [[name: "${BRANCH_NAME}"]],
                extensions: [cloneOption(noTags: true, reference: '/home/git/src.git', shallow: false)],
                userRemoteConfigs: [[url: 'https://git.FreeBSD.org/src.git']]
              )
            commitHash = scmVars.GIT_COMMIT
          }
          tinderbox commitHash,
            targetTuples: targetTuples,
            kernconfs: kernconfs,
            makeOptions: config.buildMakeOptions
        }
      }
    }
    stage('test') {
      parallel {
        stage('amd64') {
          steps {
            build job: "test-amd64/${BRANCH_NAME}",
              parameters: [
                string(name: 'SRC_COMMIT_HASH', value: commitHash)
              ]
          }
        }
        //stage('aarch64') {
        //  steps {
        //    build job: "test-aarch64/${BRANCH_NAME}",
        //      parameters: [
        //        string(name: 'SRC_COMMIT_HASH', value: commitHash)
        //      ]
        //  }
        //}
        // stage('riscv64') {
        //   steps {
        //     build job: "test-riscv64/${BRANCH_NAME}",
        //       parameters: [
        //         string(name: 'SRC_COMMIT_HASH', value: commitHash)
        //       ]
        //   }
        // }
        // stage('dtrace amd64') {
        //   steps {
        //     build job: "dtrace-test-amd64/${BRANCH_NAME}",
        //       parameters: [
        //         string(name: 'SRC_COMMIT_HASH', value: commitHash)
        //       ]
        //   }
        // }
        // stage('dtrace aarch64') {
        //   steps {
        //     build job: "dtrace-test-aarch64/${BRANCH_NAME}",
        //       parameters: [
        //         string(name: 'SRC_COMMIT_HASH', value: commitHash)
        //       ]
        //   }
        // }
        // stage('dtrace riscv64') {
        //   steps {
        //     build job: "dtrace-test-riscv64/${BRANCH_NAME}",
        //       parameters: [
        //         string(name: 'SRC_COMMIT_HASH', value: commitHash)
        //       ]
        //   }
        // }
      }
    }
  }
}
