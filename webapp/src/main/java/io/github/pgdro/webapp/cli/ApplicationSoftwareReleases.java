/** Copyright 2026 Daniel-Gheorghe Popiniuc */
package io.github.pgdro.webapp.cli;

import io.github.pgdro.tools.core.InteractiveInputClass;
import io.github.pgdro.webapp.cli.commands.CaptureEnvironmentDetailsIntoJsonFile;
import io.github.pgdro.webapp.cli.commands.GetInformationFromDatabase;
import io.github.pgdro.webapp.cli.commands.GetLatestVersionForGithubRepositories;
import io.github.pgdro.webapp.cli.commands.GetLatestVersionForMavenPackages;
import io.github.pgdro.webapp.cli.commands.JsonSplit;
import io.github.pgdro.webapp.cli.commands.ReflectMavenProjectDependenciesIntoLocalDatabase;
import io.github.pgdro.webapp.cli.commands.WebUserInterface;
import java.nio.file.Path;
import picocli.CommandLine;

/**
 * Main Command Line
 */
@CommandLine.Command(
        name = "top",
        subcommands = {
                CaptureEnvironmentDetailsIntoJsonFile.class,
                GetInformationFromDatabase.class,
                GetLatestVersionForGithubRepositories.class,
                GetLatestVersionForMavenPackages.class,
                JsonSplit.class,
                ReflectMavenProjectDependenciesIntoLocalDatabase.class,
                WebUserInterface.class,
        }
)
public final class ApplicationSoftwareReleases {

    /**
     * Constructor
     *
     * @param args command-line arguments
     */
    /* default */ static void main(final String... args) {
        final String logFullFilePath = Path.of(
                System.getProperty("java.io.tmpdir"),
                "LogsWebApp").toAbsolutePath().toString();
        System.setProperty("myapp.log.dir", logFullFilePath);
        InteractiveInputClass.startMeUpWithParameters("/tools-webapp-pom.xml");
        final int intWebExitCode = new CommandLine(new ApplicationSoftwareReleases()).execute(args);
        InteractiveInputClass.shutMeDownWithParameters(intWebExitCode, args[0]);
    }

    /** Constructor */
    private ApplicationSoftwareReleases() {
        // intentionally left blank
    }

}
