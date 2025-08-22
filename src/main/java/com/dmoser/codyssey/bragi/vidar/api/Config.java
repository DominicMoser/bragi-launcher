package com.dmoser.codyssey.bragi.vidar.api;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;

import java.util.Set;

/**
 * The object which maps the contest under the config tag in the plugin.yaml to a java class.
 *
 * @param restart         If the container should restart automatically. Can be: never, always, on-failure and
 *                        unless-stopped.
 *                        This is currently only a placeholder and will do nothing.
 * @param ports           The ports for this container. They are either defined by [EXTERNAL_PORT]:[INTERNAL_PORT]
 *                        or by [INTERNAL_PORT]. When using the latter, docker will define the external port.
 * @param volumes         The volumes for this container. They are defined by [VOLUME]:[PATH/TO/MOUNT/POINT].
 * @param env             The environment variables for this container. They are defined by [VARIABLE_NAME]=[VALUE].
 * @param envTemplate     A list of strings similar to the environment variables.
 *                        They can be used to create environment variables with parameters which are only know
 *                        at runtime. They are defined by
 *                        [TEMPLATE_VARIABLE1],...[TEMPLATE_VARIABLEn],[VARIABLE_NAME]=[PARTOFVALUE]%s[RESTOFVALUE].
 *                        The "%s" is the place where the variable will be written to.
 *                        When using more than one Template variables the positions will be filled one after another.
 * @param volumesTemplate A list of strings similar to the volumes.
 *                        They can be used to create volumes with parameters which are only know at runtime. They are
 *                        defined by [TEMPLATE_VARIABLE1],...[TEMPLATE_VARIABLEn],
 *                        [VOLUME]:[PATH/]%s[/TO/MOUNT/POINT]
 *                        The "%s" is the place where the template will be written to. It is possible to use the %s
 *                        in the volume part of the string.
 */
public record Config(String restart,
                     @JsonSetter(nulls = Nulls.AS_EMPTY)
                     Set<String> ports,
                     @JsonSetter(nulls = Nulls.AS_EMPTY)
                     Set<String> volumes,
                     @JsonSetter(nulls = Nulls.AS_EMPTY)
                     Set<String> env,
                     @JsonSetter(nulls = Nulls.AS_EMPTY)
                     Set<String> envTemplate,
                     @JsonSetter(nulls = Nulls.AS_EMPTY)
                     Set<String> volumesTemplate) {

}
