package com.dmoser.codyssey.bragi.vidar.api;

/**
 * Contains the full configuration needed for a plugin.
 *
 * @param pluginYaml     The contents of the plugin.yaml file.
 * @param dockerfilePath The location of the Dockerfile needed to build this plugin.
 */
public record PluginDto(PluginYaml pluginYaml, String dockerfilePath) {
}
