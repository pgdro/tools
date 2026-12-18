package io.github.pgdro.utilities.cli.commands;

import io.github.pgdro.tools.core.InteractiveInputClass;
import io.github.pgdro.tools.core.log.LogExposureClass;
import io.github.pgdro.tools.core.project.ComponentsClass;
import io.github.pgdro.tools.core.project.ProjectClass;
import picocli.CommandLine;
import picocli.CommandLine.Mixin;

/**
 * Captures sub-folder from a Given Folder into Log file
 */
@CommandLine.Command(name = "AnalyzePomFiles",
                     description = "Exposes information from one or multiple Project Object Model "
                             + "(Apache Maven configuration file)")
public class AnalyzePomFiles implements Runnable {
    /**
     * adds the options defined in
     * InteractiveInputClass.FileNameOptionMixinClass to this command
     */
    @Mixin
    private final InteractiveInputClass.InFileNameOptionMixinClass optFileNames
            = new InteractiveInputClass.InFileNameOptionMixinClass();

    /**
     * Main
     */
    @Override
    public void run() {
        final String strFeedbackThis = String.format("For this project relevant POM information is: {%s}",
                ComponentsClass.ApplicationSubClass.getApplicationDetails());
        LogExposureClass.LOGGER.info(strFeedbackThis);
        final String[] inFiles = optFileNames.getInFileNames();
        for (final String strFileName : inFiles) {
            ProjectClass.setPomFile(strFileName);
            final String strFeedback = String.format("For given POM file %s relevant information is: {%s}",
                    strFileName,
                    ComponentsClass.ApplicationSubClass.getApplicationDetails());
            LogExposureClass.LOGGER.info(strFeedback);
        }
    }

    /**
     * Private constructor to prevent instantiation
     */
    protected AnalyzePomFiles() {
        // intentionally left blank
    }

}
