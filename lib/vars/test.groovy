def call(Map opts = [:], String target, String targetArch) {
  opts.task = opts.task ?: 'freebsd-regression-test-suite'
  opts.memory = opts.memory ?: 16384
  opts.ncpus = opts.ncpus ?: 16
  opts.hypervisor = opts.hypervisor ?: 'qemu'

  // Only override the following parameters if they were explicitly requested.
  // Some bricoler tasks have their own specific config (e.g. dtrace or zfs tests)
  def tests = opts.tests ? "--${opts.task}/tests='${opts.tests.join(' ')}'" : ''
  def packages = opts.packages ? "--freebsd-vm-image/packages='${opts.packages.join(' ')}'" : ''
  def kernelConfig = opts.kernconf ? "--freebsd-src-build/kernel_config='${opts.kernconf}'" : ''
  def installSrcOpts = opts.makeOptions ? "--freebsd-src-build/make_options='${opts.makeOptions.join(' ')}'" : ''

  def objTarball = "obj.${target}.${targetArch}.tar.zst"

  pipeline {
    agent { label "${opts.hypervisor}" }
    parameters {
      string(name: 'SRC_COMMIT_HASH', defaultValue: 'XXX')
      string(name: 'TOOLCHAIN', defaultValue: 'in-tree')
    }
    stages {
      stage('test') {
        steps {
          dir ("${HOME}/f/src") {
            checkout poll: false,
              scm: scmGit(branches: [[name: "${BRANCH_NAME}"]],
                extensions: [cloneOption(noTags: true, reference: '/home/git/src.git', shallow: false)],
                userRemoteConfigs: [[url: 'https://git.FreeBSD.org/src.git']])
          }
          // TODO handle BRANCH_NAME=stable/15 with slash
          script {
            sh """
rm -rf ${HOME}/f/obj${HOME}/f/src/${target}.${targetArch}
mkdir -p ${HOME}/f/obj${HOME}/f/src/${target}.${targetArch}

fetch -o - ${config.artifactServer}/snapshot/${BRANCH_NAME}/${params.SRC_COMMIT_HASH}/${objTarball} | \
  zstd -d | \
  tar -C ${HOME}/f/obj${HOME}/f/src/${target}.${targetArch} -xf -

bricoler --workdir ${WORKSPACE}/bricoler ${opts.task} \
  --freebsd-src-git-checkout/url=${HOME}/f/src \
  --freebsd-src-git-checkout/branch='${params.SRC_COMMIT_HASH}' \
  --freebsd-src-build/objdir=${HOME}/f/obj \
  --freebsd-src-build/machine='${target}/${targetArch}' \
  --freebsd-src-build/make_targets='installworld installkernel distribution' \
  --${opts.task}/hypervisor='${opts.hypervisor}' \
  --${opts.task}/memory='${opts.memory}' \
  --${opts.task}/ncpus='${opts.ncpus}' \
  ${installSrcOpts} ${kernelConfig} ${tests} ${packages}

kyua report-junit -r ${WORKSPACE}/bricoler/${opts.task}/kyua.db > ${WORKSPACE}/kyua.junit.xml
"""
          }

          junit stdioRetention: 'ALL', testResults: 'kyua.junit.xml'
        }
      }
    }
  }
}
