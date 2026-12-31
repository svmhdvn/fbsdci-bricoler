@groovy.transform.Field
def commonMakeOptions = [
  '-DWITH_CCACHE_BUILD',
  '-DWITH_CLEAN',
]

// Always build WITH dtrace tests...
@groovy.transform.Field
def buildMakeOptions = commonMakeOptions + [
  '-DWITH_DTRACE_TESTS',
  '-DWITHOUT_LIB32',
  '-DWITHOUT_ZFS_TESTS',
]

// ...but install WITHOUT dtrace tests by default
@groovy.transform.Field
def defaultInstallMakeOptions = [
  '-DWITHOUT_DTRACE_TESTS',
  '-DWITHOUT_LIB32',
  '-DWITHOUT_ZFS_TESTS',
]

@groovy.transform.Field
def dtraceInstallMakeOptions = [
  '-DWITH_DTRACE_TESTS',
  '-DWITHOUT_LIB32',
  '-DWITHOUT_ZFS_TESTS',
]

@groovy.transform.Field
def artifactServer = "https://artifact.ci.freebsd.org"
