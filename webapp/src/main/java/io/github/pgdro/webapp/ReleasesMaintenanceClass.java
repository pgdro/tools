/** Copyright 2026 Daniel-Gheorghe Popiniuc */
package io.github.pgdro.webapp;

import io.github.pgdro.tools.core.ConfigurationClass;
import io.github.pgdro.tools.core.log.LogExposureClass;
import io.github.pgdro.tools.dynamic.database.DatabaseOperationsClass;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Release maintenance logic class
 */
public final class ReleasesMaintenanceClass {
    /** Constant for 1 */
    private static final int INT_SINGLE = 1;
    /** Constant for kitFile */
    public static final String STR_KIT_FILE = "kitFile";
    /** Cached time zones */
    private static final Map<String, DbStructureRecord> CACHE = new ConcurrentHashMap<>();

    /** Enumeration for types of Time-stamp */
    public enum filterTypeEnum {
        GITHUB_REPOS,
        MAVEN_PACKAGES
    }

    /** Record for ZoneInfo */
    /* default */ public record DbStructureRecord(
        String rawFileNameGet,
        String getPurpose,
        String rawFileNameAdd,
        String addPurpose,
        String idColumnName) {}

    static {
        loadDatabaseStructureRecord();
    }

    /**
     * Constructor
     */
    private ReleasesMaintenanceClass() {
        // intentionally blank
    }

    /**
     * Filter value builder
     * @param inputMultiString input multi-String
     * @return String
     */
    public static String buildFilterValue(final String... inputMultiString) {
        String strReturn = "";
        if (inputMultiString == null ) {
            strReturn = "IS NOT NULL"; // considering everything
        } else if (inputMultiString.length == INT_SINGLE) {
            strReturn = "= '" + inputMultiString[0] + "'";
        } else if (inputMultiString.length > INT_SINGLE) {
            strReturn = "IN('" + String.join("','", inputMultiString) + "')";
        }
        return strReturn;
    }

    /**
     * Logic to gather Maven packages details from local DB
     * @param strFilter input filter value
     * @param sqlQuery input query
     * @param strPurpose input purpose
     * @return Properties
     */
    public static Properties buildPropertiesRelevantReleaseDetails(
            final String strFilter,
            final String sqlQuery,
            final String strPurpose) {
        final String strQueryToUse = String.format(
                DatabaseOperationsClass.getPreDefinedQuery(ConfigurationClass.STR_SQLITE, sqlQuery),
                strFilter);
        LogExposureClass.LOGGER.info(strQueryToUse);
        final Properties rsProperties = new Properties();
        rsProperties.put(DatabaseOperationsClass.STR_PURPOSE, strPurpose);
        rsProperties.put(DatabaseOperationsClass.STR_QUERY2USE, strQueryToUse);
        return rsProperties;
    }

    /**
     * Preparing Properties for DB relevant details retrieval
     * @param strFilterValue input Filter value
     * @return Properties
     */
    public static Properties buildPropertiesWithRelevantDetails(
            final filterTypeEnum strFilterType,
            final String strFilterValue,
            final String strPurpose) {
        final String strFilter = switch (strFilterType) {
            case GITHUB_REPOS -> """
            AND JSON_EXTRACT("ci"."ProductJsonDetails", '$.kit') IS NOT NULL
            AND "p"."GitHubUrl"             IS NOT NULL
            AND "p"."GitHubPackageName"     """ + strFilterValue;
            case MAVEN_PACKAGES -> System.lineSeparator() + """
            AND JSON_EXTRACT("p"."ProductJsonDetails", '$.onlyStable') IS NOT NULL
            AND "p"."MavenCentralGroupUrl"  IS NOT NULL
            AND "p"."MavenPackageName"      """ + strFilterValue;
        };
        final String rawQuery = DatabaseOperationsClass
                .getPreDefinedQuery(ConfigurationClass.STR_SQLITE, "ReleasesListProductBranches.sql");
        final String strQueryToUse = String.format(rawQuery, strFilter);
        LogExposureClass.LOGGER.info(strQueryToUse);
        final Properties rsProperties = new Properties();
        rsProperties.put(DatabaseOperationsClass.STR_PURPOSE, strPurpose);
        rsProperties.put(DatabaseOperationsClass.STR_QUERY2USE, strQueryToUse);
        return rsProperties;
    }

    /**
     * ID retrieve or insert then re-retrieve
     * @param sqLiteStatement input SQLite statement
     * @param inPkgProperties input Maven package Properties
     * @param inStats input Maven package statistics
     * @param inType input type
     * @return id as long
     */
    private static long getIdIfExistsOtherwiseInsertIt(
            final Statement sqLiteStatement,
            final Properties inPkgProperties,
            final Properties inStats,
            final String inType)
    {
        final String strRawQueryGet = DatabaseOperationsClass.getPreDefinedQuery(
                ConfigurationClass.STR_SQLITE,
                CACHE.get(inType).rawFileNameGet);
        final String strRawQueryAdd = DatabaseOperationsClass.getPreDefinedQuery(
                ConfigurationClass.STR_SQLITE,
                CACHE.get(inType).rawFileNameAdd);
        String qryRetrieve = "";
        String qryNewVersion = "";
        if (ConfigurationClass.STR_VERSION.equalsIgnoreCase(inType)) {
            final String foundLatestVersion = inStats.getProperty("Latest Version");
            qryRetrieve = String.format(strRawQueryGet,
                    Integer.parseUnsignedInt(inPkgProperties.get("BranchId").toString()),
                    foundLatestVersion);
            qryNewVersion = String.format(strRawQueryAdd,
                    Integer.parseUnsignedInt(inPkgProperties.get("BranchId").toString()),
                    foundLatestVersion,
                    inStats.getProperty("Last-Modified-UTC"));
        }
        if (STR_KIT_FILE.equalsIgnoreCase(inType)) {
            qryRetrieve = String.format(strRawQueryGet,
                    inStats.getProperty("File"),
                    inStats.getProperty("URL"));
            qryNewVersion = String.format(strRawQueryAdd,
                    inStats.getProperty("File"),
                    inStats.getProperty("URL"));
        }
        LogExposureClass.LOGGER.info(qryRetrieve);
        final Properties rsProperties = DatabaseOperationsClass.packageResultSetProperties(
                CACHE.get(inType).getPurpose,
                qryRetrieve,
                DatabaseOperationsClass.STR_VALUES);
        final List<Properties> resultSetGet = DatabaseOperationsClass
                .ResultSettingSubClass
                .getResultSetStandardized(sqLiteStatement, rsProperties, new Properties());
        final String strFeedback = String.format("Result-set following retrieval of %s is %s",
                inType,
                resultSetGet.toString());
        LogExposureClass.LOGGER.info(strFeedback);
        long idToReturn;
        if (resultSetGet.isEmpty()) {
            LogExposureClass.LOGGER.info(qryNewVersion);
            DatabaseOperationsClass.executeQueryWithoutResultSet(sqLiteStatement,
                    CACHE.get(inType).addPurpose,
                    qryNewVersion);
            idToReturn = getIdIfExistsOtherwiseInsertIt(sqLiteStatement, inPkgProperties, inStats, inType);
        } else {
            idToReturn = Long.parseUnsignedLong(resultSetGet.getFirst().getProperty(CACHE.get(inType).idColumnName));
        }
        return idToReturn;
    }

    /**
     * Loader for CACHE
     */
    private static void loadDatabaseStructureRecord() {
        CACHE.put(ConfigurationClass.STR_VERSION,
                new DbStructureRecord(
                        "DqlGetMavenPackageVersionId.sql",
                        "Retrieve latest version from local database",
                        "DmlInsertNewVersion.sql",
                        "Insert newly found version",
                        "VersionId"));
        CACHE.put(STR_KIT_FILE,
                new DbStructureRecord(
                        "DqlGetNewKitFile.sql",
                        "Retrieve kit file for latest version from local database",
                        "DmlInsertNewKitFile.sql",
                        "Insert Kit file for newly found version",
                        "FileId"));
    }

    /**
     * Maintain new version records
     * @param sqLiteStatement input SQLite statement
     * @param inPkgProperties input package Properties
     * @param inStats input package statistics
     */
    public static void maintainNewVersionRecords(
            final Statement sqLiteStatement,
            final Properties inPkgProperties,
            final Properties inStats) {
        final long lngVersionId = getIdIfExistsOtherwiseInsertIt(
                sqLiteStatement,
                inPkgProperties,
                inStats,
                ConfigurationClass.STR_VERSION);
        final long lngKitFileId = getIdIfExistsOtherwiseInsertIt(
                sqLiteStatement,
                inPkgProperties,
                inStats,
                STR_KIT_FILE);
        final String newChecksum = "{\"" + inStats.getProperty("Checksum Algorythm") + "\":"
                + "\"" + inStats.getProperty("Checksum Value") + "\"}";
        final String rawQueryId = DatabaseOperationsClass.getPreDefinedQuery(
                ConfigurationClass.STR_SQLITE,
                "DmlInsertNewVersionFiles.sql");
        final String addQueryInstId = String.format(
                rawQueryId,
                lngVersionId,
                Integer.parseUnsignedInt(inPkgProperties.getProperty("File Installed Id")),
                "InstalledIdentifier",
                newChecksum);
        LogExposureClass.LOGGER.info(addQueryInstId);
        DatabaseOperationsClass.executeQueryWithoutResultSet(
                sqLiteStatement,
                "Add InstalledIdentifier file for newly added version",
                addQueryInstId);
        final String addQueryKitId = String.format(
                rawQueryId,
                lngVersionId,
                lngKitFileId,
                "Kit",
                newChecksum);
        LogExposureClass.LOGGER.info(addQueryKitId);
        DatabaseOperationsClass.executeQueryWithoutResultSet(
                sqLiteStatement,
                "Add Kit file for newly added version",
                addQueryKitId);
    }

}
