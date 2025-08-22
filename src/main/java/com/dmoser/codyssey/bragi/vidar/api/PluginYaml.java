package com.dmoser.codyssey.bragi.vidar.api;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

// TODO add key value map for additional params

/**
 * The mapping class for the plugin.yaml file.
 *
 * @param name        The name of the plugin.
 * @param description A short text describing this plugin.
 * @param version     The current version of this plugin. When more than one versions of this plugin can be found, the
 *                    newer one will be selected.
 * @param author      The author of this plugin.
 * @param email       The email of the author.
 * @param retain      When true, the container won't be removed when removing the plugin. Defaults to false.
 * @param config      The docker config part of this plugin.
 * @param params      A list of key-value pairs which can contain some additional info that can be used by some programs
 *                    using this library.
 * @param api         The current version of the plugin.yaml. Needs to be the same as the one for this library.
 */
public record PluginYaml(String name,
                         String description,
                         int version,
                         String author,
                         String email,
                         boolean retain,
                         Config config,
                         @JsonSetter(nulls = Nulls.AS_EMPTY)
                         Map<String, String> params,
                         String api) {

    /**
     * Loads a plugin.yaml file based on a string describing the path to ist.
     *
     * @param path The Path to the plugin.yaml file.
     * @return The mapped plugin.yaml file.
     * @throws IOException when the object mapper can not read or find the file.
     */
    public static PluginYaml get(String path) throws IOException {
        ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
        return mapper.readValue(new File(path), PluginYaml.class);
    }

    /**
     * Loads a plugin.yaml file based on a Path.
     *
     * @param path The Path to the plugin.yaml file.
     * @return The mapped plugin.yaml file.
     * @throws IOException when the object mapper can not read or find the file.
     */
    public static PluginYaml get(Path path) throws IOException {
        ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
        return mapper.readValue(path.toFile(), PluginYaml.class);
    }
}
