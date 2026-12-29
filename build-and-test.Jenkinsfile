def commitHash = 'XXX'

pipeline {
  agent { label 'orchestrator' }
  stages {
    stage('build VM images') {
      agent { label 'builder' }
      steps {
        script {
          dir ("${HOME}/f/src") {
            def scmVars = checkout poll: false, changelog: true,
              scm: scmGit(branches: [[name: "${BRANCH_NAME}"]],
                extensions: [cloneOption(noTags: true, reference: '/home/git/src.git', shallow: false)],
                userRemoteConfigs: [[url: 'https://git.FreeBSD.org/src.git']])
            commitHash = scmVars.GIT_COMMIT
          }
          tinderbox commitHash,
            targetTuples: [['amd64', 'amd64'], ['arm64', 'aarch64'], ['riscv', 'riscv64']],
            kernconfs: ['GENERIC', 'GENERIC-KASAN', 'GENERIC-KMSAN'],
            makeOptions: config.buildMakeOptions,
            uploadArtifacts: true
        }
      }
    }
    stage('test all targets') {
      matrix {
        axes {
          axis {
            name 'TARGET_ARCH'
            values 'amd64', 'aarch64', 'riscv64'
          }
        }
        stages {
          stage('test') {
            steps {
              build job: "test-${TARGET_ARCH}/${BRANCH_NAME}",
                parameters: [
                  string(name: 'SRC_COMMIT_HASH', value: commitHash),
                ]
            }
          }
        }
      }
    }
  }
}
