package io.github.pgdro.tools.dynamic.json;

import io.github.pgdro.tools.core.BasicStructuresClass;
import io.github.pgdro.tools.core.log.LogExposureClass;
import io.github.pgdro.tools.core.time.SunClass;
import java.nio.file.Path;
import java.util.Map;
import java.util.SequencedMap;
import tools.jackson.databind.JsonNode;

/**
 * JSON to HTML logic
 */
public final class JsonToHtml {

    /**
     * Constructor
     */
    private JsonToHtml() {
        // intentionally left blank
    }

    /**
     * Exposing Sun Location from array within JSON file
     * @param inArrayJsonFile input JSON file
     * @return String
     */
    public static String exposeSunLocationsFromArrayJsonFile(final Path inArrayJsonFile) {
        final JsonNode jsonArray = JsonOperationsClass.getJsonFileNodes(inArrayJsonFile);
        final StringBuilder sbReturn = new StringBuilder(1000);
        sbReturn.append("<div id=\"tabStandard\" class=\"tabber\">");
        jsonArray.forEach(crtLocation -> {
            SunClass.setZoneId(crtLocation.get("TimeZoneName").toString().replace("\"", ""));
            SunClass.setLatitude(Double.parseDouble(crtLocation.get("Latitude").toString()));
            SunClass.setLongitude(Double.parseDouble(crtLocation.get("Longitude").toString()));
            final String strTabTitle
                    = crtLocation.get("LocationPlaceDivisionCountry").toString().replace("\"", "");
            final Map<String, String> mapSunRiseAndSet = SunClass.getSunRiseAndSet(strTabTitle);
            final String strFeedback = String.format("LocationPlaceDivisionCountry is %s and has details as %s",
                    strTabTitle,
                    mapSunRiseAndSet.toString());
            LogExposureClass.LOGGER.debug(strFeedback);
            final SequencedMap<String, String> sortedSun = BasicStructuresClass
                    .ListAndMapSubClass
                    .sortMap(mapSunRiseAndSet, true, true);
            sbReturn.append("<div class=\"tabbertab\" title=\"")
                    .append(strTabTitle)
                    .append("\"><table style=\"float:left;\">");
            sortedSun.forEach((crtKey, crtValue) -> {
                if (!crtValue.equals(strTabTitle)) {
                    sbReturn.append("<tr><th style=\"text-align:left;\">")
                           .append(crtKey)
                           .append("</th><td>")
                           .append(crtValue)
                           .append("</td></tr>");
                }
            });
            sbReturn.append("</table>"
                    + "<div style=\"float:none;clear:both;height:5px;\">&nbsp;</div>"
                    + "</div><!-- %s -->");
        });
        sbReturn.append("</div><!-- tabStandard -->");
        return sbReturn.toString();
    }

}
