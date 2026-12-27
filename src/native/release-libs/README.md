# Shared release libraries — generated

From the project root on your development/build host:

```bash
./gradlew prepareReleaseLibs -Pversion=1.0.0
```

The task replaces `sonoro.jar`, stages all platform-independent runtime dependency JARs (currently Log4j API and Core) and removes obsolete JARs. It generates `SHA256SUMS` covering exactly the staged JARs.

Copy the entire directory (JARs **and SHA256SUMS**) to the equivalent location on Windows. Both package builders validate the hashes and embedded release version. Do not add platform SDK JARs, native libraries, JDK runtime files or test dependencies here. No JAR is built automatically by a packaging script unless `--rebuild` is explicitly requested.
