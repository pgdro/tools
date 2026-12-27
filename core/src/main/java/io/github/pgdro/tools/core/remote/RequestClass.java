/** Copyright 2026 Daniel-Gheorghe Popiniuc */
package io.github.pgdro.tools.core.remote;

import io.github.pgdro.tools.core.BasicStructuresClass;
import io.github.pgdro.tools.core.ConfigurationClass;
import io.github.pgdro.tools.core.log.LogExposureClass;
import io.github.pgdro.tools.core.time.TimeLocalizationClass;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpOption;
import java.net.http.HttpOption.Http3DiscoveryMode;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Properties;
import org.jspecify.annotations.NonNull;

/**
 * Web request logic
 */
public final class RequestClass {
    /** Variable for Time Out connectivity */
    private static Long connectionTimeOut = 5L;
    /** Constant for Binary content accepted via HTTP */
    private static String HTTP_ACEPT_BINARY = "application/octet-stream";
    /** Constant for HTTP Error code 200 */
    public static final Long HTTP_ERROR_OK = 200L;
    /** Constant for HTTP Error code 300 */
    public static final Long HTTP_ERROR_MULTIPLE_CHOICES = 300L;
    /** Constant for HTTP Error code 404 */
    public static final Long HTTP_ERROR_NOT_FOUND = 404L;
    /** HTTP client constant */
    public static final HttpClient CLIENT = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_3)
            .followRedirects(HttpClient.Redirect.NORMAL)   // repo URLs often 302 to a CDN
            .connectTimeout(Duration.ofSeconds(connectionTimeOut))
            .build();

    /**
     * Construct
     */
    private RequestClass() {
        // intentionally blank
    }

    /**
     * build URL from String
     * @param strWebSite input URL as String
     * @return URL
     */
    public static URL buildUniformResourceLocatorFromString(@NonNull final String strWebSite) {
        URL urlReturn = null;
        try {
            urlReturn = URI.create(strWebSite).toURL();
        } catch (MalformedURLException e) {
            final String strFeedback = "Malformed Exception encountered on URL as "
                    + Arrays.toString(e.getStackTrace());
            LogExposureClass.LOGGER.error(strFeedback);
        }
        return urlReturn;
    }

    /**
     * Ensuring proper response
     * @param response input response to evaluate
     */
    public static void ensureSuccess(HttpResponse<?> response) {
        if (response.statusCode() < RequestClass.HTTP_ERROR_OK
                || response.statusCode() >= RequestClass.HTTP_ERROR_MULTIPLE_CHOICES) {
            throw new IllegalStateException("GitHub API returned HTTP %d: %s".formatted(
                    response.statusCode(),
                    response.body()));
        }
    }

    /**
     * expose to Logs HTTP response version
     * @param response version of used HTTP protocol
     */
    private static void exposeHttpResponseVersion(final @NonNull HttpResponse<?> response) {
        final String strFeedbackErr = "Response protocol version was " + response.version().toString();
        LogExposureClass.LOGGER.debug(strFeedbackErr);
    }

    /**
     * gets remote file content
     * @param inBuilder input Builder for HttpRequest
     * @return String with file content
     */
    public static InputStream getRemoteFileContentAsInputStream(
            final @NonNull String strRemoteFileUrl,
            final Builder inBuilder) {
        final HttpRequest requestContent = inBuilder.GET().build();
        final String strFeedback = "I have prepared a GET request for " + strRemoteFileUrl;
        LogExposureClass.LOGGER.debug(strFeedback);
        InputStream fileContent = null;
        HttpResponse<InputStream> responseFull;
        try {
            responseFull = CLIENT.send(requestContent, HttpResponse.BodyHandlers.ofInputStream());
            final long responseCode = responseFull.statusCode();
            if (responseCode == HTTP_ERROR_OK) {
                exposeHttpResponseVersion(responseFull);
                fileContent = responseFull.body();
            } else {
                responseFull.body().close();
                LogExposureClass.StandardizedLoggingSubClass.logImproperStatusCode(strRemoteFileUrl, responseCode);
            }
        } catch (IOException | InterruptedException e) {
            final String strFeedbackErr = String.format("Input/Output Exception while attempting to read "
                    + "remote XML from  URL %s as %s",
                    strRemoteFileUrl,
                    Arrays.toString(e.getStackTrace()));
            LogExposureClass.LOGGER.error(strFeedbackErr);
            Thread.currentThread().interrupt(); // NOPMD by Daniel Popiniuc on 19.12.2026, 10:47
        }
        return fileContent;
    }

    /**
     * gets remote file content
     * @return String with file content
     */
    public static InputStream getRemoteFileContentAsInputStream(
            final @NonNull String strRemoteFileUrl) {
        final URI inputUri = URI.create(strRemoteFileUrl);
        final Builder builder = HttpRequest.newBuilder(inputUri)
                .setOption(HttpOption.H3_DISCOVERY, Http3DiscoveryMode.ANY)
                .timeout(Duration.ofSeconds(connectionTimeOut));
        return getRemoteFileContentAsInputStream(strRemoteFileUrl, builder);
    }

    /**
     * gets remote file attributes from header request
     * @param inBuilder input Builder for HttpRequest
     * @return Properties with file attributes
     * @throws IOException error management for I/O
     * @throws InterruptedException error management for Interruption
     */
    private static @NonNull Properties getRemoteFileHeaderAttributes(
            final @NonNull String strRemoteFileUrl,
            final Builder inBuilder) throws IOException, InterruptedException {
        final Properties outProperties = new Properties();
        final HttpRequest requestHeader = inBuilder.HEAD().build();
        final String strFeedback = "I have prepared a HEAD request for " + strRemoteFileUrl;
        LogExposureClass.LOGGER.debug(strFeedback);
        final HttpResponse<Void> responseHeader = CLIENT.send(requestHeader, HttpResponse.BodyHandlers.discarding());
        final long responseCode = responseHeader.statusCode();
        if (responseCode == HTTP_ERROR_OK) {
            exposeHttpResponseVersion(responseHeader);
            final String lastModified = responseHeader.headers()
                    .firstValue("Last-Modified")
                    .orElse("");
            outProperties.put("Last Modified", lastModified);
            if (!lastModified.isBlank() ) {
                TimeLocalizationClass.setInputTimeZone("GMT");
                TimeLocalizationClass.setOutputTimeZone("UTC");
                final String lastModifiedTs = TimeLocalizationClass
                        .convertDateOrTimestampFormats(lastModified,
                            DateTimeFormatter.RFC_1123_DATE_TIME,
                            DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                        .replaceAll("[TZ]", " ")
                        .trim();
                outProperties.put("Last-Modified-UTC", lastModifiedTs);
            }
            final long fileSize = responseHeader.headers()
                    .firstValueAsLong("Content-Length")
                    .orElse(-1L);
            outProperties.put(ConfigurationClass.STR_SIZE, fileSize);
        } else {
            LogExposureClass.StandardizedLoggingSubClass.logImproperStatusCode(strRemoteFileUrl, responseCode);
        }
        return outProperties;
    }

    /**
     * Unified method to handle different remote file requests
     * @param strRemoteFileUrl input remote file URL
     * @param inWhat input Method
     * @return Properties with one or multiple values
     */
    public static @NonNull Properties requestHttpFile(
            final @NonNull String strRemoteFileUrl,
            final String inWhat) {
        final Properties fileProperties = new Properties();
        final URI inputUri = URI.create(strRemoteFileUrl);
        try {
            final Builder builder = HttpRequest.newBuilder(inputUri)
                    .setOption(HttpOption.H3_DISCOVERY, Http3DiscoveryMode.ANY)
                    .timeout(Duration.ofSeconds(connectionTimeOut));
            LogExposureClass.LOGGER.info("About to get a remote url {} using {} method...", strRemoteFileUrl, inWhat);
            switch(inWhat) {
                case "AttributesFromHeader":
                    final Properties headerAttributes = getRemoteFileHeaderAttributes(strRemoteFileUrl, builder);
                    if (!headerAttributes.isEmpty()) {
                        fileProperties.putAll(headerAttributes);
                        final int lastSep = strRemoteFileUrl.lastIndexOf('/');
                        fileProperties.put("URL", strRemoteFileUrl.substring(0, lastSep));
                        fileProperties.put("File", strRemoteFileUrl.substring(lastSep + 1, strRemoteFileUrl.length()));
                    }
                    break;
                case ConfigurationClass.STR_CONTENT:
                    try (final InputStream inStream = getRemoteFileContentAsInputStream(strRemoteFileUrl, builder)) {
                        final String fileContent = new String(inStream.readAllBytes(), StandardCharsets.UTF_8);
                        if (fileContent != null
                                && !fileContent.isBlank()) {
                            fileProperties.put(ConfigurationClass.STR_CONTENT, fileContent);
                        }
                    }
                    break;
                default:
                    final String strFeedbackErr = LogExposureClass.getUnsupportedFeatures(
                            inWhat,
                            StackWalker.getInstance().walk(frames
                                    -> frames.findFirst().map(frame
                                    -> frame.getClassName() + "." + frame.getMethodName())
                                    .orElse(LogExposureClass.STR_I18N_UNKN)));
                    throw new UnsupportedOperationException(strFeedbackErr);
            }
        } catch (InterruptedException e) {
            final String strFeedback = "Execution was interrupted... " + Arrays.toString(e.getStackTrace());
            LogExposureClass.LOGGER.warn(strFeedback);
            Thread.currentThread().interrupt(); // NOPMD by Daniel Popiniuc on 26.09.2026, 16:47
        } catch (IOException e) {
            final String strFeedback = String.format("Input/Output Exception while attempting to read "
                    + "remote XML from  URL %s as %s",
                    strRemoteFileUrl,
                    Arrays.toString(e.getStackTrace()));
            LogExposureClass.LOGGER.error(strFeedback);
        }
        return fileProperties;
    }

    /**
     * Setter for connectionTimeOut
     * @param inConnTimeOut input Long value Connection Time Out
     */
    public static void setConnectionTimeOut(final Long inConnTimeOut) {
        connectionTimeOut = inConnTimeOut;
    }
    /**
     * List and Maps management
     */
    public static final class RequestsGitHubSubClass {
        /** Variable for GitHub API */
        private static final Properties propGitHubApi = new Properties();
        /** Variable for GitHub API url */
        private static String urlGitHubApi;

        static {
            loadGitHubApiConfiguration();
        }

        /**
         * Construct
         */
        private RequestsGitHubSubClass() {
            // intentionally blank
        }

        /**
         * URL builder
         * @param owner Github repository Owner
         * @param repo Github repository Name
         * @return String
         */
        public static String buildSpecificUrlAsString(
                final String inSpecific,
                final String owner,
                final String repo) {
            final String strUrlPattern = switch (inSpecific) {
                case "LatestReleases"               -> "%s/repos/%s/%s/releases/latest";
                case "OneHundredMostRecentReleases" -> "%s/repos/%s/%s/releases?per_page=30";
                case "OneHundredMostRecentTags"     -> "%s/repos/%s/%s/tags?per_page=30";
                default -> {
                    final String strFeedbackErr = LogExposureClass.getUnsupportedFeatures(
                            inSpecific,
                            StackWalker.getInstance().walk(frames
                                    -> frames.findFirst().map(frame
                                    -> frame.getClassName() + "." + frame.getMethodName())
                                    .orElse(LogExposureClass.STR_I18N_UNKN)));
                    throw new UnsupportedOperationException(strFeedbackErr);
                }
            };
            return strUrlPattern.formatted(urlGitHubApi, owner, repo);
        }

        /**
         * Download binary file logic
         * @param url input URL for remote file
         * @param outPath local path to store intended file
         */
        public static void downloadBinaryFile(final String url, final Path outPath) {
            final HttpRequest inRequest = getHttpRequestForGitHubApi(url, HTTP_ACEPT_BINARY);
            try {
                LogExposureClass.LOGGER.info("Attempting to download following url {} as file into {}", url, outPath);
                final HttpResponse<Path> outRespose = CLIENT.send(inRequest, HttpResponse.BodyHandlers.ofFile(outPath));
                ensureSuccess(outRespose);
            } catch (IOException | InterruptedException e) {
                logResponseException(url, Arrays.toString(e.getStackTrace()));
            }
        }

        private static void loadGitHubApiConfiguration() {
            final String[] varsToPick = {"acceptJson", "timeoutSeconds", "url", "version"};
            final Properties webProperties = BasicStructuresClass
                    .PropertiesReaderSubClass
                    .getVariableFromProjectProperties("/github.properties", varsToPick);
            propGitHubApi.putAll(webProperties);
            urlGitHubApi = webProperties.getProperty("url");
            final long secondsTimeOut = Long.parseUnsignedLong(webProperties.getProperty("timeoutSeconds"));
            RequestClass.setConnectionTimeOut(secondsTimeOut);
        }

        /**
         * Get a String response via HTTP
         * @param url requested URL
         * @return content
         */
        public static HttpResponse<String> getGithubApiUrlResponse(final String url) {
            LogExposureClass.LOGGER.info("About to raise a request to {}", url);
            final HttpRequest requestContent = getHttpRequestForGitHubApi(url);
            HttpResponse<String> outRespose = null;
            try {
                outRespose = CLIENT.send(requestContent, HttpResponse.BodyHandlers.ofString());
            } catch (IOException | InterruptedException e) {
                logResponseException(url, Arrays.toString(e.getStackTrace()));
            }
            return outRespose;
        }

        /**
         * Commits gatherer
         * @param owner Github repository Owner
         * @param repo Github repository Name
         * @param sha Github repository commit SHA value
         * @return content
         */
        public static HttpResponse<String> getCommits(final String owner, final String repo, final String sha) {
            return getGithubApiUrlResponse("%s/repos/%s/%s/commits/%s".formatted(urlGitHubApi, owner, repo, sha));
        }

        private static HttpRequest getHttpRequestForGitHubApi(final String url) {
            final String acceptJson = propGitHubApi.getProperty("acceptJson");
            return getHttpRequestForGitHubApi(url, acceptJson);
        }

        private static HttpRequest getHttpRequestForGitHubApi(final String url, final String accept) {
            final Builder request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", accept)
                    .header("X-GitHub-Api-Version", propGitHubApi.getProperty("version"))
                    .GET();
            final String token = System.getenv("GITHUB_TOKEN");
            if (token != null
                     && !token.isBlank()) {
                request.header("Authorization", "Bearer " + token);
            }
            return request.build();
        }

        /**
         * Most-recent release
         * @param owner Github repository Owner
         * @param repo Github repository Name
         * @return content
         */
        public static HttpResponse<String> getSomethingSpecific(
                final String inSpecific,
                final String owner,
                final String repo) {
            final String strUrlPattern = buildSpecificUrlAsString(inSpecific, owner, repo);
            return getGithubApiUrlResponse(strUrlPattern.formatted(urlGitHubApi, owner, repo));
        }

        private static void logResponseException(final String url, final String exceptionTrace) {
            LogExposureClass.LOGGER.error(
                    "Input/Output Exception while attempting to read remote URL {} as {}",
                    url,
                    exceptionTrace);
        }

    }

}
