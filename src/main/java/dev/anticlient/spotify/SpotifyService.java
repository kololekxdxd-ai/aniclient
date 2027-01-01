package dev.anticlient.spotify;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SpotifyService {
    public record Track(String title, String artist, boolean playing, long positionMs, long durationMs, long nanos) {
        public long now() {
            long pos = positionMs + (playing ? (System.nanoTime() - nanos) / 1_000_000 : 0);
            return durationMs > 0 ? Math.min(pos, durationMs) : pos;
        }
    }

    public record Word(long time, String text) {}
    public record Lyric(long time, String text, List<Word> words) {}

    private static final Logger LOG = LoggerFactory.getLogger("AntiClient/Spotify");
    private static final Pattern LINE_TIME = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)]");
    private static final Pattern WORD_TIME = Pattern.compile("<(\\d+):(\\d+(?:\\.\\d+)?)>");
    private static final String SCRIPT = """
            $ErrorActionPreference = 'Stop'
            Add-Type -AssemblyName System.Runtime.WindowsRuntime
            $null = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]
            $asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
            function Await($op, [Type]$type) {
                $task = $asTask.MakeGenericMethod($type).Invoke($null, @($op))
                $null = $task.Wait(3000)
                $task.Result
            }
            function Enc($text) { [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes([string]$text)) }
            $managerType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]
            $manager = Await ($managerType::RequestAsync()) $managerType
            while (Get-Process -Id $parentId -ErrorAction SilentlyContinue) {
                try {
                    $s = $manager.GetSessions() | Where-Object { $_.SourceAppUserModelId -like '*Spotify*' } | Select-Object -First 1
                    if ($s) {
                        $p = Await ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
                        $t = $s.GetTimelineProperties()
                        $playing = [int]($s.GetPlaybackInfo().PlaybackStatus -eq 'Playing')
                        $pos = $t.Position.TotalMilliseconds
                        if ($playing) { $pos += ([DateTimeOffset]::Now - $t.LastUpdatedTime).TotalMilliseconds }
                        [Console]::Out.WriteLine("T|$playing|$([long]$pos)|$([long]$t.EndTime.TotalMilliseconds)|$(Enc $p.Title)|$(Enc $p.Artist)")
                    } else {
                        [Console]::Out.WriteLine('NONE')
                    }
                } catch {
                    [Console]::Out.WriteLine('NONE')
                }
                [Console]::Out.Flush()
                Start-Sleep -Milliseconds 500
            }
            """;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private volatile Process process;
    private volatile Track track;
    private volatile String key = "";
    private volatile List<Lyric> lyrics = List.of();
    private volatile String status = "";
    private boolean failed;

    public Track track() { return track; }
    public String status() { return status; }
    public List<Lyric> lyrics() { return lyrics; }

    public void tick(boolean needed) {
        if (!needed) {
            failed = false;
            if (process != null) {
                process.destroy();
                process = null;
                track = null;
                key = "";
                lyrics = List.of();
            }
        } else if (process == null && !failed) {
            start();
        }
    }

    private void start() {
        try {
            Path file = FabricLoader.getInstance().getConfigDir().resolve("anticlient-media.ps1");
            Files.writeString(file, "$parentId = " + ProcessHandle.current().pid() + "\n" + SCRIPT);
            Process started = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive",
                    "-ExecutionPolicy", "Bypass", "-File", file.toString())
                    .redirectErrorStream(true).start();
            process = started;
            Thread reader = new Thread(() -> read(started), "AntiClient-Spotify");
            reader.setDaemon(true);
            reader.start();
        } catch (IOException e) {
            failed = true;
            status = "Błąd PowerShell";
            LOG.error("Nie udało się uruchomić odczytu Spotify", e);
        }
    }

    private void read(Process source) {
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(source.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null && process == source) {
                if (line.equals("NONE")) {
                    track = null;
                } else if (line.startsWith("T|")) {
                    accept(line.split("\\|", -1));
                } else {
                    LOG.warn("PowerShell: {}", line);
                }
            }
        } catch (IOException | RuntimeException e) {
            LOG.warn("Przerwano odczyt Spotify", e);
        }
    }

    private void accept(String[] parts) {
        String title = decode(parts[4]);
        String artist = decode(parts[5]);
        if (title.isBlank()) {
            track = null;
            return;
        }
        Track t = new Track(title, artist, parts[1].equals("1"),
                Long.parseLong(parts[2]), Long.parseLong(parts[3]), System.nanoTime());
        String newKey = artist + "\n" + title;
        if (!newKey.equals(key)) {
            key = newKey;
            lyrics = List.of();
            fetch(t, newKey);
        }
        track = t;
    }

    private static String decode(String text) {
        return new String(Base64.getDecoder().decode(text), StandardCharsets.UTF_8);
    }

    private void fetch(Track t, String forKey) {
        status = "Szukam tekstu...";
        String url = "https://lrclib.net/api/search?track_name=" + URLEncoder.encode(t.title(), StandardCharsets.UTF_8)
                + "&artist_name=" + URLEncoder.encode(t.artist(), StandardCharsets.UTF_8);
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("User-Agent", "AntiClient/0.1.0")
                .timeout(Duration.ofSeconds(15))
                .build();
        http.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenAccept(response -> {
                    if (response.statusCode() != 200) throw new IllegalStateException("HTTP " + response.statusCode());
                    List<Lyric> found = find(response.body(), t.durationMs() / 1000.0);
                    if (!forKey.equals(key)) return;
                    lyrics = found;
                    status = found.isEmpty() ? "Brak tekstu" : "";
                })
                .exceptionally(error -> {
                    if (forKey.equals(key)) status = "Błąd pobierania tekstu";
                    LOG.warn("LRCLIB", error);
                    return null;
                });
    }

    private static List<Lyric> find(String body, double seconds) {
        for (JsonElement element : JsonParser.parseString(body).getAsJsonArray()) {
            JsonObject song = element.getAsJsonObject();
            JsonElement synced = song.get("syncedLyrics");
            if (synced == null || synced.isJsonNull()) continue;
            JsonElement length = song.get("duration");
            if (seconds > 0 && length != null && !length.isJsonNull()
                    && Math.abs(length.getAsDouble() - seconds) > 4) continue;
            return parse(synced.getAsString());
        }
        return List.of();
    }

    private static long millis(Matcher m) {
        return Long.parseLong(m.group(1)) * 60_000 + Math.round(Double.parseDouble(m.group(2)) * 1000);
    }

    private static List<Lyric> parse(String lrc) {
        NavigableMap<Long, Lyric> result = new TreeMap<>();
        for (String row : lrc.split("\n")) {
            List<Long> times = new ArrayList<>();
            Matcher m = LINE_TIME.matcher(row);
            while (m.find()) times.add(millis(m));
            if (times.isEmpty()) continue;

            String body = LINE_TIME.matcher(row).replaceAll("").trim();
            String text = WORD_TIME.matcher(body).replaceAll("").trim();

            // czasy pojedynczych słów, jeśli plik je zawiera
            List<Word> words = new ArrayList<>();
            Matcher w = WORD_TIME.matcher(body);
            long start = times.getFirst();
            int from = 0;
            boolean tagged = false;
            while (w.find()) {
                tagged = true;
                String part = body.substring(from, w.start());
                if (!part.isBlank()) words.add(new Word(start, part));
                start = millis(w);
                from = w.end();
            }
            if (tagged && !body.substring(from).isBlank()) words.add(new Word(start, body.substring(from)));
            if (times.size() > 1) words.clear();

            for (long time : times) result.put(time, new Lyric(time, text, List.copyOf(words)));
        }
        return List.copyOf(result.values());
    }
}