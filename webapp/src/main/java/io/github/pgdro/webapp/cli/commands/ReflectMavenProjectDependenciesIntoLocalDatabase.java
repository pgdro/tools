package io.github.pgdro.webapp.cli.commands;

import io.github.pgdro.tools.core.ConfigurationClass;
import io.github.pgdro.tools.core.InteractiveInputClass;
import io.github.pgdro.tools.core.RegularExpressionsClass;
import io.github.pgdro.tools.core.log.LogExposureClass;
import io.github.pgdro.tools.core.project.ComponentsClass;
import io.github.pgdro.tools.core.project.ProjectClass;
import io.github.pgdro.tools.dynamic.database.DatabaseOperationsClass;
import io.github.pgdro.tools.dynamic.database.DatabaseSpecificSqLiteClass;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import picocli.CommandLine;
import picocli.CommandLine.Mixin;

/**
 * Reflect Maven Project Dependencies into Local Database
 */
@CommandLine.Command(
        name = "ReflectMavenProjectDependenciesIntoLocalDatabase",
        description = "Reflecting Maven Project Dependencies into local Database")
public class ReflectMavenProjectDependenciesIntoLocalDatabase implements Runnable {
    /** Constant for 1 */
    private static final int INT_SINGLE = 1;

    /**
     * adds the options defined in
     * CommonInteractiveClass.LocalDatabaseFileMixinClass to this command
     */
    @Mixin
    private final InteractiveInputClass.LocalDatabaseFileMixinClass optLocalDbFile
            = new InteractiveInputClass.LocalDatabaseFileMixinClass();
    /** packageName to consider (1 or many) */
    @CommandLine.Option(
            names = {"-pkg", "--packageName"},
            description = "package name in the format <groupId>:<artifactId>",
            arity = InteractiveInputClass.ARITY_ONE_OR_MORE,
            required = true)
    private static String[] packageNames;
    /** dateLimit to consider (0 or 1) */
    @CommandLine.Option(
            names = {"-dtl", "--dateTimeLimit"},
            description = "date and time to limit the most recent version",
            arity = InteractiveInputClass.ARITY_NONE_OR_ONE,
            required = false)
    private static String dateLimit;

    private static String buildMandatoryPackageNameFiltering() {
        String strReturn = "";
        if (packageNames.length == INT_SINGLE) {
            strReturn = "= '" + packageNames[0] + "'";
        } else if (packageNames.length > INT_SINGLE) {
            strReturn = "IN('" + String.join("','", packageNames) + "')";
        }
        if (dateLimit != null
                && RegularExpressionsClass
                        .ValidationSubClass
                        .isStringActuallySomething(dateLimit, ConfigurationClass.STR_DATE_HRMN) ) {
            strReturn = strReturn + " AND \"bv\".\"ReleaseDate\" <= '"
                    + dateLimit
                    + "'";
        }
        return strReturn;
    }

    /**
     * Logic to gather Maven packages details from local DB
     * @return Properties
     */
    private static Properties buildPropertiesWithRelevantMavenPackageDetails() {
        final String strFilter = buildMandatoryPackageNameFiltering();
        final String strQueryToUse = String.format(
                DatabaseOperationsClass.getPreDefinedQuery(ConfigurationClass.STR_SQLITE,
                        "MavenPackageDependencies.sql"),
                strFilter);
        LogExposureClass.LOGGER.info(strQueryToUse);
        final Properties rsProperties = new Properties();
        rsProperties.put(DatabaseOperationsClass.STR_PURPOSE,
                "List Maven packages within local database for latest version check to scan for dependencies");
        rsProperties.put(DatabaseOperationsClass.STR_QUERY2USE, strQueryToUse);
        return rsProperties;
    }

    /**
     * Main logic of the command
     */
    @Override
    public void run() {
        DatabaseSpecificSqLiteClass.setInternalDatabase(optLocalDbFile.getLocalDbFile());
        // initiate SQLite connection and statement
        try (Connection sqLiteConnection = DatabaseSpecificSqLiteClass.getSqLiteConnection();
                Statement sqLiteStatement = DatabaseOperationsClass.ConnectivitySubClass.createSqlStatement(
                        ConfigurationClass.STR_SQLITE,
                        sqLiteConnection)) {
            final Properties rsProperties = buildPropertiesWithRelevantMavenPackageDetails();
            final List<Properties> mavenPackages = DatabaseOperationsClass
                    .ResultSettingSubClass
                    .getResultSetStandardized(sqLiteStatement, rsProperties, new Properties());
            mavenPackages.forEach(pkgProperties -> {
                final String strFeedback = pkgProperties.toString();
                LogExposureClass.LOGGER.info(strFeedback);
                final String parentPom = pkgProperties.getProperty("Latest version Parent Project Object Model URL");
                if (!ConfigurationClass.STR_NULL.equalsIgnoreCase(parentPom)) {
                    ProjectClass.setParentPomFile(parentPom);
                }
                final String currentPom = pkgProperties.getProperty("Latest version Project Object Model URL");
                ProjectClass.setPomFile(currentPom);
                final List<Properties> pkgLstProp = ComponentsClass
                        .ApplicationSubClass
                        .getApplicationDetailsIntoListOfProperties();
                final String strFeedback2 = pkgLstProp.toString();
                LogExposureClass.LOGGER.info(strFeedback2);
                pkgLstProp.forEach(crtProperties -> {
                    final String rawQuery = DatabaseOperationsClass.getPreDefinedQuery(
                            ConfigurationClass.STR_SQLITE,
                            "DmlInsertDependencyDetailed.sql");
                    final String queryToUse = String.format(rawQuery,
                            crtProperties.getProperty("Application GroupId"),
                            crtProperties.getProperty("Application ArtifactId"),
                            crtProperties.getProperty("Application Version"),
                            crtProperties.getProperty("Type"),
                            crtProperties.getProperty("GroupId"),
                            crtProperties.getProperty("ArtifactId"),
                            crtProperties.getProperty("Version"));
                    DatabaseOperationsClass.executeQueryWithoutResultSet(sqLiteStatement,
                            "Adding new application dependency",
                            queryToUse);
                });
                final String transferQuery = DatabaseOperationsClass.getPreDefinedQuery(
                        ConfigurationClass.STR_SQLITE,
                        "DmlTransferDetailedDependencyIntoCompact.sql");
                DatabaseOperationsClass.executeQueryWithoutResultSet(sqLiteStatement,
                        "TransferAdding application dependenc",
                        transferQuery);
                final String cleanQuery = "DELETE FROM dependency_detailed;";
                DatabaseOperationsClass.executeQueryWithoutResultSet(sqLiteStatement,
                        "Clean Detailed Dependency",
                        cleanQuery);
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
