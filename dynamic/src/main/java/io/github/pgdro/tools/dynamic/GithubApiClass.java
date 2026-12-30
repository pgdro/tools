package io.github.pgdro.tools.dynamic;

import io.github.pgdro.tools.core.log.LogExposureClass;
import io.github.pgdro.tools.core.remote.RequestClass;
import java.net.http.HttpResponse;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * GitHub API version retriever
 */
public final class GithubApiClass {
    /** Constant for publishing time */
    private static final String STR_PUBLISHED_AT = "published_at";
    /** Variable for JSON content */
    private final JsonMapper json = JsonMapper.builder().build();

    /** Enumeration for types of Time-stamp */
    public enum TimestampKind {
        RELEASE_PUBLISHED_AT,
        TAG_COMMIT_TIME
    }

    /** Enumeration for in scope things */
    public enum VersionSource {
        LATEST_RELEASE,
        NEWEST_STABLE_RELEASE,
        NEWEST_TAG
    }

    /** Record for Version details */
    public record LatestVersion(
            String tag,
            Instant timestamp,
            TimestampKind timestampKind,
            VersionSource source
    ) {}

    /**
     * Assets node exposure
     * @param owner Github repository Owner
     * @param repo Github repository Name
     * @return JsonNode
     */
    public JsonNode assets(final String owner, final String repo) {
        final JsonNode release = latestReleaseAsJsonNode(owner, repo);
        return release.get("assets");
    }

    /**
     * Download file from release assets
     * @param owner Github repository Owner
     * @param repo Github repository Name
     * @param fileName input file name to search for
     * @param outDir output folder to store downloaded file
     */
    public void downloadFileFromReleaseAssets(
            final String owner,
            final String repo,
            final String fileName,
            final Path outDir) {
        final PathMatcher matcherFile = FileSystems.getDefault().getPathMatcher("glob:" + fileName);
        final JsonNode jnAssets = assets(owner, repo);
        for (JsonNode asset : jnAssets) {
            final String assetName = asset.get("name").asString();
            if (!matcherFile.matches(Path.of(assetName))) {
                continue;
            }
            final String apiUrl = asset.get("url").asString();
            final Path fileLocal = outDir.resolve(assetName);
            RequestClass.RequestsGitHubSubClass.downloadBinaryFile(apiUrl, fileLocal);
            final String strFeedbackX = String.format(
                    "For the GitHub repository %s/%s the file named %s was downloaded",
                    owner,
                    repo,
                    fileLocal);
            LogExposureClass.LOGGER.info(strFeedbackX);
        }
    }

    /**
     * get latest Release / Stable or Newest tag
     * @param owner Github repository Owner
     * @param repo Github repository Name
     * @return content
     */
    public LatestVersion latest(final String owner, final String repo) {
        return latestRelease(owner, repo)
                .or(() -> newestStableRelease(owner, repo))
                .or(() -> newestTag(owner, repo))
                .orElseThrow(() -> new NoSuchElementException(
                        "No usable GitHub release or tag found for %s/%s"
                                .formatted(owner, repo)));
    }

    private JsonNode latestReleaseAsJsonNode(final String owner, final String repo) {
        final HttpResponse<String> response = RequestClass
                .RequestsGitHubSubClass
                .getSomethingSpecific("LatestReleases", owner, repo);
        if (response.statusCode() == RequestClass.HTTP_ERROR_NOT_FOUND) {
            final ObjectMapper mapper = new ObjectMapper();
            return mapper.createObjectNode();
        }
        return json.readTree(response.body());
    }

    private Optional<LatestVersion> latestRelease(String owner, String repo) {
        final JsonNode release = latestReleaseAsJsonNode(owner, repo);
        if (release.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new LatestVersion(
                release.get("tag_name").asString(),
                Instant.parse(release.get(STR_PUBLISHED_AT).asString()),
                TimestampKind.RELEASE_PUBLISHED_AT,
                VersionSource.LATEST_RELEASE));
    }

    private Optional<LatestVersion> newestStableRelease(String owner, String repo) {
        final HttpResponse<String> response = RequestClass.RequestsGitHubSubClass.getSomethingSpecific(
                "OneHundredMostRecentReleases",
                owner,
                repo);
        if (response == null) {
            return Optional.empty();
        }
        Optional<LatestVersion> versReturn = Optional.empty();
        try {
            final JsonNode releases = json.readTree(response.body());
            versReturn = RequestsSubClass.nodes(releases)
                    .filter(release -> !release.get("draft").asBoolean())
                    .filter(release -> !release.get("prerelease").asBoolean())
                    .filter(release -> release.hasNonNull(STR_PUBLISHED_AT))
                    .map(release -> new LatestVersion(
                            release.get("tag_name").asString(),
                            Instant.parse(release.get(STR_PUBLISHED_AT).asString()),
                            TimestampKind.RELEASE_PUBLISHED_AT,
                            VersionSource.NEWEST_STABLE_RELEASE))
                    .max(Comparator.comparing(LatestVersion::timestamp));
        } catch (JacksonException e) {
            final String strFeedbackErr = String.format("JacksonException while attempting to read "
                    + "newest stable release from most recent 100 releases %s",
                    Arrays.toString(e.getStackTrace()));
            LogExposureClass.LOGGER.error(strFeedbackErr);
        }
        return versReturn;
    }

    private Optional<LatestVersion> newestTag(String owner, String repo) {
        Optional<LatestVersion> versReturn = Optional.empty();
        try {
            final String urlToRun = RequestClass.RequestsGitHubSubClass.buildSpecificUrlAsString(
                    "OneHundredMostRecentTags",
                    owner,
                    repo);
            JsonNode tags = RequestsSubClass.readArray(urlToRun);
            versReturn = RequestsSubClass.nodes(tags)
                    .map(tag -> {
                        String name = tag.get("name").asString();
                        String commitSha = tag.at("/commit/sha").asString();
                        Instant commitTime = RequestsSubClass.commitTime(owner, repo, commitSha);
                        return new LatestVersion(
                                name,
                                commitTime,
                                TimestampKind.TAG_COMMIT_TIME,
                                VersionSource.NEWEST_TAG);
                    })
                    .max(Comparator.comparing(LatestVersion::timestamp));
        } catch (JacksonException e) {
            final String strFeedbackErr = String.format("JacksonException while attempting to read "
                    + "most recent 100 tags %s",
                    Arrays.toString(e.getStackTrace()));
            LogExposureClass.LOGGER.error(strFeedbackErr);
        }
        return versReturn;
    }

    /**
     * Downloading logic
     */
    private final class DownlodingSubClass {

    }

    /**
     * List and Maps management
     */
    private final class RequestsSubClass {
        /** Variable for json parser */
        private static final JsonMapper jsonSub = JsonMapper.builder().build();

        private static Instant commitTime(String owner, String repo, String sha) {
            final HttpResponse<String> response = RequestClass.RequestsGitHubSubClass.getCommits(owner, repo, sha);
            RequestClass.ensureSuccess(response);
            final JsonNode commit = jsonSub.readTree(response.body());
            return OffsetDateTime
                    .parse(commit.at("/commit/committer/date").asString())
                    .toInstant();
        }

        private static Stream<JsonNode> nodes(JsonNode array) {
            return StreamSupport.stream(array.spliterator(), false);
        }

        private static JsonNode readArray(String url) {
            final HttpResponse<String> response = RequestClass.RequestsGitHubSubClass.getGithubApiUrlResponse(url);
            RequestClass.ensureSuccess(response);
            return jsonSub.readTree(response.body());
        }

    }

}
