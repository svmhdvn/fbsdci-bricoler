def commitHash = 'XXX'

pipeline {
  agent { label 'orchestrator' }
  stages {
    stage('lint (LLVM)') {
      agent { label 'builder' }
      steps {
        script {
          dir ("${HOME}/f/src") {
            // Checkout once to pin all matrix builds to the same commitHash.
            // Show all new commits since the last build in the changelog.
            def scmVars = checkout poll: false, changelog: true,
              scm: scmGit(branches: [[name: "${BRANCH_NAME}"]],
                extensions: [cloneOption(noTags: true, reference: '/home/git/src.git', shallow: false)],
                userRemoteConfigs: [[url: 'https://git.FreeBSD.org/src.git']])
            commitHash = scmVars.GIT_COMMIT
          }
          tinderbox commitHash,
            makeOptions: config.commonMakeOptions, // + ['-DMAKE_ALL_KERNELS']
            // Supported platforms: https://www.freebsd.org/platforms
            targetTuples: [
              ['amd64', 'amd64'],
              ['arm', 'armv7'],
              ['arm64', 'aarch64'],
              ['powerpc', 'powerpc64'],
              ['powerpc', 'powerpc64le'],
              ['riscv', 'riscv64'],
            ]
        }
      }
    }
    stage('lint (GCC)') {
      matrix {
        axes {
          axis {
            name 'GCC_VERSION'
            values 'gcc15' // TODO , 'gcc16'
          }
          axis {
            name 'TARGET_TUPLE'
            values 'amd64/amd64', 'arm/armv7', 'arm64/aarch64', 'powerpc/powerpc64', 'powerpc/powerpc64le', 'riscv/riscv64'
          }
        }
        stages {
          stage('LINT') {
            agent { label 'builder' }
            steps {
              script {
                dir ("${HOME}/f/src") {
                  // Checkout again on the real builder node to
                  // ensure that the local tree contains the commitHash.
                  // Ignore the changelog this time.
                  checkout poll: false, changelog: false,
                    scm: scmGit(branches: [[name: "${BRANCH_NAME}"]],
                      extensions: [cloneOption(noTags: true, reference: '/home/git/src.git', shallow: false)],
                      userRemoteConfigs: [[url: 'https://git.FreeBSD.org/src.git']])
                }
                def targetTuple = "${TARGET_TUPLE}".split('/')
                tinderbox commitHash,
                  toolchain: "${targetTuple[1]}-${GCC_VERSION}",
                  makeOptions: config.commonMakeOptions, // + ['-DMAKE_ALL_KERNELS']
                  targetTuples: [targetTuple]
              }
            }
          }
        }
      }
    }
  }
}
