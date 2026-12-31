/** Copyright 2026 Daniel-Gheorghe Popiniuc */
package io.github.pgdro.webapp;

import io.github.pgdro.oshi.EnvironmentCapturingAssembleClass;
import io.github.pgdro.tools.core.ConfigurationClass;
import io.github.pgdro.tools.core.file.FileInfoClass;
import io.github.pgdro.tools.core.log.LogExposureClass;
import io.github.pgdro.tools.core.project.ProjectClass;
import io.github.pgdro.tools.core.time.TimingClass;
import io.github.pgdro.tools.core.web.HtmlClass;
import io.github.pgdro.tools.dynamic.database.DatabaseSpecificSqLiteClass;
import io.github.pgdro.tools.dynamic.web.undertow.JavaTemplateRenderingClass;
import io.github.pgdro.tools.dynamic.web.undertow.JavaTemplateRenderingClass.ParametersRecord;
import io.github.pgdro.tools.dynamic.web.undertow.UndertowParametersClass;
import io.github.pgdro.tools.dynamic.web.undertow.UndertowServerClass;
import io.undertow.server.HttpHandler;
import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.SequencedMap;
import java.util.function.Supplier;
import org.jspecify.annotations.NonNull;

/**
 * Web interface class
 */
public final class WebClass {
    /** Constant for "Software Releases" */
    private static final String STR_SOFT_RELEASES = "Software Releases";
    /** Menu */
    private static final SequencedMap<String, Map<String, String>> MAP_MENU = new LinkedHashMap<>();
    /** Variable for Folders relevant for Checksum Exposure */
    private static String[] strFolderNames = new String[0];
    /** Variable for JSON file with Locations */
    private static String jsonLocations;

    static {
        buildMenu();
    }

    private WebClass() {
        // intentionally blank
    }

    /**
     * Getter for jsonLocations
     */
    public static String[] getFolderNames() {
        return Arrays.copyOf(strFolderNames, strFolderNames.length);
    }

    /**
     * Getter for jsonLocations
     */
    public static String getJsonLocationsFile() {
        return jsonLocations;
    }

    /**
     * Menu builder
     */
    private static void buildMenu() {
        MAP_MENU.put(ConfigurationClass.STR_SOFTWARE_RLS, Map.of(
                ConfigurationClass.STR_ICON, "fa-brands fa-dev fa-2x",
                ConfigurationClass.STR_MENU, STR_SOFT_RELEASES,
                ConfigurationClass.STR_TITLE, STR_SOFT_RELEASES));
        MAP_MENU.put(ConfigurationClass.STR_TS, Map.of(
                ConfigurationClass.STR_ICON, "fa-solid fa-square-poll-horizontal fa-2x",
                ConfigurationClass.STR_MENU, "SQLite Table Statistics",
                ConfigurationClass.STR_TITLE, "SQLite Table Statistics"));
        MAP_MENU.put(ConfigurationClass.STR_FILE_HASHING, Map.of(
                ConfigurationClass.STR_ICON, "fa-solid fa-hashtag fa-2x",
                ConfigurationClass.STR_MENU, "Downloads File Hashing",
                ConfigurationClass.STR_TITLE, "Downloads File Hashing"));
        MAP_MENU.put(ConfigurationClass.STR_ENV_DTLS, Map.of(
                ConfigurationClass.STR_ICON, "fa-solid fa-computer fa-2x",
                ConfigurationClass.STR_MENU, "Environment Details",
                ConfigurationClass.STR_TITLE, "Environment Details"));
        MAP_MENU.put("locationSun", Map.of(
                ConfigurationClass.STR_ICON, "fa-solid fa-business-time fa-2x",
                ConfigurationClass.STR_MENU, "Location Time",
                ConfigurationClass.STR_TITLE, "Location Time"));
    }

    /**
     * Handle web content
     * @return PathHandler web content
     */
    @NonNull
    public static HttpHandler handleWebContent(final String inPortNumber) {
        return exchange -> {
            final ZonedDateTime startWebTimeStamp = TimingClass.getCurrentZonedDateTime();
            UndertowServerClass.handleQueryParametersAndPage(exchange);
            JavaTemplateRenderingClass.setServerExchange(exchange);
            final String page = UndertowParametersClass.getPageParameter();
            final String jsonPage = "downloadEnvironmentDetailsAsJSONfile";
            if (jsonPage.equalsIgnoreCase(page)) {
                final String jsonEnvironment =
                        EnvironmentCapturingAssembleClass.packageCurrentEnvironmentDetailsIntoJson();
                final String strContentDisp = String.format("attachment; filename=\"environment__%s__%s.json\";",
                        EnvironmentCapturingAssembleClass.getComputerName("UNNAMED_COMPUTER"),
                        TimingClass.getCurrentDateTimeUniveralTimeCoordination().replaceAll("[-:\\s\\.]", "_"));
                JavaTemplateRenderingClass
                        .ContentHandlingSubClass
                        .handleJsonContent(exchange, jsonEnvironment, strContentDisp);
            } else {
                JavaTemplateRenderingClass.setContentDispositionAndTypeValuesForHtmlContent();
                UndertowServerClass.handleCommonThings(exchange);
                JavaTemplateRenderingClass.setOutput("");
                packAllParameters(page, inPortNumber);
                JavaTemplateRenderingClass.renderTemplate("standard.jte");
            }
            final ZonedDateTime stopWebTimeStamp = TimingClass.getCurrentZonedDateTime();
            final String strFeedbackEnd = TimingClass.LogSubClass.logDuration(startWebTimeStamp,
                    stopWebTimeStamp,
                    String.format("Dynamic part for the page %s processed successfuly", page));
            LogExposureClass.LOGGER.info(strFeedbackEnd);
        };
    }

    /**
     * Packing all parameters to Template
     */
    private static void packAllParameters(final String page, final String inPortNumber) {
        final String outHeaderTags = "<link rel=\"stylesheet\" href=\"/web/static/sr.css\">";
        String title = page;
        if (!ConfigurationClass.STR_LOCALIZATION.equalsIgnoreCase(page)) {
            final Map<String, String> menuEntry = MAP_MENU.get(page);
            title = menuEntry != null ? menuEntry.getOrDefault(ConfigurationClass.STR_TITLE, page) : page;
        }
        final String outMenu = HtmlClass.buildMenuString(MAP_MENU);
        final WebInfoContextSubClass classInfo = new WebInfoContextSubClass();
        final String outContext = classInfo.dispatchPageInfoContext(page);
        final WebBodyClass classBody = new WebBodyClass();
        final String outBody = classBody.dispatchPageBody(page);
        final ParametersRecord outParameters = new ParametersRecord(
                outHeaderTags,
                page,
                inPortNumber,
                title,
                outMenu,
                outContext,
                outBody);
        JavaTemplateRenderingClass.packStandardTemplateParameters(outParameters);
    }

    /**
     * Setter for strFolderNames
     * @param inFolderNames list of Folders relevant for checksum exposure
     */
    public static void setFolderNamesForChecksumExposure(@NonNull final String... inFolderNames) {
        strFolderNames = Arrays.copyOf(inFolderNames, inFolderNames.length);
    }

    /**
     * Setter for jsonLocations
     * @param inJsonLocations JSON file with Locations as array
     */
    public static void setJsonLocationsFile(@NonNull final String inJsonLocations) {
        jsonLocations = inJsonLocations;
    }

    /**
     * Web content
     */
    private static final class WebInfoContextSubClass {
        /** Constant for empty content */
        private static final String EMPTY_CONTEXT = "<script>"
                + "document.getElementById('infoContextId').style='display:none;';"
                + "</script>";
        /** variable for dynamic info context */
        private final Map<String, Supplier<String>> mapPageInfoContxt = Map.ofEntries(
                Map.entry(ConfigurationClass.STR_ENV_DTLS,     this::infoContextEnvironmentDetails),
                Map.entry(ConfigurationClass.STR_SOFTWARE_RLS, this::infoContextInternalDatabaseStatistics),
                Map.entry(ConfigurationClass.STR_TS,           this::infoContextInternalDatabaseStatistics)
        );

        /**
         * Dispatcher for dynamic info context
         * @param requestedPage given Page ID
         * @return String with body context
         */
        private String dispatchPageInfoContext(final String requestedPage) {
            return mapPageInfoContxt.getOrDefault(requestedPage, this::infoContextEmpty).get();
        }

        /**
         * Build Object Details Information Box
         * @return String
         */
        private String infoContextEmpty() {
            return EMPTY_CONTEXT;
        }

        /**
         * Build Environment Details Information Box
         * @return String
         */
        private String infoContextEnvironmentDetails() {
            return FileInfoClass.gatherFileStatistics(Path.of(ProjectClass.getPomFile()));
        }


        /**
         * Build Object Details Information Box
         * @return String
         */
        private String infoContextInternalDatabaseStatistics() {
            return FileInfoClass.gatherFileStatistics(
                    Path.of(DatabaseSpecificSqLiteClass.getInternalDatabase()));
        }
    }

}
