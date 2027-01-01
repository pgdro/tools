package io.github.pgdro.oshi;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.github.pgdro.tools.core.project.ProjectClass;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;


/**
 * Testing for EnvironmentCapturingAssembleClass
 */
class EnvironmentHardwareClassTests {

    @Test
    @DisplayName("Simple test to check if CPU details gathering results returns a non-null value")
    void testDetailsAboutCentralProcessorUnit() {
        ProjectClass.setPomFile("/tools-oshi-pom.xml");
        final Map<String, Object> handled = EnvironmentHardwareClass.getDetailsAboutCentralProcessorUnit();
        assertNotNull(handled, String.format("Map produced by environment gathering logic seem to be NULL... %s", handled));
    }

    @Test
    @DisplayName("Check if RAM details gathering results is not null")
    void testDetailsAboutRandomAccessMemory() {
        ProjectClass.setPomFile("/tools-oshi-pom.xml");
        final Map<String, Object> handled = EnvironmentHardwareClass.getDetailsAboutRandomAccessMemory();
        assertNotNull(handled, String.format("Environment gathering logic should not be null... %s", handled));
    }

    /**
     * Constructor
     */
    EnvironmentHardwareClassTests() {
        // intentionally blank
    }

}
