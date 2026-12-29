def call(Map opts = [:], String commitHash) {
  def targetOpts = opts.targetTuples ?
    opts.targetTuples.collect { "TARGETS+=${it[0]} TARGET_ARCHES_${it[0]}+=${it[1]}" }.join(' ') :
    ''
  def kernconfsOpts = opts.kernconfs ?
    opts.kernconfs.collect { "KERNCONFS+=${it}" }.join(' ') :
    ''

  def toolchain = opts.toolchain ?: 'llvm'
  def toolchainOpts = ''
  def buildSrcOpts = opts.makeOptions ? opts.makeOptions.join(' ') : ''
  if (toolchain != 'llvm') {
    toolchainOpts = "--freebsd-src-build/toolchain=${toolchain}"
    buildSrcOpts += '-DWITHOUT_CROSS_COMPILER -DWITHOUT_TOOLCHAIN'
  }

  def srcdir = "${HOME}/f/src"
  def objdir = "${HOME}/f/obj/${toolchain}"
  def logdir = "universe_logdir.${toolchain}"

  sh """
rm -rf ${logdir}*
mkdir -p ${logdir}
bricoler freebsd-src-build \
  --freebsd-src-git-checkout/url=${srcdir} \
  --freebsd-src-git-checkout/branch= \
  --freebsd-src-build/objdir=${objdir} \
  --freebsd-src-build/clean=True \
  --freebsd-src-build/make_targets=tinderbox \
  --freebsd-src-build/make_options='UNIVERSE_LOGDIR=${WORKSPACE}/${logdir} ${buildSrcOpts} ${targetOpts} ${kernconfsOpts}' \
  ${toolchainOpts} || true
tar --zstd -cf ${logdir}.tar.zst ${logdir}
"""

  archiveArtifacts "${logdir}.tar.zst"
  recordIssues quiet: true, sourceCodeRetention: 'LAST_BUILD', tools: [clang(pattern: "${logdir}/_.*")]
  if (fileExists("${logdir}/_.tinderbox.failed")) {
    unstable(readFile("${logdir}/_.tinderbox.failed"))
  }

  if (opts.uploadArtifacts) {
    def targetTupleList = opts.targetTuples.collect { "${it[0]}.${it[1]}" }.join(' ')
    sh "echo ${targetTupleList} | xargs -n1 -I% tar --zstd --options zstd:threads=0 -C ${objdir}${srcdir}/% -cf obj.%.tar.zst ."
    def tarballsToCopy = opts.targetTuples.collect { "obj.${it[0]}.${it[1]}.tar.zst" }.join(',')
    ftpPublisher publishers: [[ configName: 'artifact.ci.freebsd.org', transfers: [[sourceFiles: "${tarballsToCopy},_.*", remoteDirectory: "snapshot/${BRANCH_NAME}/${commitHash}"]] ]]
  }
}
