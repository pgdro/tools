/** Copyright 2026 Daniel-Gheorghe Popiniuc */
package io.github.pgdro.tools.core.remote;

import io.github.pgdro.tools.core.log.LogExposureClass;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.jspecify.annotations.NonNull;
import org.w3c.dom.Document;
import org.xml.sax.SAXException;

/**
 * Secured XML parser logic
 */
public final class SecureXmlParserClass {

    /**
     * Constructor
     */
    private SecureXmlParserClass() {
        // intentionally blank
    }

    /**
     * get Document from inStream
     * @param inStream Input Stream
     * @return Document
     */
    public static Document getDocumentFromInputStream(final InputStream inStream) {
        Document doc = null;
        final DocumentBuilderFactory docBuilderFactory = DocumentBuilderFactory.newInstance();
        try {
            docBuilderFactory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",
                    true);
            docBuilderFactory.setFeature("http://xml.org/sax/features/external-general-entities",
                    false);
            docBuilderFactory.setFeature("http://xml.org/sax/features/external-parameter-entities",
                    false);
            docBuilderFactory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd",
                    false);
            docBuilderFactory.setExpandEntityReferences(false);
            // and these as well, per Timothy Morgan's 2014
            // paper: "XML Schema, DTD, and Entity Attacks"
            docBuilderFactory.setXIncludeAware(false);
            doc = parseDocumentFromInputStream(inStream, docBuilderFactory);
        } catch (ParserConfigurationException e) {
            final String strFeedback = "ParserConfigurationException while "
                    + "attempting to read remote XML from an URL as "
                    + Arrays.toString(e.getStackTrace());
            LogExposureClass.LOGGER.error(strFeedback);
        }
        return doc;
    }

    /**
     * parse Doc from Input Stream
     * @param inStream Input Stream
     * @param docBuilderFactory DocumentBuilderFactory
     * @return Document
     */
    private static Document parseDocumentFromInputStream(
            final InputStream inStream,
            final @NonNull DocumentBuilderFactory docBuilderFactory) {
        Document doc = null;
        try {
            final DocumentBuilder docBuilder = docBuilderFactory.newDocumentBuilder();
            doc = docBuilder.parse(inStream);
        } catch (ParserConfigurationException e) {
            final String strFeedback = "ParserConfigurationException thrown "
                    + "while attempting to read remote XML from an URL... "
                    + Arrays.toString(e.getStackTrace());
            LogExposureClass.LOGGER.error(strFeedback);
        } catch (SAXException e) {
            final String strFeedback = "SAXException thrown... DOCTYPE was passed into the XML document... "
                    + Arrays.toString(e.getStackTrace());
            LogExposureClass.LOGGER.error(strFeedback);
        } catch (IOException e) {
            final String strFeedback = "IOException occurred, XXE may still be possible... "
                    + Arrays.toString(e.getStackTrace());
            LogExposureClass.LOGGER.error(strFeedback);
        }
        return doc;
    }

}
