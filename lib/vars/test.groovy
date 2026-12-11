def call(Map opts = [:], String target, String targetArch) {
  opts.task = opts.task ?: 'freebsd-regression-test-suite'
  opts.memory = opts.memory ?: 4096
  opts.hypervisor = opts.hypervisor ?: 'qemu'

  // Only override the following parameters if they were explicitly requested.
  // Some bricoler tasks have their own specific config (e.g. dtrace or zfs tests)
  def tests = opts.tests ? "--${opts.task}/tests='${opts.tests.join(' ')}'" : ''
  def packages = opts.packages ? "--freebsd-vm-image/packages='${opts.packages.join(' ')}'" : ''
  def kernelConfig = opts.kernconf ? "--freebsd-src-build/kernel_config='${opts.kernconf}'" : ''
  def installSrcOpts = opts.makeOptions ? "--freebsd-src-build/make_options='${opts.makeOptions.join(' ')}'" : ''

  def objRoot = "/usr/obj/usr/src/${target}.${targetArch}"
  def objTarball = "obj.${target}.${targetArch}.tar.zst"

  pipeline {
    agent { label "${opts.hypervisor}" }
    parameters {
      string(name: 'SRC_COMMIT_HASH', defaultValue: 'XXX')
    }
    stages {
      stage('test') {
        steps {
          dir ("/usr/src") {
            git url: "ssh://siva@jailhost/home/siva/f/${BRANCH_NAME}", branch: "${BRANCH_NAME}", poll: false, changelog: false
          }
          script {
            sh """
rm -rf ${objRoot}
mkdir -p ${objRoot}

fetch -o - ${config.artifactServer}/snapshot/${SRC_COMMIT_HASH}/${objTarball} | zstd -d | tar -C ${objRoot} -xf -

bricoler --workdir ${WORKSPACE}/bricoler ${opts.task} \
  --freebsd-src-git-checkout/url=/usr/src \
  --freebsd-src-git-checkout/branch='${SRC_COMMIT_HASH}' \
  --freebsd-src-build/objdir=/usr/obj \
  --freebsd-src-build/machine='${target}/${targetArch}' \
  --freebsd-src-build/make_targets='installworld installkernel distribution' \
  --${opts.task}/hypervisor='${opts.hypervisor}' \
  --${opts.task}/memory='${opts.memory}' \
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
