pipeline {
  agent { label 'orchestrator' }
  stages {
    stage('checkout') {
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
    stage('lint universe') {
      matrix {
        axes {
          axis {
            name 'TOOLCHAIN'
            values 'llvm', 'freebsd-gcc15', 'freebsd-gcc16'
          }
        }
        stages {
          stage('buildworld + buildkernel LINT') {
          agent { label 'builder' }
            steps {
              script {
                tinderbox commitHash,
                  makeOptions: config.buildMakeOptions + ['-DMAKE_ALL_KERNELS']
              }
            }
          }
        }
      }
    }
  }
}
