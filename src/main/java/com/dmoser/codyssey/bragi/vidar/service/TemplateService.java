package com.dmoser.codyssey.bragi.vidar.service;

import com.dmoser.codyssey.bragi.vidar.manager.PluginManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * A class to parse plugin.yaml templates.
 */
public class TemplateService {

    private static final Logger log = LogManager.getLogger(TemplateService.class);

    private static final String LOG_DEBUG_PARSE_STRING = "Parsing template string {}";
    private static final String LOG_DEBUG_RESOLVE_TEMPLATE = "Resolve value {}";

    private static final long uniquePortId = 0L;

    private final PluginManager pluginManager;

    /**
     * Create a new TemplateService
     *
     * @param pluginManager the pluginManager used by this TemplateService.
     *                      This is needed, so that the templateService can retrieve variables from the pluginManager.
     */
    public TemplateService(PluginManager pluginManager) {
        this.pluginManager = pluginManager;
    }

    /**
     * Return an instance of the TemplateService.
     *
     * @param pluginManager The pluginManager of this instance.
     * @return The TemplateManager of this pluginManager instance.
     */
    public static TemplateService get(PluginManager pluginManager) {
        return new TemplateService(pluginManager);
    }

    /**
     * resolves the value of a simple template.
     * Currently only IP and UID can be used. Full command access will not be enabled in the near future.
     *
     * @param templateValue the kind of template.
     * @return The resolved value of the template.
     */
    public String parseValue(String templateValue) {
        log.debug(LOG_DEBUG_RESOLVE_TEMPLATE, templateValue);
        return switch (templateValue) {
            case "IP" -> SystemService.getIP();
            case "UID" -> SystemService.getUID();
            case "PROJECTNAME" -> pluginManager.getProjectName().toLowerCase();
            case "UNIQUEPORT" -> getUniquePort();
            default -> "";
        };
    }

    /**
     * Returns a unique (that is unique for this Software instance) port in the Dynamic port range (49152–65535).
     *
     * @return A port in the range of (49152–65535)
     */
    private String getUniquePort() {
        return Long.toString(ThreadLocalRandom.current().nextInt(49152, 65536));
    }

    //TODO Error handling

    /**
     * Parses a template string by filling in the values.
     * Currently only IP and UID can be used.
     * TemplateStrings must be in the format [TEMPLATE2],[TEMPLATE2],...,[STRING]%s[STRING]%s[STRING].
     * As an example:"IP,UID,cat %s >> /home/%s/ipaddress.txt" could resolve into: "cat 127.0.0.1 >> /home/1000/ipaddress.txt"
     *
     * @param template The string to be parsed.
     * @return The result.
     */
    public String parse(String template) {
        log.debug(LOG_DEBUG_PARSE_STRING, template);
        List<String> templateList = new ArrayList<>(List.of(template.split(",")));
        String formatString = templateList.getLast();
        templateList.removeLast();
        return formatString.formatted(templateList.stream().map(this::parseValue).toArray());
    }
}
