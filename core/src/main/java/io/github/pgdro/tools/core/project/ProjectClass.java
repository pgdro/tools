/** Copyright 2026 Daniel-Gheorghe Popiniuc */
package io.github.pgdro.tools.core.project;

import io.github.pgdro.tools.core.ConfigurationClass;
import io.github.pgdro.tools.core.StringingClass;
import io.github.pgdro.tools.core.log.LogExposureClass;
import io.github.pgdro.tools.core.remote.RequestClass;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.maven.model.Developer;
import org.apache.maven.model.Model;
import org.apache.maven.model.io.xpp3.MavenXpp3Reader;
import org.codehaus.plexus.util.xml.pull.XmlPullParserException;

/**
 * Project related goodies
 */
public final class ProjectClass {
    /** constant for variable building */
    public static final String PATTERN = "${%s.version}";
    /** working POM file as String */
    private static String pomFile;
    /** working parent POM file as String */
    private static String pomParentFile;
    /** current Project Model */
    private static Model prjModel;
    /** current Project Parent Model */
    private static Model prjParentModel;
    /** Cached time zones */
    private static final Map<String, Object> POM_MAP = new ConcurrentHashMap<>();

    /**
     * retrieving first Developer within Project Model
     * @return String with first developer value
     */
    public static String getFirstDeveloper() {
        final List<Developer> prjDevs = prjModel.getDevelopers();
        String prjFirstDeveloper = "Developer(s) not defined";
        if (prjDevs != null
            && !prjDevs.isEmpty()) {
                prjFirstDeveloper = prjModel.getDevelopers().getFirst().getName();
        }
        if (prjParentModel != null) {
            prjFirstDeveloper = prjParentModel.getDevelopers().getFirst().getName();
        }
        return prjFirstDeveloper;
    }

    /**
     * Getter for prjParentModel
     * @return Model
     */
    public static Model getParentProjectModel() {
        return prjParentModel;
    }

    /**
     * Getter for pomFile
     * @return String
     */
    public static String getPomFile() {
        return pomFile;
    }

    /**
     * Getter for projectGroupId
     * @return String with groupId
     */
    public static String getProjectGroupId() {
        return POM_MAP.get("groupId").toString();
    }

    /**
     * Getter for POM_MAP
     * @return Map of String and Object
     */
    public static Map<String, Object> getProjectObjectModelMap() {
        return POM_MAP;
    }

    /**
     * Getter for projectModel
     * @return Model
     */
    public static Model getProjectModel() {
        return prjModel;
    }

    /**
     * get Project Model content
     * @param pomReference string for Project Object Model location
     * @return Model object
     */
    private static Model getProjectModelContent(final String pomReference) {
        Model model = null;
        if (pomReference != null) {
            if (pomReference.startsWith("https://")) {
                model = ProjectObjectModelHandlingSubClass.getRemotePom(pomReference);
            } else if (Files.exists(Path.of(pomReference))) {
                model = ProjectObjectModelHandlingSubClass.getDiskPom(pomReference);
            } else {
                model = ProjectObjectModelHandlingSubClass.getJarPom(pomReference);
            }
        }
        return model;
    }

    /**
     * getter for Project Name
     * @return String
     */
    public static String getProjectName() {
        return prjModel.getName();
    }

    /**
     * Exposes project version
     * @return String with version
     */
    public static String getProjectVersion() {
        return POM_MAP.get(ConfigurationClass.STR_VERSION).toString();
    }

    /**
     * Exposes project version
     * @param inProjectModel input Project Model
     * @return String with version
     */
    public static String getProjectVersion(final Model inProjectModel) {
        String projectVersion = inProjectModel.getVersion();
        if (projectVersion == null) {
            projectVersion = inProjectModel.getParent().getVersion();
            final String strFeedback2 = String.format(
                    "As initial version was NULL I re-picked version from parent and is %s", projectVersion);
            LogExposureClass.LOGGER.debug(strFeedback2);
        }
        if (StringingClass.StringEvaluationSubClass.isStringOneVariable(projectVersion)) {
            projectVersion = LoaderClass.getProjectModelValueWithInterpolationIfNeeded(projectVersion);
            final String strFeedback3 = String.format("Final interpolated version is %s", projectVersion);
            LogExposureClass.LOGGER.debug(strFeedback3);
        }
        return projectVersion;
    }

    /**
     * Load POM for current project
     */
    public static void loadProjectModel() {
        prjModel = getProjectModelContent(pomFile);
        prjParentModel = getProjectModelContent(pomParentFile);
        final String localGroupId = prjModel.getGroupId() == null ?
                prjModel.getParent().getGroupId() :
                    prjModel.getGroupId();
        POM_MAP.put("groupId", localGroupId);
        LoaderClass.loadComponents();
        final String localVersion = getProjectVersion(getProjectModel());
        POM_MAP.put(ConfigurationClass.STR_VERSION, localVersion);
        POM_MAP.put("GroupIdArtifactIdVersion",
                String.format("\"%s:%s\":\"%s\"", localGroupId, prjModel.getArtifactId(), localVersion));
    }

    /**
     * set the Parent POM to work with
     */
    public static void setParentPomFile(final String inPomFile) {
        pomParentFile = inPomFile;
        final String strFeedback = String.format("Parent Project Object Model set %s", pomParentFile);
        LogExposureClass.LOGGER.debug(strFeedback);
    }

    /**
     * set the POM to work with
     */
    public static void setPomFile(final String inPomFile) {
        pomFile = inPomFile;
        if (inPomFile.startsWith("/tools-")
                && inPomFile.endsWith("-pom.xml")
                && !"/tools-pom.xml".equalsIgnoreCase(inPomFile)) {
            setParentPomFile("/tools-pom.xml");
        }
        loadProjectModel();
    }

    /**
     * Constructor
     */
    private ProjectClass() {
        // intentionally left blank
    }

    /**
     * POM file handling from various sources
     */
    private static final class ProjectObjectModelHandlingSubClass {

        private static Model getBufferedReaderIntoModel(final BufferedReader inBuffRead) {
            Model model = null;
            try {
                model = new MavenXpp3Reader().read(inBuffRead);
            } catch (IOException | XmlPullParserException eb) {
                LogExposureClass.exposeInputOutputException(Arrays.toString(eb.getStackTrace()));
            }
            return model;
        }

        private static Model getInputStreamIntoModel(final InputStream inStream) {
            Model model = null;
            try {
                model = new MavenXpp3Reader().read(inStream);
            } catch (IOException | XmlPullParserException ex) {
                LogExposureClass.exposeProjectModel(Arrays.toString(ex.getStackTrace()));
            }
            return model;
        }

        private static Model getDiskPom(final String inRemotePom) {
            Model model = null;
            try (BufferedReader bReader = Files.newBufferedReader(Path.of(inRemotePom), StandardCharsets.UTF_8)) {
                LogExposureClass.LOGGER.info("About to read {} file as POM content", inRemotePom);
                model = getBufferedReaderIntoModel(bReader);
                LogExposureClass.LOGGER.info("Just finished reading {} file as POM content", inRemotePom);
            } catch (IOException ex) {
                LogExposureClass.exposeInputOutputException(Arrays.toString(ex.getStackTrace()));
            }
            return model;
        }

        private static Model getJarPom(final String inRemotePom) {
            Model model = null;
            try (InputStream inputStream = ProjectClass.class.getResourceAsStream(inRemotePom)) {
                model = getInputStreamIntoModel(inputStream);
            } catch (IOException ex) {
                LogExposureClass.exposeInputOutputException(Arrays.toString(ex.getStackTrace()));
            }
            return model;
        }

        private static Model getRemotePom(final String inRemotePom) {
            Model model = null;
            try (InputStream inputStream = RequestClass.getRemoteFileContentAsInputStream(inRemotePom)) {
                model = getInputStreamIntoModel(inputStream);
            } catch (IOException ex) {
                LogExposureClass.exposeInputOutputException(Arrays.toString(ex.getStackTrace()));
            }
            return model;
        }

    }

}
