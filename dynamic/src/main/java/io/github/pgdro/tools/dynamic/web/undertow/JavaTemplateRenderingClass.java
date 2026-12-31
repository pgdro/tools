package io.github.pgdro.tools.dynamic.web.undertow;

import gg.jte.Content;
import gg.jte.TemplateEngine;
import gg.jte.output.Utf8ByteOutput;
import io.github.pgdro.tools.core.time.TimingClass;
import io.github.pgdro.tools.core.web.HtmlClass;
import io.undertow.io.Sender;
import io.undertow.server.HttpServerExchange;
import io.undertow.util.HeaderMap;
import io.undertow.util.Headers;
import java.nio.ByteBuffer;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.jspecify.annotations.NonNull;

/**
 * Template management
 */
public final class JavaTemplateRenderingClass {
    /** Content Disposition for HTML content */
    private static final String DFLT_CTNT_DISP = "inline";
    /** Content Type for HTML content */
    private static final String DFLT_CTNT_TYP = "text/html";
    /** Content Disposition value variable */
    /* default */ private static String contentDispositn = DFLT_CTNT_DISP;
    /** Content Type value variable */
    /* default */ private static String contentTypeValue = DFLT_CTNT_TYP;
    /** server exchange variable */
    private static HttpServerExchange exchange;
    /** output handler variable */
    private static Utf8ByteOutput output;
    /** page parameters variable */
    private static final Map<String, Object> TEMPLATE_PARAMS = new ConcurrentHashMap<>();

    /** Record for Parameters */
    /* default */ public record ParametersRecord(
            String headerTags,
            String pageId,
            String port,
            String title,
            String menu,
            String context,
            String body) {}

    // Private constructor to prevent instantiation
    private JavaTemplateRenderingClass() {
        // intentional empty
    }

    /**
     * Getter for parameterPage
     * @return String
     */
    private static String getCurrentPageQuery() {
        return exchange.getQueryString().replaceAll("([|])", "");
    }

    /**
     * handle Response Header
     * @param header map
     */
    public static void handleResponseHeader(final HeaderMap header) {
        final long contentLength = output.getContentLength();
        header.put(Headers.CONTENT_TYPE, contentTypeValue);
        header.put(Headers.CONTENT_LENGTH, String.valueOf(contentLength));
        header.put(Headers.CONTENT_ENCODING, "UTF-8");
        header.put(Headers.CONTENT_DISPOSITION, contentDispositn);
    }

    /**
     * handle Response Sender
     * @param response received response
     */
    public static void handleRawResponseSender(final Sender response, final String strRaw) {
        response.send(strRaw);
    }

    /**
     * handle Response Sender
     * @param response received response
     */
    private static void handleResponseSender(final Sender response) {
        response.send(ByteBuffer.wrap(output.toByteArray()));
    }

    /**
     * Common parameters packing
     */
    public static void packStandardTemplateParameters(final ParametersRecord inParameters) {
        final Content cHeaderTags = localOutput -> localOutput.writeContent(inParameters.headerTags);
        packParameter("headerTags", cHeaderTags);
        packParameter("page", inParameters.pageId);
        packParameter("portNumber", inParameters.port);
        packParameter("title", inParameters.title);
        final Content myMenu = localOutput -> localOutput.writeContent(inParameters.menu);
        packParameter("menu", myMenu);
        final Content infoContext = localOutput -> localOutput.writeContent(inParameters.context);
        packParameter("infoContext", infoContext);
        final Content bodyContent = localOutput -> localOutput.writeContent(inParameters.body);
        packParameter("mainContent", bodyContent);
        final String sessionTimeZone = UndertowSessionClass.getSession().getAttribute("TZ").toString();
        final Content selectTimeZones = crtOutput
                -> crtOutput.writeContent(HtmlClass.buildTimeZoneSelect(sessionTimeZone));
        packParameter("timeZoneSelect", selectTimeZones);
        packParameter("currentPageQuery", getCurrentPageQuery());
        packParameter("geoCoordinates", HtmlClass.buildGeographicalCoordinatesFromTimeZone(sessionTimeZone));
        packParameter("appDetails", HtmlClass.buildApplicationDetail());
        packParameter("appCopyright", HtmlClass.buildApplicationCopyright());
        final String dtNow = TimingClass.getCurrentDateTimeLocal(sessionTimeZone);
        packParameter("timeNow", dtNow);
    }

    /**
     * pack Parameter
     * @param name for parameter
     * @param value for parameter
     */
    public static void packParameter(final String name, final Object value) {
        TEMPLATE_PARAMS.put(name, value);
    }

    /**
     * Helper method with explicit typing to handle rendering
     * @param fileName name of file for template
     */
    public static void renderTemplate(final String fileName) {
        final TemplateEngine engine = UndertowServerClass.createTemplateEngine();
        engine.render(fileName, TEMPLATE_PARAMS, output);
        final HeaderMap header = exchange.getResponseHeaders();
        handleResponseHeader(header);
        final Sender response = exchange.getResponseSender();
        handleResponseSender(response);
    }

    /**
     * Setter for contentDispositn
     * @param inContentDisp input Content Disposition
     */
    public static void setContentDisposition(final String inContentDisp) {
       contentDispositn = inContentDisp;
    }

    /**
     * Setter for contentDispositn and contentTypeValue
     */
    public static void setContentDispositionAndTypeValuesForHtmlContent() {
       contentDispositn = DFLT_CTNT_DISP;
       contentTypeValue = DFLT_CTNT_TYP;
    }

    /**
     * Setter for contentTypeValue
     * @param inContentTypeVal input Content Type
     */
    public static void setContentTypeValue(final String inContentTypeVal) {
       contentTypeValue = inContentTypeVal;
    }

    /**
     * Setter for Server Exchange
     * @param inExchange input Exchange
     */
    public static void setServerExchange(final HttpServerExchange inExchange) {
       exchange = inExchange;
    }

    /**
     * Setter for output
     * @param inOutput Output
     */
    public static void setOutput(final String inOutput) {
        final Utf8ByteOutput outputUtf8 = new Utf8ByteOutput();
        outputUtf8.writeContent(inOutput);
        output = outputUtf8;
    }

    /**
     * Web content
     */
    public static final class ContentHandlingSubClass {

        // Private constructor to prevent instantiation
        private ContentHandlingSubClass() {
            // intentional empty
        }

        /**
         * Handle JSON content with Environment details
         * @param inExchange input Exchange
         */
        public static void handleJsonContent(
                final @NonNull HttpServerExchange inExchange,
                final String inJsonContent) {
            handleJsonContent(inExchange, inJsonContent, DFLT_CTNT_DISP);
        }

        /**
         * Handle JSON content with Environment details
         * @param inExchange input Exchange
         */
        public static void handleJsonContent(
                final @NonNull HttpServerExchange inExchange,
                final String inJsonContent,
                final String inContentDisp) {
            setOutput(inJsonContent);
            setContentTypeValue("application/json");
            setContentDisposition(inContentDisp);
            final HeaderMap header = inExchange.getResponseHeaders();
            handleResponseHeader(header);
            final Sender response = inExchange.getResponseSender();
            handleRawResponseSender(response, inJsonContent);
        }

    }

}
