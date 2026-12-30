/** Copyright 2026 Daniel-Gheorghe Popiniuc */
package io.github.pgdro.webapp;

import io.github.pgdro.oshi.EnvironmentCapturingAssembleClass;
import io.github.pgdro.oshi.EnvironmentSoftwareReleasesClass;
import io.github.pgdro.tools.core.BasicStructuresClass;
import io.github.pgdro.tools.core.ConfigurationClass;
import io.github.pgdro.tools.core.file.FileStatisticsClass;
import io.github.pgdro.tools.core.log.LogExposureClass;
import io.github.pgdro.tools.core.time.TimingClass;
import io.github.pgdro.tools.core.web.TableClass;
import io.github.pgdro.tools.dynamic.database.DatabaseSpecificSqLiteClass;
import io.github.pgdro.tools.dynamic.json.JsonToHtml;
import java.nio.file.Path;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.SequencedMap;
import java.util.function.Supplier;

/**
 * Web body content
 */
public final class WebBodyClass {
    /** variable for dynamic body */
    private final Map<String, Supplier<String>> mapPageBody = Map.ofEntries(
            Map.entry("locationSun",                       this::bodyLocationSunDetails),
            Map.entry(ConfigurationClass.STR_ENV_DTLS,     this::bodyEnvironmentDetails),
            Map.entry(ConfigurationClass.STR_SOFTWARE_RLS, this::bodySoftwareReleases),
            Map.entry(ConfigurationClass.STR_FILE_HASHING, this::bodyFileHashing),
            Map.entry(ConfigurationClass.STR_TS,           this::bodyTableStatistics)
    );

    /**
     * Constructor
     */
    public WebBodyClass() {
        // intentionally blank
    }

    /**
     * Dispatcher for dynamic body content
     * @param requestedPage given Page ID
     * @return String with body content
     */
    public String dispatchPageBody(final String requestedPage) {
        return mapPageBody.getOrDefault(requestedPage, this::bodySoftwareReleases).get();
    }

    /**
     * Outputs file statistics into an HTML table
     * @return String
     */
    private String bodyEnvironmentDetails() {
        final Properties objFeatures = new Properties();
        objFeatures.put(ConfigurationClass.STR_NEW_TAB, ConfigurationClass.STR_CATEGORY);
        final List<Properties> envDetails = EnvironmentCapturingAssembleClass
                .packageCurrentEnvironmentDetailsIntoListOfProperties();
        final List<String> desiredOrder = List.of(ConfigurationClass.STR_CATEGORY, "Element", "Value");
        final List<SequencedMap<Object, Object>> orderedList = envDetails.stream()
                .map(prop -> BasicStructuresClass.ListAndMapSubClass.sortProperties(prop, desiredOrder))
                .toList();
        return "<div><a href=\"?page=downloadEnvironmentDetailsAsJSONfile\">Dowload to a JSON file</a></div>"
                + TableClass.getListOfSequencedMapIntoHtmlTable(orderedList, objFeatures);
    }

    /**
     * Outputs file statistics into an HTML table
     * @return String
     */
    private String bodyFileHashing() {
        final String[] inAlgorithms = {"SHA-256"};
        FileStatisticsClass.setChecksumAlgorithms(inAlgorithms);
        final String[] folderNames = WebClass.getFolderNames();
        final List<Properties> foldersStatistics = new ArrayList<>();
        for (final String crtFolderName: folderNames) {
            final String strFeedback = String.format("Will process folder %s", crtFolderName);
            LogExposureClass.LOGGER.info(strFeedback);
            final ZonedDateTime refTimeStamp = TimingClass.getCurrentZonedDateTime();
            final List<Properties> crtFileStatistics = FileStatisticsClass
                    .getFileStatisticsIntoListOfProperties(crtFolderName, refTimeStamp);
            foldersStatistics.addAll(crtFileStatistics);
        }
        final List<String> desiredOrder = List.of(
                "Folder",
                "File",
                "Size [bytes]",
                ConfigurationClass.STR_SIZE,
                "SHA-256",
                "Last Modified Timestamp",
                "Last Modified Aging");
        final List<SequencedMap<Object, Object>> orderedList = foldersStatistics.stream()
                .map(prop -> BasicStructuresClass.ListAndMapSubClass.sortProperties(prop, desiredOrder))
                .toList();
        return TableClass.getListOfSequencedMapIntoHtmlTable(orderedList, new Properties());
    }

    /**
     * Sun details for all Locations with JSON
     * @return String with UI of Locations as tabs
     */
    private String bodyLocationSunDetails() {
        final Path inJsonPath = Path.of(WebClass.getJsonLocationsFile());
        return JsonToHtml.exposeSunLocationsFromArrayJsonFile(inJsonPath);
    }

    /**
     * expose Software Release details from internal DB
     * @return String software releases details
     */
    private String bodySoftwareReleases() {
        String strReturn = "No software releases found.";
        final List<Properties> softwareReleases = EnvironmentSoftwareReleasesClass.consolidateSoftwareReleases();
        if (!softwareReleases.isEmpty()) {
            final List<String> desiredOrder = List.of("Organization", "Product",
                ConfigurationClass.STR_VERSION, "Date", "Files");
            final List<SequencedMap<Object, Object>> orderedList = softwareReleases.stream()
                    .map(prop -> BasicStructuresClass.ListAndMapSubClass.sortProperties(prop, desiredOrder))
                    .toList();
            final Properties objFeatures = new Properties();
            objFeatures.put(ConfigurationClass.STR_NEW_TAB, "Profile");
            objFeatures.put(ConfigurationClass.STR_COUNTER, "#");
            strReturn = TableClass.getListOfSequencedMapIntoHtmlTable(orderedList, objFeatures);
        }
        return strReturn;
    }

    /**
     * Exposing Raw Value from String
     * @param inputString relevant String to convert
     * @return converted String
     */
    private String bodyTableStatistics() {
        final List<SequencedMap<Object, Object>> inList
        =  DatabaseSpecificSqLiteClass.SqLiteStatisticsSubClass.getTableStatisticsIntoListForHtmlTable();
        return TableClass.getListOfSequencedMapIntoHtmlTable(inList, new Properties());
    }

}
