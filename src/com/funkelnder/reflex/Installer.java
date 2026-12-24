package com.funkelnder.reflex;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Downloads Reflex AntiLag (pinned GitHub release) and its missing dependencies. No Minecraft classes here. */
final class Installer {
    static final String VERSION = "2.1.4";
    static final Artifact REFLEX = new Artifact("reflex-fabric-" + VERSION + "+26.3.jar",
            "https://github.com/Tythee/Minecraft-Reflex/releases/download/v" + VERSION
                    + "/reflex-fabric-" + VERSION + "+26.3.jar",
            "SHA-256", "e0fdcb7f548ea11b41a9666fed2d1c292bc373a8b2bc3e7d4f60c4295da8e686");

    record Artifact(String name, String url, String algorithm, String hash) {}

    private final HttpClient http = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(20))
            .build();
    private final String modrinthApi;

    Installer() { this("https://api.modrinth.com/v2"); }

    Installer(String modrinthApi) { this.modrinthApi = modrinthApi; }

    /** All-or-nothing: files reach the mods folder only after every download passed its checksum. */
    void install(Path mods, Predicate<String> loaded, Consumer<String> progress) throws Exception {
        Files.createDirectories(mods);
        List<Artifact> wanted = new ArrayList<>();
        if (!loaded.test("fabric-api")) wanted.add(fromModrinth("fabric-api"));
        if (!loaded.test("cloth-config")) wanted.add(fromModrinth("cloth-config"));
        wanted.add(REFLEX);

        List<Path> temps = new ArrayList<>();
        List<Path> targets = new ArrayList<>();
        try {
            for (Artifact a : wanted) {
                Path target = mods.resolve(a.name());
                if (Files.exists(target) && hash(target, a.algorithm()).equalsIgnoreCase(a.hash())) continue;
                if (Files.exists(target)) throw new IOException("Datei existiert bereits mit anderem Inhalt: " + a.name());
                progress.accept(a.name());
                Path temp = Files.createTempFile(mods, "reflex-", ".part");
                temps.add(temp);
                targets.add(target);
                HttpResponse<Path> response = http.send(request(a.url()), HttpResponse.BodyHandlers.ofFile(temp));
                if (response.statusCode() != 200) throw new IOException("HTTP " + response.statusCode() + ": " + a.name());
                if (!hash(temp, a.algorithm()).equalsIgnoreCase(a.hash())) throw new IOException("Prüfsumme falsch: " + a.name());
            }
            int moved = 0;
            try {
                for (; moved < temps.size(); moved++) {
                    Files.move(temps.get(moved), targets.get(moved), StandardCopyOption.ATOMIC_MOVE);
                }
            } catch (IOException e) {
                for (int i = 0; i < moved; i++) Files.deleteIfExists(targets.get(i));
                throw e;
            }
        } finally {
            for (Path temp : temps) Files.deleteIfExists(temp);
        }
    }

    private Artifact fromModrinth(String project) throws Exception {
        String url = modrinthApi + "/project/" + project
                + "/version?loaders=%5B%22fabric%22%5D&game_versions=%5B%2226.3%22%5D";
        HttpResponse<String> response = http.send(request(url), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new IOException("Modrinth HTTP " + response.statusCode() + ": " + project);
        JsonArray versions = JsonParser.parseString(response.body()).getAsJsonArray();
        if (versions.isEmpty()) throw new IOException("Keine 26.3-Version gefunden: " + project);
        JsonObject version = versions.get(0).getAsJsonObject();
        for (var element : versions) { // newest first; prefer a stable release
            if ("release".equals(element.getAsJsonObject().get("version_type").getAsString())) {
                version = element.getAsJsonObject();
                break;
            }
        }
        JsonArray files = version.getAsJsonArray("files");
        JsonObject file = files.get(0).getAsJsonObject();
        for (var element : files) {
            if (element.getAsJsonObject().get("primary").getAsBoolean()) file = element.getAsJsonObject();
        }
        String name = file.get("filename").getAsString();
        if (name.contains("/") || name.contains("\\") || !name.endsWith(".jar")) {
            throw new IOException("Ungültiger Dateiname: " + name);
        }
        return new Artifact(name, file.get("url").getAsString(), "SHA-512",
                file.getAsJsonObject("hashes").get("sha512").getAsString());
    }

    private static HttpRequest request(String url) {
        return HttpRequest.newBuilder(URI.create(url))
                .header("User-Agent", "Funkelnder/reflex-installer/2.0.0")
                .timeout(Duration.ofMinutes(3))
                .build();
    }

    static String hash(Path file, String algorithm) throws Exception {
        MessageDigest digest = MessageDigest.getInstance(algorithm);
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buffer = new byte[65536];
            for (int n; (n = in.read(buffer)) > 0; ) digest.update(buffer, 0, n);
        }
        return HexFormat.of().formatHex(digest.digest());
    }
}
