/*
 * Sonoro release packaging helper (Java source-file launcher; no dependencies).
 * Copyright (C) 2026 Dr Christos Bohoris. GPL-3.0-or-later, as in the Java sources.
 */
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

public class ReleaseLibsVerifier {
    private static final Pattern SUM = Pattern.compile("([0-9a-f]{64})  ([A-Za-z0-9][A-Za-z0-9._+\\-]*\\.jar)");
    private static final Pattern VERSION = Pattern.compile("[0-9]+\\.[0-9]+\\.[0-9]+");

    public static void main(String[] args) {
        if (args.length < 1 || args.length > 2) {
            System.err.println("Usage: java ReleaseLibsVerifier.java <release-libs> [expected-version]");
            System.exit(1);
        }
        try {
            String expectedVersion = args.length == 2 ? args[1] : "";
            System.out.println(verify(Path.of(args[0]), expectedVersion));
        } catch (Exception e) {
            System.err.println("Invalid Sonoro release libraries: " + e.getMessage());
            System.err.println("Prepare them with ./gradlew prepareReleaseLibs -Pversion=x.y.z and transfer the entire release-libs/ folder.");
            System.exit(1);
        }
    }

    // Returns the exact version embedded in the application JAR; never relabel a snapshot.
    static String verify(Path directory, String expectedVersion) throws Exception {
        Path checksumFile = directory.resolve("SHA256SUMS");
        var checksums = new TreeMap<String, String>();
        Set<String> caseInsensitiveNames = new HashSet<>();
        for (String line : Files.readAllLines(checksumFile, StandardCharsets.UTF_8)) {
            var match = SUM.matcher(line);
            require(match.matches(), "invalid SHA256SUMS entry: " + line);
            String name = match.group(2);
            String lowerName = name.toLowerCase(Locale.ROOT);
            require(caseInsensitiveNames.add(lowerName), "duplicate JAR name: " + name);
            require(!lowerName.startsWith("javafx") && !lowerName.startsWith("jdk-jsobject")
                    && !lowerName.startsWith("jdk.jsobject"), "platform-specific JavaFX JAR: " + name);
            checksums.put(name, match.group(1));
        }
        require(checksums.containsKey("sonoro.jar"), "missing sonoro.jar checksum");
        require(checksums.keySet().stream().filter(name -> name.startsWith("log4j-api-")).count() == 1,
                "expected exactly one Log4j API JAR");
        require(checksums.keySet().stream().filter(name -> name.startsWith("log4j-core-")).count() == 1,
                "expected exactly one Log4j Core JAR");

        // Reject missing, additional, stale or modified JARs (including on case-insensitive Windows).
        Set<String> actual = new HashSet<>();
        try (var files = Files.list(directory)) {
            files.filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
                    .forEach(path -> actual.add(path.getFileName().toString()));
        }
        require(actual.equals(checksums.keySet()), "JAR set differs from SHA256SUMS: " + actual);

        for (var entry : checksums.entrySet()) {
            Path jar = directory.resolve(entry.getKey());
            require(Files.isRegularFile(jar) && Files.size(jar) > 0, "missing or empty JAR: " + jar);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (var input = new DigestInputStream(Files.newInputStream(jar), digest)) {
                input.transferTo(OutputStream.nullOutputStream());
            }
            String actualHash = HexFormat.of().formatHex(digest.digest());
            require(actualHash.equals(entry.getValue()), "SHA-256 mismatch: " + entry.getKey());
        }

        try (var jar = new JarFile(directory.resolve("sonoro.jar").toFile())) {
            var manifest = jar.getManifest();
            require(manifest != null, "missing sonoro.jar manifest");
            String version = manifest.getMainAttributes().getValue("Implementation-Version");
            require(version != null && VERSION.matcher(version).matches(),
                    "sonoro.jar is not a release build: " + version);
            require(expectedVersion.isEmpty() || expectedVersion.equals(version),
                    "requested version " + expectedVersion + " does not match JAR version " + version);
            require("uk.co.connectina.sonoro.Main".equals(manifest.getMainAttributes().getValue("Main-Class")),
                    "unexpected application entry point");
            var versionEntry = jar.getJarEntry("version.properties");
            require(versionEntry != null, "missing version.properties");
            var properties = new Properties();
            try (InputStream input = jar.getInputStream(versionEntry)) {
                properties.load(input);
            }
            require(version.equals(properties.getProperty("app.version")), "inconsistent app.version");
            return version;
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalArgumentException(message);
    }
}
