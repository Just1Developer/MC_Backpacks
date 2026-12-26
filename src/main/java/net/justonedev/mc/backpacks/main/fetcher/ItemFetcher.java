package net.justonedev.mc.backpacks.main.fetcher;

import net.justonedev.mc.backpacks.main.BackpacksMain;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

public class ItemFetcher {
    private static final boolean USE_ONLINE_DATA = false;
    private static final Pattern PATTERN_FILE_HEADER = Pattern.compile("^(\\d+);(.+)$");

    private static final String FOLDER_NAME = ".webCache";
    private static final String PACK_INFO_NAME = "_packinfo.yml";

    private static final String API_URL = "https://mc2.api.justonedev.net/api/backpacks/all";

    private final HttpClient httpClient;
    private final File itemFolder;

    private RawFetchResult lastFetch;

    public ItemFetcher(File itemFolder) {
        httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.itemFolder = itemFolder;
    }

    public ItemFetchResult fetch() {
        if (!USE_ONLINE_DATA) return ItemFetchResult.error();
        try {
            var content = parseFileContent();
            if (content == null) return ItemFetchResult.error();
            if (content.isEmpty()) return ItemFetchResult.upToDate();
            return parseAndSave(content, itemFolder);
        } catch (IOException | InterruptedException e) {
            BackpacksMain.singleton().getLogger().warning("Error while parsing item folder: " + e + System.lineSeparator() + e.fillInStackTrace());
            return ItemFetchResult.error();
        }
    }

    private List<String> parseFileContent() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(
                request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );

        if (response.statusCode() != 200) {
            BackpacksMain.singleton().getLogger().severe("Error while fetching: got %d with %s".formatted(response.statusCode(), response.body()));
            return null;
        }

        var body = response.body();
        var lastFetch = new RawFetchResult(body);
        if (lastFetch.equals(this.lastFetch)) {
            return List.of();
        }
        this.lastFetch = lastFetch;
        return Arrays.asList(body.split("\\R", -1));
    }

    private ItemFetchResult parseAndSave(List<String> bigFile, File itemFolder) throws IOException {
        int i = 0;
        int fileCount = Integer.parseInt(bigFile.get(i++));
        File parent = new File(itemFolder, FOLDER_NAME);
        parent.mkdirs();
        List<String> content = new ArrayList<>();

        File packInfoFile = null;
        List<File> files = new ArrayList<>();

        for (int f = 0; f < fileCount; f++) {
            var matcher = PATTERN_FILE_HEADER.matcher(bigFile.get(i++));
            if (!matcher.matches()) {
                return ItemFetchResult.error();
            }
            content.clear();
            int lines = Integer.parseInt(matcher.group(1));
            String fileName = matcher.group(2);
            File file = new File(parent, fileName);
            for (int c = 0; c < lines; c++) {
                content.add(bigFile.get(i++));
            }
            try {
                Files.write(file.toPath(), String.join(System.lineSeparator(), content).getBytes(), StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING);
            } catch (IOException e) {
                BackpacksMain.singleton().getLogger().severe("Could not save file " + file.getAbsolutePath());
            }

            if (fileName.equals(PACK_INFO_NAME)) packInfoFile = file;
            else files.add(file);
        }
        return ItemFetchResult.success(packInfoFile, files);
    }

    record RawFetchResult(String content) {
        @Override
        public boolean equals(Object o) {
            if (!(o instanceof RawFetchResult(String content1))) return false;
            if (hashCode() != content1.hashCode()) return false;
            return Objects.equals(content, content1);
        }

        @Override
        public int hashCode() {
            return Objects.hashCode(content);
        }
    }

}
