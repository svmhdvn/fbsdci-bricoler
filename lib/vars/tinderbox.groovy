def call(Map opts = [:], String commitHash, String toolchain) {
  def toolchainOpts = toolchain == "llvm" ? '' : "--freebsd-src-build/toolchain=${toolchain}"

  opts.targetTuples = opts.targetTuples ?: [['amd64', 'amd64'], ['arm64', 'aarch64'], ['riscv', 'riscv64']]
  def targetOpts = opts.targetTuples.collect { "TARGETS+=${it[0]} TARGET_ARCHES_${it[0]}+=${it[1]}" }.join(' ')

  opts.kernconfs = opts.kernconfs ?: ['GENERIC', 'GENERIC-KASAN', 'GENERIC-KMSAN', 'LINT']
  def kernconfsOpts = opts.kernconfs.collect { "KERNCONFS+=${it}" }.join(' ')

  def buildSrcOpts = opts.makeOptions ? opts.makeOptions.join(' ') : ''

  def srcdir = "${HOME}/f/src"
  def objdir = "${HOME}/f/obj/${toolchain}"

  sh """
bricoler freebsd-src-build \
  --freebsd-src-git-checkout/url=${srcdir} \
  --freebsd-src-git-checkout/branch= \
  --freebsd-src-build/objdir=${objdir} \
  --freebsd-src-build/clean=True \
  --freebsd-src-build/make_targets=tinderbox \
  --freebsd-src-build/make_options='UNIVERSE_LOGDIR=${WORKSPACE} ${buildSrcOpts} ${targetOpts} ${kernconfsOpts}' \
  ${toolchainOpts} || true
"""

  // Archive the logs for public use, then remove these artifacts locally to avoid
  // future runs from picking up stale lingering logs.
  archiveArtifacts '_.*'
  recordIssues quiet: true, sourceCodeRetention: 'LAST_BUILD', tools: [clang(pattern: '_.*')]
  if (fileExists('_.tinderbox.failed')) {
    unstable(readFile('_.tinderbox.failed'))
  }

  def targetTupleList = opts.targetTuples.collect { "${it[0]}.${it[1]}" }.join(' ')
  sh "echo ${targetTupleList} | xargs -n1 -I% tar --zstd --options zstd:threads=0 -C ${objdir}${srcdir}/% -cf obj.%.${toolchain}.tar.zst ."
  def tarballsToCopy = opts.targetTuples.collect { "obj.${it[0]}.${it[1]}.${toolchain}.tar.zst" }.join(',')
  ftpPublisher publishers: [[ configName: 'artifact.ci.freebsd.org', transfers: [[sourceFiles: "${tarballsToCopy},_.*", remoteDirectory: "snapshot/${BRANCH_NAME}/${commitHash}"]] ]]
  sh 'rm -f _.*'
}
