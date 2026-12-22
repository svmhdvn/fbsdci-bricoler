def commitHash = 'XXX'
def targetTuples = [['amd64', 'amd64'], ['arm64', 'aarch64'], ['riscv', 'riscv64']]
def kernconfs = ['GENERIC', 'GENERIC-KASAN', 'GENERIC-KMSAN', 'LINT']

pipeline {
  agent { label 'orchestrator' }
  stages {
    stage('checkout') {
      agent { label 'builder' }
      steps {
        script {
          dir ("${HOME}/f/src") {
            def scmVars = checkout poll: false,
              scm: scmGit(branches: [[name: "${BRANCH_NAME}"]],
                extensions: [cloneOption(noTags: true, reference: '/home/git/src.git', shallow: false)],
                userRemoteConfigs: [[url: 'https://git.FreeBSD.org/src.git']])
            commitHash = scmVars.GIT_COMMIT
          }
        }
      }
    }
    stage('build all') {
      matrix {
        axes {
          axis {
            name 'TOOLCHAIN'
            values 'llvm', 'freebsd-gcc15', 'freebsd-gcc16'
          }
        }
        stages {
          stage('build') {
            agent { label 'builder' }
            steps {
              script {
                tinderbox commitHash,
                  targetTuples: targetTuples,
                  kernconfs: kernconfs,
                  makeOptions: config.buildMakeOptions
              }
            }
          }
        }
      }
    }
    stage('test all') {
      matrix {
        axes {
          axis {
            name 'TOOLCHAIN'
            values 'llvm', 'freebsd-gcc15', 'freebsd-gcc16'
          }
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
                  string(name: 'TOOLCHAIN', value: env.TOOLCHAIN),
                ]
            }
          }
        }
      }
    }
  }
}
