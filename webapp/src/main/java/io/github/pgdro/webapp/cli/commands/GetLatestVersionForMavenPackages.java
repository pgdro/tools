/** Copyright 2026 Daniel-Gheorghe Popiniuc */
package io.github.pgdro.webapp.cli.commands;

import io.github.pgdro.tools.core.ConfigurationClass;
import io.github.pgdro.tools.core.InteractiveInputClass;
import io.github.pgdro.tools.core.log.LogExposureClass;
import io.github.pgdro.tools.core.remote.MavenCentralInformationRetrievalClass;
import io.github.pgdro.tools.dynamic.database.DatabaseOperationsClass;
import io.github.pgdro.tools.dynamic.database.DatabaseSpecificSqLiteClass;
import io.github.pgdro.webapp.ReleasesMaintenanceClass;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import picocli.CommandLine;
import picocli.CommandLine.Mixin;

/**
 * Retrieves latest version details for Maven packages
 */
@CommandLine.Command(
        name = "GetLatestVersionForMavenPackages",
        description = "Retrieves latest version details for Maven packages")
public class GetLatestVersionForMavenPackages implements Runnable {

    /**
     * adds the options defined in
     * CommonInteractiveClass.LocalDatabaseFileMixinClass to this command
     */
    @Mixin
    private final InteractiveInputClass.LocalDatabaseFileMixinClass optLocalDbFile
            = new InteractiveInputClass.LocalDatabaseFileMixinClass();
    /**
     * packageName to consider (1 or many)
     */
    @CommandLine.Option(
            names = {"-pkg", "--packageName"},
            description = "package name in the format <groupId>:<artifactId>",
            arity = InteractiveInputClass.ARITY_ONE_OR_MORE,
            required = false)
    private static String[] packageNames;

    /**
     * Main logic of the command
     */
    @Override
    public void run() {
        DatabaseSpecificSqLiteClass.setInternalDatabase(optLocalDbFile.getLocalDbFile());
        final String strFilterValue = ReleasesMaintenanceClass.buildFilterValue(packageNames);
        final String strPurpose = "List Maven packages within local database "
                + "for latest version check and update if newer found";
        final Properties rsProperties = ReleasesMaintenanceClass.buildPropertiesWithRelevantDetails(
                ReleasesMaintenanceClass.filterTypeEnum.MAVEN_PACKAGES,
                strFilterValue,
                strPurpose);
        // initiate SQLite connection and statement
        try (Connection sqLiteConnection = DatabaseSpecificSqLiteClass.getSqLiteConnection();
                Statement sqLiteStatement = DatabaseOperationsClass.ConnectivitySubClass.createSqlStatement(
                        ConfigurationClass.STR_SQLITE,
                        sqLiteConnection)) {
            final List<Properties> mavenPackages = DatabaseOperationsClass
                    .ResultSettingSubClass
                    .getResultSetStandardized(sqLiteStatement, rsProperties, new Properties());
            mavenPackages.forEach(pkgProperties -> {
                final String currentPackage = pkgProperties.getProperty("ProductPackage");
                MavenCentralInformationRetrievalClass.setRelevantPackageName(currentPackage);
                final String actualLastModifUtc = MavenCentralInformationRetrievalClass
                        .getMavenMetadataXmlLastModifiedUtcAttributeValue();
                if (actualLastModifUtc == null) {
                    final String strFeedeback = String.format("For package %s"
                            + " following analysis of maven-metadata.xml"
                            + " could not be completed, "
                            + "hence any analysis will skip this package",
                            currentPackage);
                    LogExposureClass.LOGGER.info(strFeedeback);
                } else {
                    final boolean haveToProceed = captureMavenMetadataXmlLastModifiedUtcValueIfOlderOrMissing(
                            sqLiteStatement,
                            pkgProperties,
                            actualLastModifUtc);
                    if (haveToProceed) {
                        determinationMavenPackageLatestVersion(sqLiteStatement, pkgProperties, currentPackage);
                    } else {
                        final String strFeedeback = String.format("For package %s"
                                + " following analysis of maven-metadata.xml resulted in finding"
                                + " same Last-Modified-UTC (%s) value as known on inside local database (%s), "
                                + "hence no further proceeding is neccessary",
                                currentPackage,
                                actualLastModifUtc,
                                pkgProperties.getProperty("ProductLastModifiedUtc"));
                        LogExposureClass.LOGGER.info(strFeedeback);
                    }
                }
            });
        } catch(SQLException el){
            final String strFeedbackErr = String.format("%s connection has failed at %s: %s",
                    ConfigurationClass.STR_SQLITE,
                    Arrays.toString(el.getStackTrace()),
                    el.getLocalizedMessage()
            );
            LogExposureClass.LOGGER.error(strFeedbackErr);
        }
    }

    /**
     * Capture maven-metadata.xml Last-Modified-Utc value if older / missing
     * @param sqLiteStatement SQLite statement
     * @param inPkgProperties input package Properties
     * @param actualLastModifUtc current Last-Modified-UTC
     * @return boolean
     */
    private static boolean captureMavenMetadataXmlLastModifiedUtcValueIfOlderOrMissing(
            final Statement sqLiteStatement,
            final Properties inPkgProperties,
            final String actualLastModifUtc
    ) {
        boolean haveToProceed = false;
        String strPurpose = "unknown";
        final String knownLastModifUtc = inPkgProperties.getProperty("ProductLastModifiedUtc", "");
        if (ConfigurationClass.STR_NULL.equalsIgnoreCase(knownLastModifUtc)) {
            haveToProceed = true;
            strPurpose = "Add missing mavenMetadataLastModifiedUtc attribute to Product";
        } else if (knownLastModifUtc.equalsIgnoreCase(actualLastModifUtc)) {
            strPurpose = "actualLastUtc == knownLastUtc";
        } else {
            LogExposureClass.LOGGER.debug("Actual Last-Modified-UTC value is {} vs. Know which is {}",
                    actualLastModifUtc,
                    knownLastModifUtc);
            final ZonedDateTime actualLastUtc = ZonedDateTime.parse(actualLastModifUtc.replace(" ", "T") + "Z");
            final ZonedDateTime knownLastUtc = ZonedDateTime.parse(knownLastModifUtc.replace(" ", "T") + "Z");
            if (actualLastUtc.isAfter(knownLastUtc)) {
                strPurpose = "Update mavenMetadataLastModifiedUtc attribute with newer value to Product";
                haveToProceed = true;
            }
        }
        if (haveToProceed) {
            final String strRawQueryProd = DatabaseOperationsClass.getPreDefinedQuery(
                    ConfigurationClass.STR_SQLITE,
                    "DmlUpdateProductJsonDetails.sql");
            final String strQueryModify = String.format(strRawQueryProd,
                    "JSON_SET(\"ProductJsonDetails\", '$.mavenMetadataLastModifiedUtc', '" + actualLastModifUtc + "')",
                    Integer.parseUnsignedInt(inPkgProperties.getProperty("ProductId")));
            LogExposureClass.LOGGER.info(strQueryModify);
            DatabaseOperationsClass.executeQueryWithoutResultSet(sqLiteStatement,
                    strPurpose,
                    strQueryModify);
        }
        return haveToProceed;
    }

    private static void determinationMavenPackageLatestVersion(
            final Statement sqLiteStatement,
            final Properties inPkgProperties,
            final String inMavenPackage
    ) {
        // only proceed if actualLastModifUtc is newer than knownLastModifUtc
        final String knownLatesVersion = inPkgProperties.getProperty("Latest release version");
        final Properties crtStats = getMavenPackageStats(inPkgProperties, inMavenPackage);
        final String foundLatesVersion = crtStats.getProperty("Latest Version");
        if (foundLatesVersion.compareTo(knownLatesVersion) == 0) {
            final String strFeedback = String.format("Found version %s"
                    + " matches most recent reflected version %s,"
                    + " hence no further action for %s package will take place",
                    foundLatesVersion,
                    knownLatesVersion,
                    inMavenPackage);
            LogExposureClass.LOGGER.info(strFeedback);
        } else {
            ReleasesMaintenanceClass.maintainNewVersionRecords(sqLiteStatement, inPkgProperties, crtStats);
        }
    }

    /**
     * Get Maven package statistics
     * @param pkgProperties input Maven package properties
     * @return Properties
     */
    private static Properties getMavenPackageStats(final Properties pkgProperties, final String inMavenPackage) {
        final String pkgFeedback = String.format("Package attributes from internal database is %s",
                pkgProperties.toString());
        LogExposureClass.LOGGER.info(pkgFeedback);
        final String crtPackaging = pkgProperties.getProperty("ProductPackaging");
        MavenCentralInformationRetrievalClass.setRelevantPackagingValue(crtPackaging);
        final String chkSumAlgorithm = pkgProperties.getProperty("ProductDefaultChecksumAlgorithm", "SHA-256");
        MavenCentralInformationRetrievalClass.setRelevantPackageChecksumAlgorithm(chkSumAlgorithm);
        final boolean onlyStableVers = InteractiveInputClass.ARITY_ONLY_ONE
                .equalsIgnoreCase(pkgProperties.getProperty("ProductOnlyStable"));
        final String strFeedeback = String.format("For package %s and packaging %s will be looking for %s",
                inMavenPackage,
                crtPackaging,
                onlyStableVers ? "latestVersion as this package only has Stable Releases" :
                    "stable releases by analyzing all versions while ignoring pre-releases");
        LogExposureClass.LOGGER.info(strFeedeback);
        final Properties crtStats = MavenCentralInformationRetrievalClass
                .getLatestVersionStatisticsFromMavenCentralRepository(onlyStableVers);
        final String statsFeedback = String.format("Package restrieved statistics are %s",
                crtStats.toString());
        LogExposureClass.LOGGER.info(statsFeedback);
        return crtStats;
    }

}
