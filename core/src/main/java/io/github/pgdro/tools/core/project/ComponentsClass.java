package io.github.pgdro.tools.core.project;

import io.github.pgdro.tools.core.BasicStructuresClass;
import io.github.pgdro.tools.core.ConfigurationClass;
import io.github.pgdro.tools.core.log.LogExposureClass;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.maven.model.Model;
import org.apache.maven.model.Plugin;


/**
 * initiating Components class
 */
public final class ComponentsClass {
    /** special value */
    private static final String UNKNOWN = "UNKNOWN";

    /**
     * Constructor
     */
    private ComponentsClass() {
        // intentionally left blank
    }

    /**
     * Project Build Plugins exposed
     * @return Map
     */
    public static Map<String, Object> getProjectModelComponent(final String strComponentName) {
        Map<String, Object> mapToReturn = new ConcurrentHashMap<>();
        final Model thisPrjModel = ProjectClass.getProjectModel();
        if (thisPrjModel != null) {
            switch(strComponentName) {
                case ApplicationSubClass.STR_PLUGINS_BUILD:
                    if (thisPrjModel.getBuild() != null) {
                        mapToReturn = getBuildPlugins(thisPrjModel);
                    }
                    break;
                case ConfigurationClass.STR_DEPENDENCIES:
                    if (thisPrjModel.getDependencies() != null) {
                        mapToReturn = getDependencies(thisPrjModel);
                    }
                    break;
                case ApplicationSubClass.STR_PLUGINS_PRFLE:
                    if (thisPrjModel.getProfiles() != null) {
                        mapToReturn = getProfilePlugins(thisPrjModel);
                    }
                    break;
                default:
                    break;
            }
        }
        return mapToReturn;
    }

    /**
     * Build Plugins gathering
     * @return Map
     */
    private static Map<String, Object> getBuildPlugins(final Model inPrjModel) {
        final Map<String, Object> mapToReturn = new ConcurrentHashMap<>();
        if (inPrjModel.getBuild().getPlugins() != null) {
            inPrjModel.getBuild().getPlugins().forEach(plugin -> {
                final String[] strKeyAndVersion = getPluginKeyAndVersion(plugin);
                mapToReturn.put(strKeyAndVersion[0], strKeyAndVersion[1]);
            });
        }
        return mapToReturn;
    }

    /**
     * Dependencies gathering
     * @return Map
     */
    private static Map<String, Object> getDependencies(final Model inPrjModel) {
        final Map<String, Object> mapToReturn = new ConcurrentHashMap<>();
        inPrjModel.getDependencies().forEach(dependency -> {
            final String strKey = dependency.getGroupId() + ":" + dependency.getArtifactId();
            final String rawVersion = dependency.getVersion();
            String strVersion;
            if (rawVersion == null) {
                final String strVariable = String.format(ProjectClass.PATTERN, dependency.getArtifactId());
                strVersion = LoaderClass.getProjectModelValueWithInterpolationIfNeeded(strVariable);
            } else {
                strVersion = LoaderClass.getProjectModelValueWithInterpolationIfNeeded(dependency.getVersion());
                final Map<String, Object> depManaged = LoaderClass.loadProjectModelCentralDependencies();
                if (strVersion.isEmpty()
                        && depManaged != null
                        && !depManaged.isEmpty()) {
                    strVersion = depManaged.getOrDefault(strKey, UNKNOWN).toString();
                }
            }
            mapToReturn.put(strKey, strVersion);
        });
        return mapToReturn;
    }

    private static String[] getPluginKeyAndVersion(final Plugin inPlugin) {
        final String strKey = inPlugin.getGroupId() + ":" + inPlugin.getArtifactId();
        final String[] strReturn = {strKey, ""};
        final String rawVersion = inPlugin.getVersion();
        if (rawVersion == null) {
            final String strVariable = String.format(ProjectClass.PATTERN, inPlugin.getArtifactId());
            strReturn[1] = LoaderClass.getProjectModelValueWithInterpolationIfNeeded(strVariable);
        } else {
            strReturn[1] = LoaderClass.getProjectModelValueWithInterpolationIfNeeded(rawVersion);
            final Map<String, Object> depManaged = LoaderClass.loadProjectModelCentralDependencies();
            final Map<String, Object> pluginCentralVers = LoaderClass.loadProjectModelPluginManagement();
            if (strReturn[1].isEmpty()
                    && depManaged != null
                    && !depManaged.isEmpty()
                    && pluginCentralVers != null
                    && !pluginCentralVers.isEmpty()) {
                strReturn[1] = pluginCentralVers.getOrDefault(strReturn[0], UNKNOWN).toString();
            }
        }
        return strReturn;
    }

    /**
     * Profile Plugins gathering
     * @return Map
     */
    private static Map<String, Object> getProfilePlugins(final Model inPrjModel) {
        final Map<String, Object> mapToReturn = new ConcurrentHashMap<>();
        inPrjModel.getProfiles().forEach(profile -> {
            if (profile.getBuild() != null) {
                profile.getBuild().getPlugins().forEach(plugin -> {
                    final String[] strKeyAndVersion = getPluginKeyAndVersion(plugin);
                    mapToReturn.put(strKeyAndVersion[0], strKeyAndVersion[1]);
                });
            }
        });
        return mapToReturn;
    }

    /**
     * initiating Components class
     */
    public static final class ApplicationSubClass {
        /** constant for Build Plugins */
        /* default */ public static final String STR_PLUGINS_BUILD = "BuildPlugins";
        /** constant for Profile Plugins */
        /* default */ public static final String STR_PLUGINS_PRFLE = "ProfilePlugins";

        /**
         * Application details
         * @return String
         */
        public static String getApplicationDetails() {
            final Model projectModel = ProjectClass.getProjectModel();
            final StringBuilder strJsonString = new StringBuilder(100);
            final Map<String, Object> mapPom = ProjectClass.getProjectObjectModelMap();
            strJsonString.append("\"Application\":{")
                    .append(mapPom.get("GroupIdArtifactIdVersion").toString());
            final Map<String, Object> projDependencies
                    = ComponentsClass.getProjectModelComponent(ConfigurationClass.STR_DEPENDENCIES);
            if (!projDependencies.isEmpty()) {
                strJsonString.append(",\"Dependencies\":")
                        .append(BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(projDependencies));
            }
            final Map<String, Object> projBuildPlugins = ComponentsClass.getProjectModelComponent(STR_PLUGINS_BUILD);
            if (!projBuildPlugins.isEmpty()) {
                strJsonString.append(",\"Build Plugins\":")
                        .append(BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(projBuildPlugins));
            }
            final Map<String, Object> projPrflPlugins = ComponentsClass.getProjectModelComponent(STR_PLUGINS_PRFLE);
            if (!projPrflPlugins.isEmpty()) {
                strJsonString.append(",\"Profile Plugins\":")
                        .append(BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(projPrflPlugins));
            }
            if (!projectModel.getModules().isEmpty()) {
                strJsonString.append(getComponentModulesDetailsIfProjectModulesArePresent(projectModel));
            }
            final Map<String, Object> projLibModules = getProjectModuleLibraries();
            if (projLibModules.isEmpty()) {
                strJsonString.append(",\"Library Modules\":")
                        .append(BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(projLibModules));
            }
            final String strFeedback = "I just captured Application information...";
            LogExposureClass.LOGGER.debug(strFeedback);
            return strJsonString.append('}').toString();
        }

        /**
         * Application Details into List of Properties
         *
         * @return List
         */
        public static List<Properties> getApplicationDetailsIntoListOfProperties() {
            final List<Properties> resultReleases = new ArrayList<>();
            final Model projectModel = ProjectClass.getProjectModel();
            final Properties appProperties = new Properties();
            appProperties.put("Application GroupId", ProjectClass.getProjectGroupId());
            appProperties.put("Application ArtifactId", projectModel.getArtifactId());
            appProperties.put("Application Version", ProjectClass.getProjectVersion());
            final Map<String, Object> projDependencies = ComponentsClass
                    .getProjectModelComponent(ConfigurationClass.STR_DEPENDENCIES);
            if (!projDependencies.isEmpty()) {
                projDependencies.forEach((strKey, objValue) -> {
                    final Properties depProperties = new Properties();
                    depProperties.put("Type", "Direct Dependency");
                    final String[] arrayGrpArtif = strKey.split(":");
                    depProperties.put("GroupId", arrayGrpArtif[0]);
                    depProperties.put("ArtifactId", arrayGrpArtif[1]);
                    depProperties.put("Version", objValue);
                    depProperties.putAll(appProperties);
                    resultReleases.add(depProperties);
                });
            }
            return resultReleases;
        }

        /**
         * Application Details into Map
         *
         * @return Map
         */
        public static Map<String, Object> getApplicationDetailsIntoMap() {
            final Map<String, Object> appDetails = new ConcurrentHashMap<>();
            final Model projectModel = ProjectClass.getProjectModel();
            appDetails.put("Application - "
                    + ProjectClass.getProjectGroupId()
                    + ":" + projectModel.getArtifactId(),
                    ProjectClass.getProjectVersion());
            final Map<String, Object> projDependencies
                    = ComponentsClass.getProjectModelComponent(ConfigurationClass.STR_DEPENDENCIES);
            if (!projDependencies.isEmpty()) {
                projDependencies.forEach((strKey, objValue) -> appDetails.put("Direct Dependency - "
                                + strKey, objValue));
            }
            final Map<String, Object> projBuildPlugins = ComponentsClass.getProjectModelComponent(STR_PLUGINS_BUILD);
            if (!projBuildPlugins.isEmpty()) {
                projBuildPlugins.forEach((strKey, objValue) -> appDetails.put("Build Plugins - "
                        + strKey, objValue));
            }
            final Map<String, Object> projPrflPlugins = ComponentsClass.getProjectModelComponent(STR_PLUGINS_PRFLE);
            if (!projPrflPlugins.isEmpty()) {
                projPrflPlugins.forEach((strKey, objValue) -> appDetails.put("Profile Plugins - "
                        + strKey, objValue));
            }
            final Map<String, Object> projLibModules = getProjectModuleLibraries();
            if (!projLibModules.isEmpty()) {
                projLibModules.forEach((strKey, objValue) -> appDetails.put("Library Module - "
                        + strKey, objValue));
            }
            return appDetails;
        }

        /**
         * expose Project Modules (if defined)
         * @param projectModel current project model
         * @return JSON String with module details
         */
        private static String getComponentModulesDetailsIfProjectModulesArePresent(final Model projectModel) {
            final StringBuilder strJsonString = new StringBuilder(100);
            strJsonString.append(",\"Component Modules\":[");
            final Path pathPomFile = Path.of(ProjectClass.getPomFile());
            final StringBuilder strJsonModule = new StringBuilder(100);
            final Map<String, Object> mapPom = ProjectClass.getProjectObjectModelMap();
            projectModel.getModules().forEach(module -> {
                final String crtModulePom = pathPomFile.getParent()
                        + File.separator + module + File.separator + "pom.xml";
                if (!strJsonModule.isEmpty()) {
                    strJsonModule.append(',');
                }
                ProjectClass.setPomFile(crtModulePom);
                ProjectClass.loadProjectModel();
                strJsonModule.append("{\"POM\":\"")
                        .append(crtModulePom.replace("\\", "\\\\"))
                        .append("\",")
                        .append(mapPom.get("GroupIdArtifactIdVersion").toString());
                final Map<String, Object> mdlDependencies = ComponentsClass.getProjectModelComponent(
                        ConfigurationClass.STR_DEPENDENCIES);
                if (!mdlDependencies.isEmpty()) {
                    strJsonModule.append(",\"Dependencies\":")
                            .append(BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(mdlDependencies));
                }
                strJsonModule.append('}');
            });
            strJsonString.append(strJsonModule).append(']');
            return strJsonString.toString();
        }

        /**
         * Map with current project module libraries
         * @return Map with modules name and its version
         */
        public static Map<String, Object> getProjectModuleLibraries() {
            // Initialize the concurrent map
            final Map<String, Object> moduleMap = new ConcurrentHashMap<>();
            // Get the boot layer (the primary module layer)
            ModuleLayer.boot().modules().forEach(module -> {
                final String strName = module.getName();
                final String strVersion = module.getDescriptor().toNameAndVersion()
                        .substring(strName.length() + 1);
                moduleMap.put(strName, strVersion);
            });
            return moduleMap;
        }

        /**
         * Constructor
         */
        private ApplicationSubClass() {
            // intentionally left blank
        }

    }

}
