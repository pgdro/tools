/** Copyright 2026 Daniel-Gheorghe Popiniuc */
package io.github.pgdro.tools.core.remote;

import io.github.pgdro.tools.core.ConfigurationClass;
import io.github.pgdro.tools.core.RegularExpressionsClass;
import io.github.pgdro.tools.core.StringingClass;
import io.github.pgdro.tools.core.log.LogExposureClass;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Properties;
import org.jspecify.annotations.NonNull;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * XML management
 */
public final class MavenCentralInformationRetrievalClass {
    /** Constant for default Maven Central checksum algorithms */
    private static final String DEFAULT_ALGO = "SHA-256";
    /** Constant for known Maven Central checksum algorithms */
    private static final List<String> KNOWN_ALGOS = List.of("MD5", "SHA-1", DEFAULT_ALGO, "SHA-512");
    /** Variable for Maven package checksum algorithm */
    /* default */ private static String chkSumAlgorithm = DEFAULT_ALGO;
    /** Variable for Maven package in scope */
    private static String strPackageName;
    /** Variable for Maven package Last-Modified-UTC value for maven-metadata.xml */
    private static String strPkLastModifUtc;
    /** Variable for Maven package root URL */
    private static URL urlPackageRoot;
    /** Variable for Maven packaging in scope */
    /* default */ private static String strPackagingValue = "jar";

    // Private constructor to prevent instantiation
    private MavenCentralInformationRetrievalClass() {
        // intentionally blank
    }

    /**
     * Setter for chkSumAlgorithm
     * @param inChkSumAlgo input Maven package checksum algorithm
     */
    public static void setRelevantPackageChecksumAlgorithm(final String inChkSumAlgo) {
        if (KNOWN_ALGOS.contains(inChkSumAlgo)) {
            chkSumAlgorithm = inChkSumAlgo;
        } else {
            chkSumAlgorithm = DEFAULT_ALGO;
        }
    }

    /**
     * Setter for relevantPackage
     * @param inPackage input Maven package
     */
    public static void setRelevantPackageName(@NonNull final String inPackage) {
        if (!StringingClass.StringEvaluationSubClass.isStringActuallyMavenPackage(inPackage)) {
            final String strFeedback = "Given String is not a Maven package...";
            LogExposureClass.LOGGER.error(strFeedback);
            throw new IllegalStateException(strFeedback);
        }
        strPackageName = inPackage;
        urlPackageRoot = buildMavenCentralRepositoryUniformResourceLocatorFromPackage();
        final String strFeedback1 = urlPackageRoot.toString();
        LogExposureClass.LOGGER.debug(strFeedback1);
        final Properties urlAttributes = RequestClass
                .requestHttpFile(urlPackageRoot.toString(), "AttributesFromHeader");
        final String strFeedback2 = urlAttributes.toString();
        LogExposureClass.LOGGER.debug(strFeedback2);
        strPkLastModifUtc = urlAttributes.getProperty("Last-Modified-UTC");
    }

    /**
     * Setter for relevantPackaging
     * @param inPackaging input Maven packaging
     */
    public static void setRelevantPackagingValue(@NonNull final String inPackaging) {
        if (!StringingClass.StringEvaluationSubClass.isStringActuallyMavenPackaging(inPackaging)) {
            final String strFeedback = "Given String is not a Maven packaging...";
            LogExposureClass.LOGGER.error(strFeedback);
            throw new IllegalStateException(strFeedback);
        }
        strPackagingValue = inPackaging;
    }

    /**
     * building Central Maven Repository as URL
     * @return URL to Central Maven Repository
     */
    private static URL buildMavenCentralRepositoryUniformResourceLocatorFromPackage() {
        final String strWebSite = RegularExpressionsClass
                .buildCentralMavenRepositoryUniformResourceLocator(strPackageName)
                + "maven-metadata.xml";
        final String strFeedback = String.format(
                "Uniform Resource Locator from Central Maven Repository for %s package is: %s",
                strPackageName,
                strWebSite);
        LogExposureClass.LOGGER.debug(strFeedback);
        return RequestClass.buildUniformResourceLocatorFromString(strWebSite);
    }

    /**
     * from Version treatement with Semantic Version logic
     * @param versions input version
     * @return Optional version
     */
    private static Optional<SemanticVersion> fromVersion(final List<String> versions) {
        return versions
                .stream()
                .map(version -> SemanticVersion.parse(version))
                .filter(SemanticVersion::isStable)
                .max(Comparator.naturalOrder());
    }

    /**
     * get latest version statistics of a Maven Package
     * @return String as version
     */
    public static Properties getLatestVersionStatisticsFromMavenCentralRepository(final boolean onlyStableVers) {
        final Properties packageProperties = new Properties();
        final String[] packageParts = strPackageName.split(":");
        packageProperties.setProperty("groupId", packageParts[0]);
        packageProperties.setProperty("artifactId", packageParts[1]);
        final String latestVersion = getVersionFromMavenCentralRepository(onlyStableVers);
        packageProperties.setProperty("Latest Version", latestVersion);
        final String strWebSite = RegularExpressionsClass
                .buildCentralMavenRepositoryUniformResourceLocator(strPackageName);
        final String strRemoteFileUrl = strWebSite + latestVersion
                + "/" + packageParts[1] + "-" + latestVersion + "." + strPackagingValue;
        final String strChecksumUrl = strRemoteFileUrl + "." + chkSumAlgorithm.replace("-", "").toLowerCase(Locale.US);
        final String checksumValue = RequestClass
                .requestHttpFile(strChecksumUrl, ConfigurationClass.STR_CONTENT)
                .getOrDefault(ConfigurationClass.STR_CONTENT, strChecksumUrl
                        + " is " + ConfigurationClass.STR_MISSING)
                .toString()
                .trim()
                .toLowerCase(Locale.ENGLISH);
        packageProperties.setProperty("Checksum Algorythm", DEFAULT_ALGO);
        packageProperties.setProperty("Checksum Value", checksumValue);
        final Properties urlAttributes = RequestClass
                .requestHttpFile(strRemoteFileUrl, "AttributesFromHeader");
        packageProperties.putAll(urlAttributes);
        LogExposureClass.LOGGER.debug("Package properties are: {}", packageProperties);
        return packageProperties;
    }

    /**
     * Getter for strPkLastModifUtc
     * @return String
     */
    public static String getMavenMetadataXmlLastModifiedUtcAttributeValue() {
        return strPkLastModifUtc;
    }

    /**
     * get latest version if a Maven Package
     * @param onlyStable true if only stables are released
     * @return String as version
     */
    private static String getVersionFromMavenCentralRepository(final boolean onlyStable) {
        String strFoundVersion = "";
        assert urlPackageRoot != null;
        try (InputStream inStream = urlPackageRoot.openStream()) {
            final Document doc = SecureXmlParserClass.getDocumentFromInputStream(inStream);
            if (doc != null) {
                if (onlyStable) {
                    strFoundVersion = getVersionLatest(doc);
                } else {
                    strFoundVersion = getVersionStable(doc);
                }
            }
        } catch (IOException e) {
            final String strFeedback = "IO Exception while attempting to read remote XML from an URL as "
                    + Arrays.toString(e.getStackTrace());
            LogExposureClass.LOGGER.error(strFeedback);
        }
        return strFoundVersion;
    }

    /**
     * get Latest Version
     * @param inDoc input Document (usually maven-metadata.xml)
     * @return version value
     */
    private static String getVersionLatest(final Document inDoc) {
        final Node latest = inDoc.getElementsByTagName("latest").item(0);
        final Node release = inDoc.getElementsByTagName("release").item(0);
        String strFoundVersion = latest != null ? latest.getTextContent() : "";
        if (strFoundVersion.isBlank()) {
            strFoundVersion = release != null ? release.getTextContent() : "";
        }
        return strFoundVersion;
    }

    /**
     * get Stable Version
     * @param inDoc input Document (usually maven-metadata.xml)
     * @return version value
     */
    private static String getVersionStable(final Document inDoc) {
        final NodeList versionNodes = inDoc.getElementsByTagName("version");
        final List<String> versions = new java.util.ArrayList<>();
        for (int iCounter = 0; iCounter < versionNodes.getLength(); iCounter++) {
            final String crtVersion = versionNodes.item(iCounter).getTextContent().trim();
            final String strFeedback = String.format("Single version found: %s", crtVersion);
            LogExposureClass.LOGGER.debug(strFeedback);
            versions.add(crtVersion);
        }
        final String latestStableVersion = fromVersion(versions).toString().replaceAll("(Optional\\[|\\])", "");
        final String strFeedbackFinal = String.format("Final version found is %s", latestStableVersion);
        LogExposureClass.LOGGER.debug(strFeedbackFinal);
        return latestStableVersion;
    }

}
