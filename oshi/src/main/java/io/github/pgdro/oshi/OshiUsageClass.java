/** Copyright 2026 Daniel-Gheorghe Popiniuc */
package io.github.pgdro.oshi;

import io.github.pgdro.tools.core.BasicStructuresClass;
import io.github.pgdro.tools.core.ConfigurationClass;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import org.jspecify.annotations.NonNull;
import oshi.ffm.SystemInfo;
import oshi.hardware.Baseboard;
import oshi.hardware.CentralProcessor;
import oshi.hardware.ComputerSystem;
import oshi.hardware.Display;
import oshi.hardware.DisplayInfo;
import oshi.hardware.Firmware;
import oshi.hardware.GlobalMemory;
import oshi.hardware.GraphicsCard;
import oshi.hardware.HardwareAbstractionLayer;
import oshi.hardware.NetworkIF;
import oshi.hardware.VirtualMemory;
import oshi.software.os.FileSystem;
import oshi.software.os.NetworkParams;
import oshi.software.os.OSFileStore;
import oshi.software.os.OperatingSystem;
import oshi.util.FormatUtil;

/**
 * Initiating OSHI package.
 */
public final class OshiUsageClass {
    /** Hardware info */
    public static final SystemInfo SYSTEM_INFO = new SystemInfo();
    /** Map with predefined network physical types */
    private static final Map<Integer, String> MEDIUM_TYPES;

    /**
     * Constructor empty
     */
    private OshiUsageClass() {
        // no init required
    }

    static {
        // Initialize the concurrent map
        final Map<Integer, String> tempMap = new ConcurrentHashMap<>();
        tempMap.put(0, "Unspecified (e.g., satellite feed)");
        tempMap.put(1, "Wireless LAN (802.11)");
        tempMap.put(2, "Cable Modem (DOCSIS)");
        tempMap.put(3, "Phone Line (HomePNA)");
        tempMap.put(4, "Power Line (data over electrical wiring)");
        tempMap.put(5, "DSL (ADSL, G.Lite)");
        tempMap.put(6, "Fibre Channel (high-speed storage interconnect)");
        tempMap.put(7, "IEEE 1394 (FireWire)");
        tempMap.put(8, "Wireless WAN (CDMA, GPRS)");
        tempMap.put(9, "Native 802.11 (modern Wi-Fi interface)");
        tempMap.put(10, "Bluetooth (short-range wireless)");
        tempMap.put(11, "InfiniBand (high-speed interconnect)");
        tempMap.put(12, "Ultra Wideband (UWB)");
        tempMap.put(13, "Ethernet (802.3)");
        // Make the map unmodifiable
        MEDIUM_TYPES = Collections.unmodifiableMap(tempMap);
    }

    /**
     * List with all partitions
     *
     * @return Map
     */
    public static @NonNull Map<String, Object> getDetailsAboutAvailableStoragePartitions() {
        final Map<String, Object> arrayAttributes = new ConcurrentHashMap<>();
        final FileSystem osFileSystem = SoftwareSubClass.getOshiFileSystem();
        final List<OSFileStore> osFileStores = osFileSystem.getFileStores();
        for (final OSFileStore fileStore : osFileStores) {
            final String strIdentifier = "Partition UUID#" + fileStore.getUUID() + " ";
            arrayAttributes.putAll(Map.of(
                    strIdentifier + ConfigurationClass.STR_DESCRIPTION, fileStore.getDescription(),
                    strIdentifier + ConfigurationClass.STR_LABEL, fileStore.getLabel(),
                    strIdentifier + "Logical Volume", fileStore.getLogicalVolume(),
                    strIdentifier + "Mount", fileStore.getMount().replace("\\", "\\\\"),
                    strIdentifier + ConfigurationClass.STR_NAME, fileStore.getName(),
                    strIdentifier + "Options", fileStore.getOptions(),
                    strIdentifier + "Total Space", FormatUtil.formatBytes(fileStore.getTotalSpace()),
                    strIdentifier + "Type", fileStore.getType(),
                    strIdentifier + "Usable Space", FormatUtil.formatBytes(fileStore.getUsableSpace())));
        }
        return arrayAttributes;
    }

    /**
     * Sensors Information
     * @param intPhysMedType number for NDIS Physical Medium Type
     * @return String
     */
    public static @NonNull String getNetworkPhysicalMediumType(final int intPhysMedType) {
        return BasicStructuresClass.ListAndMapSubClass.getMapIntoJsonString(
                Map.of("Numeric", intPhysMedType,
                        ConfigurationClass.STR_NAME,
                        MEDIUM_TYPES.getOrDefault(intPhysMedType, "Unknown"))
        );
    }

    /**
     * Hardware methods
     */
    public static final class HardwareSubClass {

        /**
         * Hardware info
         */
        private static @NonNull HardwareAbstractionLayer getOshiHardware() {
            return SYSTEM_INFO.getHardware();
        }

        /**
         * Computer System info
         * @return ComputerSystem
         */
        public static @NonNull ComputerSystem getOshiComputerSystem() {
            return getOshiHardware().getComputerSystem();
        }

        /**
         * Computer System Firmware
         * @return Firmware
         */
        public static @NonNull Firmware getOshiFirmware() {
            return getOshiComputerSystem().getFirmware();
        }

        /**
         * get Video card attributes
         * @return List of GraphicsCard
         */
        public static @NonNull List<GraphicsCard> getOshiGraphicsCards() {
            return getOshiHardware().getGraphicsCards();
        }

        /**
         * Computer System Motherboard
         * @return Baseboard
         */
        public static @NonNull Baseboard getOshiMotherboard() {
            return getOshiComputerSystem().getBaseboard();
        }

        /**
         * get RAM attributes
         * @return GlobalMemory
         */
        public static @NonNull GlobalMemory getOshiMemory() {
            return getOshiHardware().getMemory();
        }

        /**
         * get Video card attributes
         * @return List of Display
         */
        public static @NonNull List<Display> getOshiMonitor() {
            return getOshiHardware().getDisplays();
        }

        /**
         * get DisplayInfo for a given Display
         * @param crtDisplay input Display
         * @return DisplayInfo
         */
        public static @NonNull DisplayInfo getDisplayInfo(final @NonNull Display crtDisplay) {
            return crtDisplay.getDisplayInfo();
        }

        /**
         * get Network attributes
         * @return List of NetworkIF
         */
        public static @NonNull List<NetworkIF> getOshiNetworkInterfaces() {
            return getOshiHardware().getNetworkIFs();
        }

        /**
         * get CPU attributes
         * @return CentralProcessor
         */
        public static @NonNull CentralProcessor getOshiProcessor() {
            return getOshiHardware().getProcessor();
        }

        /**
         * get CPU identifier
         * @return CentralProcessor
         */
        public static CentralProcessor.@NonNull ProcessorIdentifier getOshiProcessorIdentifier() {
            return getOshiProcessor().getProcessorIdentifier();
        }

        /**
         * get Virtual Memory
         * @return VirtualMemory
         */
        public static @NonNull VirtualMemory getOshiVirtualMemory() {
            return getOshiMemory().getVirtualMemory();
        }

        /**
         * Constructor
         */
        private HardwareSubClass() {
            // intentionally left blank
        }

    }

    /**
     * Software methods
     */
    public static final class SoftwareSubClass {

        /**
         * Software info
         */
        private static @NonNull OperatingSystem getOshiSoftware() {
            return SYSTEM_INFO.getOperatingSystem();
        }

        /**
         * get OS Family
         * @return OperatingSystem Family
         */
        public static @NonNull String getOshiFamily() {
            return getOshiSoftware().getFamily();
        }

        /**
         * get File System attributes
         * @return FileSystem
         */
        public static @NonNull FileSystem getOshiFileSystem() {
            return getOshiSoftware().getFileSystem();
        }

        /**
         * get OS Manufacturer
         * @return OperatingSystem Manufacturer
         */
        public static @NonNull String getOshiManufacturer() {
            return getOshiSoftware().getManufacturer();
        }

        /**
         * get NetworkParameters
         * @return Network parameters
         */
        public static @NonNull NetworkParams getOshiNetworkParameters() {
            return getOshiSoftware().getNetworkParams();
        }

        /**
         * get Version information
         * @return OperatingSystem.OSVersionInfo
         */
        private static OperatingSystem.@NonNull OSVersionInfo getOshiVersionInfo() {
            return getOshiSoftware().getVersionInfo();
        }

        /**
         * Operating System version details into Properties
         * @return Properties
         */
        public static Properties getOshiVersionInfoIntoProperties() {
            final OperatingSystem.OSVersionInfo version = getOshiVersionInfo();
            final Properties outProperties = new Properties();
            outProperties.put("Build", version.getBuildNumber() == null ? "" : version.getBuildNumber());
            outProperties.put("Code", version.getCodeName() == null ? "" : version.getCodeName());
            outProperties.put(ConfigurationClass.STR_VERSION, version.getVersion() == null ? "" : version.getVersion());
            return outProperties;
        }

        /**
         * Constructor
         */
        private SoftwareSubClass() {
            // intentionally left blank
        }

    }

}
