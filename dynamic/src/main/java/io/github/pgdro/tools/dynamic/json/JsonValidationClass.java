package io.github.pgdro.tools.dynamic.json;

import com.networknt.schema.OutputFormat;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.dialect.Dialects;
import com.networknt.schema.output.OutputUnit;
import io.github.pgdro.tools.core.file.FileOperationsClass;
import io.github.pgdro.tools.core.log.LogExposureClass;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Arrays;
import tools.jackson.databind.JsonNode;

/**
 * JSON validation logic
 */
public final class JsonValidationClass {

    /**
     * Constructor
     */
    private JsonValidationClass() {
        // intentionally left blank
    }

    /**
     * Validate JSON file against embeded JSON schema
     * @param fileSchema input embeded JSON validation schema
     * @param inJsonNode input JSON node to be validated
     */
    public static void validateJsonNodeAgainstEmbededJsonValidationSchema(
            final String fileSchema,
            final JsonNode inJsonNode) {
        try(InputStream schemaStream = JsonOperationsClass.class.getResourceAsStream(fileSchema)) {
            // Load the JSON Schema
            final SchemaRegistry schemaRegistry = SchemaRegistry.withDialect(Dialects.getDraft202012());
            final Schema schema = schemaRegistry.getSchema(schemaStream);
            // Validate
            final OutputUnit outputUnit = schema.validate(
                    inJsonNode,
                    OutputFormat.HIERARCHICAL,
                    executionContext -> executionContext.executionConfig(executionConfig
                            -> executionConfig.annotationCollectionEnabled(true)
                                .annotationCollectionFilter(_ -> true)
                                .formatAssertionsEnabled(true)));
            if (!outputUnit.isValid()) {
                final String strFeedback = String.format(
                        "Errors on data validation on the file %s using %s schema were encountered... %s",
                        inJsonNode,
                        fileSchema,
                        outputUnit);
                LogExposureClass.LOGGER.debug(strFeedback);
                throw new IllegalArgumentException(strFeedback);
            }
        } catch (IOException ei) {
            final Path ptPrjProps = Path.of(fileSchema);
            final String strFeedback = String.format(FileOperationsClass.FILE_FIND_ERR,
                    ptPrjProps.getParent(),
                    ptPrjProps.getFileName());
            LogExposureClass.exposeInputOutputException(strFeedback, Arrays.toString(ei.getStackTrace()));
        }
    }

}
