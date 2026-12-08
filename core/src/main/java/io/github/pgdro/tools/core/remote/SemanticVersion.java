/** Copyright 2026 Daniel-Gheorghe Popiniuc */
package io.github.pgdro.tools.core.remote;

import io.github.pgdro.tools.core.log.LogExposureClass;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Semantic version logic
 */
public final class SemanticVersion implements Comparable<SemanticVersion> {
    /** Constant for special values length */
    private static final int SPECIAL_LENGTH = 4;
    /** Constant for white-listed Releases special values */
    private static final Pattern WHITELIST_SPECIAL = Pattern.compile("^(Final|Release)$", Pattern.CASE_INSENSITIVE);
    /** Constant for comparison */
    private static final Comparator<SemanticVersion> COMPARATOR =
            Comparator.comparingInt(SemanticVersion::getMajor)
                    .thenComparingInt(SemanticVersion::getMinor)
                    .thenComparingInt(SemanticVersion::getPatch)
                    .thenComparing(SemanticVersion::getPreReleaseOrder);
    /** Variable for pre-release version */
    private final List<String> preRelease;
    /** Variable for pre-release version */
    private final VersionRecord versionParts;

    /** Record for ZoneInfo */
    /* default */ public record VersionRecord(
        int major,
        int minor,
        int patch,
        String special) {}

    /**
     * Constructor
     * @param inVersion input version
     * @param prerelease input pre-release
     */
    private SemanticVersion(VersionRecord inVersion, List<String> inPreRelease) {
        this.versionParts = inVersion;
        this.preRelease = List.copyOf(inPreRelease);
    }

    /**
     * Version parse
     * @param strVersion input version
     * @return SemanticVersion
     */
    public static SemanticVersion parse(final String strVersion) {
        if (strVersion == null || strVersion.isBlank()) {
            throw new IllegalArgumentException("Version must not be blank");
        }
        final String version = strVersion.strip();
        String core = version;
        List<String> localPreRelease = List.of();
        final int prereleaseIndex = version.indexOf('-');
        if (prereleaseIndex >= 0) {
            core = version.substring(0, prereleaseIndex);
            String prereleaseText = version.substring(prereleaseIndex + 1);
            final int buildIndex = prereleaseText.indexOf('+');
            if (buildIndex >= 0) {
                prereleaseText = prereleaseText.substring(0, buildIndex);
            }
            localPreRelease = List.of(prereleaseText.split("\\."));
        }
        final String[] parts = core.split("\\.");
        if (parts.length == SPECIAL_LENGTH) {
            final Matcher matcher = WHITELIST_SPECIAL.matcher(parts[3]);
            if (!matcher.matches()) {
                localPreRelease = List.of(parts[3]);
                parts[3] = "";
            }
        }
        final VersionRecord versParts = parseVersion(parts, strVersion);
        final String strFeedeback = String.format("Original version %s found which has been parsed to %s and %s",
                strVersion,
                versParts,
                localPreRelease);
        LogExposureClass.LOGGER.debug(strFeedeback);
        return new SemanticVersion(versParts, localPreRelease);
    }

    /**
     * Numeric parser
     * @param partVersion input partial version
     * @param original input original version
     * @return integer version
     */
    private static int parseNumeric(final String partVersion, final String strVersion) {
        if (!partVersion.matches("\\d+")) {
            throw new IllegalArgumentException(
                    "Invalid numeric version component in: " + strVersion
            );
        }
        return Integer.parseInt(partVersion);
    }

    /**
     * VersionRecord allocation logic
     * @param core input version w/o pre-Release
     * @param strVersion input version
     * @return version as VersionRecord
     */
    private static VersionRecord parseVersion(
            final String[] parts,
            final String strVersion) {
        VersionRecord versParts = new VersionRecord(0, 0, 0, "");
        switch (parts.length) {
                case 1:
                    versParts = new VersionRecord(parseNumeric(parts[0], strVersion), 0, 0, "");
                    break;
                case 2:
                    versParts = new VersionRecord(
                            parseNumeric(parts[0], strVersion),
                            parseNumeric(parts[1], strVersion),
                            0,
                            "");
                    break;
                case 3:
                    versParts = new VersionRecord(
                        parseNumeric(parts[0], strVersion),
                        parseNumeric(parts[1], strVersion),
                        parseNumeric(parts[2], strVersion),
                        "");
                    break;
                case 4:
                    versParts = new VersionRecord(
                        parseNumeric(parts[0], strVersion),
                        parseNumeric(parts[1], strVersion),
                        parseNumeric(parts[2], strVersion),
                        parts[3]);
                    break;
                default:
                    // intentionally blank
                    break;
        }
        return versParts;
    }

    private int getMajor() {
        return versionParts.major;
    }

    private int getMinor() {
        return versionParts.minor;
    }

    private int getPatch() {
        return versionParts.patch;
    }

    /**
     * Stable determination
     * @return boolean
     */
    public boolean isStable() {
        return preRelease.isEmpty();
    }

    @Override
    public int compareTo(SemanticVersion other) {
        return COMPARATOR.compare(this, other);
    }

    private int getPreReleaseOrder(SemanticVersion other) {
        if (preRelease.isEmpty() && other.preRelease.isEmpty()) {
            return 0;
        }
        // A release is greater than any pre-release.
        if (preRelease.isEmpty()) {
            return 1;
        }
        if (other.preRelease.isEmpty()) {
            return -1;
        }
        int limit = Math.min(preRelease.size(), other.preRelease.size());
        for (int i = 0; i < limit; i++) {
            int result = comparePrereleaseIdentifier(
                    preRelease.get(i),
                    other.preRelease.get(i)
            );
            if (result != 0) {
                return result;
            }
        }
        // More identifiers mean a later pre-release.
        return Integer.compare(preRelease.size(), other.preRelease.size());
    }

    private static int comparePrereleaseIdentifier(final String left, final String right) {
        final boolean leftNumeric = left.matches("\\d+");
        final boolean rightNumeric = right.matches("\\d+");
        if (leftNumeric && rightNumeric) {
            return Integer.compare(
                    Integer.parseUnsignedInt(left),
                    Integer.parseUnsignedInt(right)
            );
        }
        if (leftNumeric) {
            return -1; // Numeric identifiers precede alphanumeric identifiers.
        }
        if (rightNumeric) {
            return 1;
        }
        return left.compareTo(right);
    }

    @Override
    public boolean equals(Object object) {
        return object instanceof SemanticVersion other
                && compareTo(other) == 0;
    }

    @Override
    public int hashCode() {
        return 31 * versionParts.major + 31 * versionParts.minor + versionParts.patch;
    }

    @Override
    public String toString() {
        StringBuilder result = new StringBuilder()
                .append(versionParts.major)
                .append('.')
                .append(versionParts.minor)
                .append('.')
                .append(versionParts.patch);
        if (!versionParts.special.isEmpty()) {
            result.append('.').append(versionParts.special);
        }
        if (!preRelease.isEmpty()) {
            result.append('-').append(String.join(".", preRelease));
        }
        return result.toString();
    }
}
