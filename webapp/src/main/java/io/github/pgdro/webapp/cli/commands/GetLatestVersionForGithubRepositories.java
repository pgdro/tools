package io.github.pgdro.webapp.cli.commands;

import io.github.pgdro.tools.core.ConfigurationClass;
import io.github.pgdro.tools.core.InteractiveInputClass;
import io.github.pgdro.tools.core.file.FileStatisticsClass;
import io.github.pgdro.tools.core.log.LogExposureClass;
import io.github.pgdro.tools.dynamic.GithubApiClass;
import io.github.pgdro.tools.dynamic.GithubApiClass.LatestVersion;
import io.github.pgdro.tools.dynamic.database.DatabaseOperationsClass;
import io.github.pgdro.tools.dynamic.database.DatabaseSpecificSqLiteClass;
import io.github.pgdro.webapp.ReleasesMaintenanceClass;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import picocli.CommandLine;
import picocli.CommandLine.Mixin;

/**
 * Retrieves latest version details for Github repositories
 */
@CommandLine.Command(
        name = "GetLatestVersionForGithubRepositories",
        description = "Retrieves latest version details for Github repositories")
public class GetLatestVersionForGithubRepositories implements Runnable {
    /** Constant for "ProductKit" */
    private static final String STR_PROD_KIT = "ProductKit";
    /** Constant for "ProductRepository" */
    private static final String STR_PROD_OWNER = "ProductOwner";
    /** Constant for "ProductRepository" */
    private static final String STR_PROD_REPO = "ProductRepository";
    /** Variable for output folder */
    private static Path outDir;
    /** Variable for GithubApiClass */
    private static final GithubApiClass resolver = new GithubApiClass();

    /**
     * adds the options defined in
     * InteractiveInputClass.FolderNameOptionMixinClass to this command
     */
    @Mixin
    private static final InteractiveInputClass.FolderNameOptionMixinClass optFolderNames
            = new InteractiveInputClass.FolderNameOptionMixinClass();
    /**
     * adds the options defined in
     * CommonInteractiveClass.LocalDatabaseFileMixinClass to this command
     */
    @Mixin
    private static final InteractiveInputClass.LocalDatabaseFileMixinClass optLocalDbFile
            = new InteractiveInputClass.LocalDatabaseFileMixinClass();
    /**
     * packageName to consider (1 or many)
     */
    @CommandLine.Option(
            names = {"-groan", "--githubRepositoryOwnerAndName"},
            description = "Github repository using format <owner>/<name>",
            arity = InteractiveInputClass.ARITY_ONE_OR_MORE,
            required = true)
    private static String[] repositories;

    private static Properties buildPropertiesForGitHubRepository(
            final Properties crtRecord,
            final LatestVersion crtDetails) {
        final Properties outProps = new Properties();
        final String crtVersion = crtDetails.tag().replace("v", "");
        outProps.put("Latest Version", crtVersion);
        outProps.put("Last-Modified-UTC", crtDetails.timestamp().toString().replaceAll("[TZ]", " ").trim());
        outProps.put("URL", crtRecord.getProperty("GitHubUrl") + "/download/" + crtDetails.tag());
        outProps.put("File", crtRecord.getProperty(STR_PROD_KIT).replace("*", crtDetails.tag().replace("v", "")));
        outProps.setProperty("Checksum Algorythm", "SHA-256");
        final String kitExactName = crtRecord.getProperty(STR_PROD_KIT).replace("*", crtDetails.tag().replace("v", ""));
        final String checksumValue = FileStatisticsClass.computeSingleChecksum(outDir.resolve(kitExactName), "SHA-256");
        outProps.setProperty("Checksum Value", checksumValue);
        LogExposureClass.LOGGER.info("Statistics packed for kit file are {}", outProps);
        return outProps;
    }

    private static void downloadKitAndManageDatabaseRecords(
            final Properties crtRecord,
            final LatestVersion crtDetails) {
        final String kitName = crtRecord.getProperty(STR_PROD_KIT);
        final String kitExactName = kitName.replace("*", crtDetails.tag().replace("v", ""));
        final Path kitLocal = outDir.resolve(kitExactName);
        if (kitLocal.toFile().exists()) {
            final String strFeedbackX = String.format(
                    "Seems kit file %s from %s/%s repository has already been downloaded on local disk as %s",
                    kitLocal,
                    crtRecord.getProperty(STR_PROD_OWNER),
                    crtRecord.getProperty(STR_PROD_REPO),
                    kitLocal);
            LogExposureClass.LOGGER.info(strFeedbackX);
        } else {
            resolver.downloadFileFromReleaseAssets(
                    crtRecord.getProperty(STR_PROD_OWNER),
                    crtRecord.getProperty(STR_PROD_REPO),
                    kitName,
                    outDir);
        }
    }

    private static void initiate() {
        DatabaseSpecificSqLiteClass.setInternalDatabase(optLocalDbFile.getLocalDbFile());
        outDir = Path.of(optFolderNames.getFolderNames()[0]);
    }

    /**
     * Main logic of the command
     */
    @Override
    public void run() {
        initiate();
        final String strFilterValue = ReleasesMaintenanceClass.buildFilterValue(repositories);
        final String strPurpose = "List Github repositories within local database "
                + "for newer version check and update if found";
        final Properties rsProperties = ReleasesMaintenanceClass.buildPropertiesWithRelevantDetails(
                ReleasesMaintenanceClass.filterTypeEnum.GITHUB_REPOS,
                strFilterValue,
                strPurpose);
        // initiate SQLite connection and statement
        try (Connection sqLiteConnection = DatabaseSpecificSqLiteClass.getSqLiteConnection();
                Statement sqLiteStatement = DatabaseOperationsClass.ConnectivitySubClass.createSqlStatement(
                        ConfigurationClass.STR_SQLITE,
                        sqLiteConnection)) {
            final List<Properties> relevantReleases = DatabaseOperationsClass
                    .ResultSettingSubClass
                    .getResultSetStandardized(sqLiteStatement, rsProperties, new Properties());
            relevantReleases.forEach(crtRecord -> {
                final String crtOwner = crtRecord.getProperty(STR_PROD_OWNER);
                final String crtRepository = crtRecord.getProperty(STR_PROD_REPO);
                final String crtGitHub = crtRecord.getProperty("GitHubPackageName");
                final LatestVersion crtDetails = resolver.latest(crtOwner, crtRepository);
                final String strFeedback = String.format("For given GitHub repository %s relevant information is: {%s}",
                        crtGitHub,
                        crtDetails);
                LogExposureClass.LOGGER.info(strFeedback);
                final Instant actualLastUtc = crtDetails.timestamp();
                final Instant knownLastUtc = Instant.parse(
                        crtRecord.getProperty("Latest release date").replace(" ", "T") + "Z");
                if (actualLastUtc.isAfter(knownLastUtc)) {
                    downloadKitAndManageDatabaseRecords(crtRecord, crtDetails);
                    final Properties crtStats = buildPropertiesForGitHubRepository(crtRecord, crtDetails);
                    ReleasesMaintenanceClass.maintainNewVersionRecords(sqLiteStatement, crtRecord, crtStats);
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

}
