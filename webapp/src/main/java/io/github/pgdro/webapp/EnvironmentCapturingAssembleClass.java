/** Copyright 2026 Daniel-Gheorghe Popiniuc */
package io.github.pgdro.webapp;

import io.github.pgdro.oshi.EnvironmentHardwareClass;
import io.github.pgdro.oshi.OshiUsageClass;
import io.github.pgdro.tools.core.BasicStructuresClass;
import io.github.pgdro.tools.core.ConfigurationClass;
import io.github.pgdro.tools.core.ShellingClass;
import io.github.pgdro.tools.core.StringingClass;
import io.github.pgdro.tools.core.log.LogExposureClass;
import io.github.pgdro.tools.core.project.ComponentsClass;
import oshi.util.PlatformEnum;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.jspecify.annotations.NonNull;

/**
 * Capturing current environment details
 */
public final class EnvironmentCapturingAssembleClass {
    /** Constant to expose instead of NULL values */
    /* default */ public static final String STR_INSTEAD_NULL = "---";

    /**
     * Constructor
     */
    private EnvironmentCapturingAssembleClass() {
        // intentionally left empty
    }

    /**
     * Environment details gathered
     * @return Map
     */
    private static Map<String, Object> gatherEnvironmentDetails() {
        final String strComputer = getComputerName(STR_INSTEAD_NULL);
        final String username = getUserName(STR_INSTEAD_NULL);
        final String userAccount = ShellingClass.getCurrentUserAccount();
        return Map.of(
                "Computer", strComputer,
                "Country", System.getProperty("user.country", STR_INSTEAD_NULL),
                "Country.Format", System.getProperty("user.country.format", STR_INSTEAD_NULL),
                "Language", System.getProperty("user.language", STR_INSTEAD_NULL),
                "Language.Format", System.getProperty("user.language.format", STR_INSTEAD_NULL),
                "Home", System.getProperty("user.home", STR_INSTEAD_NULL).replace("\\", "\\\\"),
                ConfigurationClass.STR_NAME, System.getProperty("user.name", STR_INSTEAD_NULL),
                "Timezone", System.getProperty("user.timezone", STR_INSTEAD_NULL),
                "Username", username,
                "User Account", userAccount);
    }

    /**
     * Hardware details gathered
     * @return Map
     */
    private static Map<String, Object> gatherHardwareDetails() {
        return Map.of(
                "CPU", BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(
                        EnvironmentHardwareClass.getDetailsAboutCentralProcessorUnit()),
                "GPU", BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(
                        EnvironmentHardwareClass.getDetailsAboutGraphicCards()),
                "Mainboard", BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(
                        EnvironmentHardwareClass.MotherboardAndSystemSubClass.getDetailsAboutMainboard()),
                "Monitor", BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(
                        EnvironmentHardwareClass.getDetailsAboutMonitor()),
                "Network Interface", BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(
                        EnvironmentHardwareClass.getDetailsAboutNetworkInterfaces()),
                "RAM", BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(
                        EnvironmentHardwareClass.getDetailsAboutRandomAccessMemory()));
    }

    /**
     * Environment details gathered
     * @return Map
     */
    private static Map<String, Object> gatherJavaDetails() {
        return Map.of(
                "Runtime Name", System.getProperty("java.runtime.name", STR_INSTEAD_NULL),
                "Runtime Version", System.getProperty("java.runtime.version", STR_INSTEAD_NULL),
                ConfigurationClass.STR_VENDOR, System.getProperty("java.vendor", STR_INSTEAD_NULL),
                "Vendor Version", System.getProperty("java.vendor.version", STR_INSTEAD_NULL),
                ConfigurationClass.STR_VERSION, System.getProperty("java.version", STR_INSTEAD_NULL),
                "Version Date", System.getProperty("java.version.date", STR_INSTEAD_NULL),
                "VM Name", System.getProperty("java.vm.name", STR_INSTEAD_NULL),
                "VM Version", System.getProperty("java.vm.version", STR_INSTEAD_NULL),
                "VM Specification Name", System.getProperty("java.vm.specification.name", STR_INSTEAD_NULL),
                "VM Specification Vendor",
                    System.getProperty("java.vm.specification.vendor", STR_INSTEAD_NULL));
    }

    /**
     * Software details gathered
     * @return Map
     */
    private static Map<String, Object> gatherSoftwareDetails() {
        return Map.of(
                "Java", BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(gatherJavaDetails()),
                "OS", BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(getDetailsAboutOperatingSystem()),
                "Network", BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(
                        EnvironmentHardwareClass.getDetailsAboutNetwork()),
                "Storage", BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(
                        OshiUsageClass.getDetailsAboutAvailableStoragePartitions()));
    }

    /**
     * Capturing computer name
     * @param strInsteadOfNull alternative text if not found
     * @return String with computer name
     */
    public static String getComputerName(final String strInsteadOfNull) {
        String strComputer = System.getenv("COMPUTERNAME");
        if (strComputer == null) {
            strComputer = System.getenv("HOSTNAME");
        }
        if (strComputer == null) {
            strComputer = strInsteadOfNull;
        }
        return strComputer;
    }

    /**
     * Operating System details gathered
     * @return Map
     */
    public static @NonNull Map<String, Object> getDetailsAboutOperatingSystem() {
        final Properties versionProps = OshiUsageClass.SoftwareSubClass.getOshiVersionInfoIntoProperties();
        return Map.of(
                "Architecture", System.getProperty("os.arch", EnvironmentCapturingAssembleClass.STR_INSTEAD_NULL),
                "Build", versionProps.getProperty("Build"),
                "Code", versionProps.getProperty("Code"),
                "Family", OshiUsageClass.SoftwareSubClass.getOshiFamily(),
                ConfigurationClass.STR_MANUFACTURER, OshiUsageClass.SoftwareSubClass.getOshiManufacturer(),
                ConfigurationClass.STR_NAME, System.getProperty("os.name",
                        EnvironmentCapturingAssembleClass.STR_INSTEAD_NULL),
                "Platform", PlatformEnum.getCurrentPlatform().toString(),
                ConfigurationClass.STR_VERSION, versionProps.getProperty(ConfigurationClass.STR_VERSION));
    }

    /**
     * Capturing user name
     * @param strInsteadOfNull alternative text if not found
     * @return String with user name
     */
    private static String getUserName(final String strInsteadOfNull) {
        String username = System.getenv("USERNAME");
        if (username == null) {
            username = System.getProperty("user.name", strInsteadOfNull);
        }
        return username;
    }

    /**
     * Capturing current Environment details
     *
     * @return String
     */
    public static @NonNull String packageCurrentEnvironmentDetailsIntoJson() {
        final StringBuilder strJsonString = new StringBuilder(1000);
        final String strFeedback = "Capturing information...";
        LogExposureClass.LOGGER.info(strFeedback);
        final String strHardware
                = BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(gatherHardwareDetails());
        strJsonString.append("{\"Hardware\":").append(strHardware);
        final String strFeedbackH = "I just captured Hardware information...";
        LogExposureClass.LOGGER.debug(strFeedbackH);
        final String strSoftware
                = BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(gatherSoftwareDetails());
        strJsonString.append(",\"Software\":").append(strSoftware);
        final String strFeedbackS = "I just captured Software information...";
        LogExposureClass.LOGGER.debug(strFeedbackS);
        final String strAppDetails = ComponentsClass.ApplicationSubClass.getApplicationDetails();
        strJsonString.append(',').append(strAppDetails);
        final String strEnvironment
                = BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(gatherEnvironmentDetails());
        final String strFeedbackEnv = "I just captured Environment information...";
        LogExposureClass.LOGGER.debug(strFeedbackEnv);
        strJsonString.append(",\"Environment\":").append(strEnvironment).append('}');
        return StringingClass
                .StringCleaningSubClass
                .ensureEscapingOnEndOfLineAndTabs(strJsonString.toString());
    }

    /**
     * Capturing current Environment details
     *
     * @return String
     */
    public static @NonNull List<Properties> packageCurrentEnvironmentDetailsIntoListOfProperties() {
        final List<Properties> resultReleases = new ArrayList<>();
        resultReleases.addAll(BasicStructuresClass.ListAndMapSubClass.convertMapOfStringsIntoListOfProperties(
                "Environment", gatherEnvironmentDetails()));
        resultReleases.addAll(BasicStructuresClass.ListAndMapSubClass.convertMapOfStringsIntoListOfProperties(
                "Hardware - CPU", EnvironmentHardwareClass.getDetailsAboutCentralProcessorUnit()));
        resultReleases.addAll(BasicStructuresClass.ListAndMapSubClass.convertMapOfStringsIntoListOfProperties(
                "Hardware - GPU", EnvironmentHardwareClass.getDetailsAboutGraphicCards()));
        resultReleases.addAll(BasicStructuresClass.ListAndMapSubClass.convertMapOfStringsIntoListOfProperties(
                "Hardware - Mainboard",
                EnvironmentHardwareClass.MotherboardAndSystemSubClass.getDetailsAboutMainboard()));
        resultReleases.addAll(BasicStructuresClass.ListAndMapSubClass.convertMapOfStringsIntoListOfProperties(
                "Hardware - Monitors", EnvironmentHardwareClass.getDetailsAboutMonitor()));
        resultReleases.addAll(BasicStructuresClass.ListAndMapSubClass.convertMapOfStringsIntoListOfProperties(
                "Hardware - Network Interfaces",
                EnvironmentHardwareClass.getDetailsAboutNetworkInterfaces()));
        resultReleases.addAll(BasicStructuresClass.ListAndMapSubClass.convertMapOfStringsIntoListOfProperties(
                "Hardware - RAM", EnvironmentHardwareClass.getDetailsAboutRandomAccessMemory()));
        resultReleases.addAll(BasicStructuresClass.ListAndMapSubClass.convertMapOfStringsIntoListOfProperties(
                "Software - Java", gatherJavaDetails()));
        resultReleases.addAll(BasicStructuresClass.ListAndMapSubClass.convertMapOfStringsIntoListOfProperties(
                "Software - OS", getDetailsAboutOperatingSystem()));
        resultReleases.addAll(BasicStructuresClass.ListAndMapSubClass.convertMapOfStringsIntoListOfProperties(
                "Software - Network", EnvironmentHardwareClass.getDetailsAboutNetwork()));
        resultReleases.addAll(BasicStructuresClass.ListAndMapSubClass.convertMapOfStringsIntoListOfProperties(
                "Software - Storage", OshiUsageClass.getDetailsAboutAvailableStoragePartitions()));
        resultReleases.addAll(BasicStructuresClass.ListAndMapSubClass.convertMapOfStringsIntoListOfProperties(
                "Application", ComponentsClass.ApplicationSubClass.getApplicationDetailsIntoMap()));
        return resultReleases;
    }

}
