package io.github.pgdro.tools.core.project;

import io.github.pgdro.tools.core.StringingClass;
import io.github.pgdro.tools.core.log.LogExposureClass;
import java.util.Arrays;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.maven.model.Dependency;
import org.apache.maven.model.Model;
import org.apache.maven.model.Plugin;
import org.codehaus.plexus.interpolation.InterpolationException;
import org.codehaus.plexus.interpolation.MapBasedValueSource;
import org.codehaus.plexus.interpolation.StringSearchInterpolator;

/**
 * initiating Components class
 */
public final class LoaderClass {
    /** current Project Model Interpolator */
    private static StringSearchInterpolator prjInterpolator;
    /** current Parent Project Model Interpolator */
    private static StringSearchInterpolator prjParentInterpol;

    /**
     * get POM value through interpolation if needed
     * @param rawValue original value
     * @return String
     */
    public static String getProjectModelValueWithInterpolationIfNeeded(final String rawValue) {
        String finalValue = rawValue;
        if (rawValue == null || rawValue.isBlank()) {
            finalValue = "";
        } else if (StringingClass.StringEvaluationSubClass.isStringOneVariable(rawValue)) {
            try {
                finalValue = prjInterpolator.interpolate(rawValue);
                if (StringingClass.StringEvaluationSubClass.isStringOneVariable(finalValue)) {
                    finalValue = prjParentInterpol.interpolate(finalValue);
                }
            } catch (InterpolationException e) {
                final String strFeedback = String.format("InterpolationException %s",
                        Arrays.toString(e.getStackTrace()));
                LogExposureClass.LOGGER.error(strFeedback);
            }
        }
        return finalValue;
    }

    /**
     * Load all components: Dependencies and Plug-ins
     */
    public static void loadComponents() {
        prjInterpolator = loadProjectModelInterpolator(ProjectClass.getProjectModel());
        prjParentInterpol = loadProjectModelInterpolator(ProjectClass.getParentProjectModel());
    }

    /**
     * Loading central dependency management if set
     */
    public static Map<String, Object> loadProjectModelCentralDependencies() {
        final Map<String, Object> centralDeps = new ConcurrentHashMap<>();
        final Model prjModel = ProjectClass.getProjectModel();
        if (prjModel.getDependencyManagement() != null) {
            for (final Dependency dependency : prjModel.getDependencyManagement().getDependencies()) {
                final String strKey = dependency.getGroupId() + ":" + dependency.getArtifactId();
                final String strVersion = getProjectModelValueWithInterpolationIfNeeded(dependency.getVersion());
                centralDeps.put(strKey, strVersion);
            }
        }
        return centralDeps;
    }

    /**
     * Loading central plugin management if set
     */
    public static Map<String, Object> loadProjectModelPluginManagement() {
        final Map<String, Object> centralPlugM = new ConcurrentHashMap<>();
        final Model prjModel = ProjectClass.getProjectModel();
        if (prjModel.getBuild() != null
                && prjModel.getBuild().getPluginManagement() != null) {
            for (final Plugin plugin : prjModel.getBuild().getPluginManagement().getPlugins()) {
                final String strKey = plugin.getGroupId() + ":" + plugin.getArtifactId();
                final String strVersion = getProjectModelValueWithInterpolationIfNeeded(plugin.getVersion());
                centralPlugM.put(strKey, strVersion);
            }
        }
        return centralPlugM;
    }

    /**
     * Loading Properties for current Project Model if set
     */
    private static StringSearchInterpolator loadProjectModelInterpolator(final Model projectModel) {
        final StringSearchInterpolator interpolator = new StringSearchInterpolator();
        if (projectModel != null) {
            final Properties props = projectModel.getProperties();
            if (props != null) {
                interpolator.addValueSource(new MapBasedValueSource(props));
            }
        }
        return interpolator;
    }

    /**
     * Constructor
     */
    private LoaderClass() {
        // intentionally left blank
    }
}