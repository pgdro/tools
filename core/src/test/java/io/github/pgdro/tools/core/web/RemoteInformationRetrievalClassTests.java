package io.github.pgdro.tools.core.web;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.pgdro.tools.core.StringingClass;
import java.util.Properties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Testing for RemoteInformationRetrievalClass
 */
class RemoteInformationRetrievalClassTests {

    @Test
    @DisplayName("Testing if latest Maven package version is a String as a version pattern")
    void testGetLatestVersionFromMavenCentralRepository() {
        final String strPackage = "com.github.oshi:oshi-core-ffm";
        RemoteInformationRetrievalClass.setRelevantPackageName(strPackage);
        final Properties handled = RemoteInformationRetrievalClass
                .MavenSubClass
                .getLatestVersionStatisticsFromMavenCentralRepository(true);
        final boolean isVersion = StringingClass
                .StringEvaluationSubClass
                .isStringActuallyVersion(handled.getProperty("Latest Version"));
        assertAll("Testing if latest Maven package version is a String as a version pattern",
                () -> assertNotNull(handled, String.format("Latest Version should not be null... %s", handled)),
                () -> assertTrue(isVersion, String.format("Environment gathering logic should not be null... %s", handled))
        );
    }

    /**
     * Constructor
     */
    RemoteInformationRetrievalClassTests() {
        // intentionally blank
    }

}
