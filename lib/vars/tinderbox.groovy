def call(Map opts = [:], String commitHash) {
  def buildOptsList = []
  buildOptsList += opts.makeOptions ? opts.makeOptions : []
  buildOptsList += opts.kernconfs ? opts.kernconfs.collect { "KERNCONFS+=${it}" } : []

  if (opts.targetTuples) {
    buildOptsList += opts.targetTuples.transpose()[0].collect { "TARGETS+=${it}" }
    buildOptsList += opts.targetTuples.collect { "TARGET_ARCHES_${it[0]}+=${it[1]}" }
  }

  def toolchain = opts.toolchain
  def toolchainOpts = ''
  switch (toolchain) {
    case ~/llvm[0-9]+/:
      toolchainOpts = "--freebsd-src-build/toolchain=${toolchain}"
      buildOptsList += ['-DWITHOUT_CROSS_COMPILER', '-DWITHOUT_TOOLCHAIN']
    case ~/gcc[0-9]+/:
      // Each FLAVOR of a devel/freebsd-gcc* origin port can only cross build one TARGET_ARCH.
      assert opts.targetTuples.length() == 1
      toolchainOpts = "--freebsd-src-build/toolchain=${opts.targetTuples[0][1]}-${toolchain}"
      buildOptsList += ['-DWITHOUT_CROSS_COMPILER', '-DWITHOUT_TOOLCHAIN']
    default:
      toolchain = 'llvm'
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
  --freebsd-src-build/make_options='UNIVERSE_LOGDIR=${WORKSPACE}/${logdir} ${buildOptsList.unique(false).join(" ")}' \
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
