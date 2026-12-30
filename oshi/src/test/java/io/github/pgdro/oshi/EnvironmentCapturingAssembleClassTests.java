package io.github.pgdro.oshi;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.github.pgdro.tools.core.project.ProjectClass;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;


/**
 * Testing for EnvironmentCapturingAssembleClass
 */
class EnvironmentCapturingAssembleClassTests {

    @Test
    @DisplayName("Simple test to check if environment details gathering results returns a valid JSON")
    void testPackageCurrentEnvironmentDetailsIntoJson() {
        ProjectClass.setPomFile("/tools-oshi-pom.xml");
        final String handled = EnvironmentCapturingAssembleClass.packageCurrentEnvironmentDetailsIntoJson();
        assertNotNull(handled, String.format("JSON produced by environment gathering logic seem to be NULL... %s", handled));
    }

    @Test
    @DisplayName("Check if environment details gathering results is not null")
    void testPackageCurrentEnvironmentDetailsIntoListOfProperties() {
        ProjectClass.setPomFile("/tools-oshi-pom.xml");
        final List<Properties> handled = EnvironmentCapturingAssembleClass.packageCurrentEnvironmentDetailsIntoListOfProperties();
        assertNotNull(handled, String.format("Environment gathering logic should not be null... %s", handled));
    }

    /**
     * Constructor
     */
    EnvironmentCapturingAssembleClassTests() {
        // intentionally blank
    }

}
