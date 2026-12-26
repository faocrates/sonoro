# Build Sonoro Windows installer

See [the common release workflow](../new-build-process.md). Copy the prepared `../release-libs/` JARs and SHA256SUMS from the Linux development/build host. Set the Windows JDK 25 `JAVA_HOME`, matching JavaFX SDK `PATH_TO_FX`, and `INNO_HOME`, and ensure x86_64 MinGW-w64 gcc/windres are on PATH.

```bat
build-installer.bat 1.0.0
```

The script builds the native launcher from Sonoro's existing resource and source, then the linked runtime and installer. Output: `out\install\dist\Sonoro-1.0.0-x86_64.exe`. Omit the version to use the embedded staged release version. Use `--rebuild` only when deliberately preparing new application JARs.
