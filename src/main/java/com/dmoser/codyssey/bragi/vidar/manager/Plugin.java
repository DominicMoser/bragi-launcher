package com.dmoser.codyssey.bragi.vidar.manager;

import com.dmoser.codyssey.bragi.vidar.api.PluginDto;
import com.dmoser.codyssey.bragi.vidar.docker.Docker;
import com.dmoser.codyssey.bragi.vidar.service.FileService;
import com.dmoser.codyssey.bragi.vidar.service.TemplateService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

import static com.dmoser.codyssey.bragi.vidar.manager.PluginState.*;

/**
 * A plugin. Contains all functions to manage the lifecycle of the plugin.
 */
public class Plugin {

    private static final String LOG_DEBUG_PLUGIN_START = "Starting plugin";
    private static final String LOG_DEBUG_PLUGIN_START_STEP = "Current plugin state is {}. Executing {}";
    private static final String LOG_DEBUG_PLUGIN_START_SUCCESSFUL = "Successfully started plugin";
    private static final String LOG_ERROR_PLUGIN_START_UNSUCCESSFUL = "Error while starting plugin";
    private static final String LOG_DEBUG_PLUGIN_STOP = "Stopping plugin";
    private static final String LOG_DEBUG_PLUGIN_RESTART = "Restarting plugin";
    private static final String LOG_DEBUG_PLUGIN_RESET = "Resetting plugin";
    private static final String LOG_DEBUG_PLUGIN_REMOVE = "Removing plugin";
    private static final String LOG_DEBUG_LOAD_PORTS = "Loading ports from pluginYaml";
    private static final String LOG_DEBUG_LOAD_VOLUMES = "Loading volumes from pluginYaml";
    private static final String LOG_DEBUG_LOAD_TEMPLATE_VOLUMES = "Loading template volumes from pluginYaml";
    private static final String LOG_DEBUG_ADD_TEMPLATE_VOLUME = "Adding template volume with template {} as {}";
    private static final String LOG_DEBUG_ADD_SHARED_VOLUME = "Adding shared volume {}";
    private static final String LOG_DEBUG_LOAD_ENV = "Loading env from pluginYaml";
    private static final String LOG_DEBUG_LOAD_TEMPLATE_ENV = "Loading template env from pluginYaml";
    private static final String LOG_DEBUG_ADD_TEMPLATE_ENV = "Adding template env with template {} as {}";

    private static final String PLUGIN_NAME_ENV_STRING = "PLUGIN_NAME=%s";
    private final Logger log;
    /**
     * A string in the format [VOLUME_NAME]:[/PATH/TO/FOLDER]. This would normally be [PROJECT_NAME]-share:/share
     */
    private final String sharedVolume;
    /**
     * The name of the shared network.
     */
    private final String sharedNetwork;
    /**
     * The name of the image of this plugin. This would normally be [PROJECT_NAME]/[PLUGIN_NAME]:[PLUGIN_VERSION]
     */
    private final String pluginImageName;
    /**
     * The name of the container of this plugin. This would normally be [PROJECT_NAME]-[PLUGIN_NAME]
     */
    private final String pluginContainerName;
    /**
     * An instance of the TemplateService needed to resolve templatePaths or templateEnvironment variables.
     */
    private final TemplateService templateService;
    /**
     * An instance of the docker api.
     */
    private final Docker docker;
    /**
     * The pluginManager controlling this plugin.
     */
    private final PluginManager pluginManager;
    /**
     * Contains the description of this plugin.
     */
    public PluginDto pluginDto;

    /**
     * Private Plugin constructor, so that a plugin can only be created by the factory method.
     *
     * @param pluginDto     The Dto describing the plugin.
     * @param pluginManager The pluginManager creating this plugin.
     * @param sharedVolume  The volume string of the shared volume.
     */
    private Plugin(PluginDto pluginDto, PluginManager pluginManager, String sharedVolume, String sharedNetwork) {
        log = LogManager.getLogger(Plugin.class + "." + pluginDto.pluginYaml().name());
        this.pluginDto = pluginDto;
        this.sharedVolume = sharedVolume;
        this.sharedNetwork = sharedNetwork;
        this.pluginImageName = pluginManager
                .getProjectName()
                .toLowerCase() + "/"
                + pluginDto.pluginYaml()
                .name()
                .toLowerCase() + ":"
                + pluginDto.pluginYaml()
                .version();
        this.pluginContainerName = pluginManager
                .getProjectName()
                .toLowerCase() + "-"
                + pluginDto.pluginYaml()
                .name()
                .toLowerCase();
        this.templateService = TemplateService.get(pluginManager);

        this.docker = Docker.api();
        this.pluginManager = pluginManager;
    }

    /**
     * Factory method for Plugin.
     *
     * @param pluginDto     The Dto describing the plugin.
     * @param pluginManager The pluginManager creating this plugin.
     * @param sharedVolume  The volume string of the shared volume.
     * @param sharedNetwork The network of this plugin.
     * @return The newly created plugin.
     */
    public static Plugin create(PluginDto pluginDto, PluginManager pluginManager, String sharedVolume, String sharedNetwork) {
        return new Plugin(pluginDto, pluginManager, sharedVolume, sharedNetwork);
    }

    /**
     * A quick way of accessing the name of this plugin.
     *
     * @return The value of pluginDto.pluginYaml().name()
     */
    public String getName() {
        return pluginDto.pluginYaml().name();
    }

    /**
     * Start the execution of a Plugin.
     * If there is no image, it will be created.
     * If there is no container it will be created.
     */
    public void start() {
        log.debug(LOG_DEBUG_PLUGIN_START);
        switch (getState()) {
            case NO_IMAGE:
                log.debug(LOG_DEBUG_PLUGIN_START_STEP, NO_IMAGE, "createImage()");
                if (!createImage()) break;
            case NO_CONTAINER:
                log.debug(LOG_DEBUG_PLUGIN_START_STEP, NO_CONTAINER, "createContainer()");
                if (!createContainer()) break;

            case STOPPED:
                log.debug(LOG_DEBUG_PLUGIN_START_STEP, STOPPED, "startContainer()");
                if (!startContainer()) break;
            case RUNNING:
                log.debug(LOG_DEBUG_PLUGIN_START_SUCCESSFUL);
                return;
        }
        log.error(LOG_ERROR_PLUGIN_START_UNSUCCESSFUL);
    }

    /**
     * Stops the execution of a Plugin.
     */
    public void stop() {
        log.debug(LOG_DEBUG_PLUGIN_STOP);
        if (getState() == PluginState.RUNNING) {
            stopContainer();
        }
    }

    /**
     * Restarts a Plugin.
     */
    public void restart() {
        log.debug(LOG_DEBUG_PLUGIN_RESTART);
        stop();
        start();
    }

    /**
     * Removes a plugin completely, as long as the retain flag in the plugin.yaml is unset or set to false.
     * Otherwise it will only stop the container.
     * This will also remove the image.
     */
    public void remove() {
        log.debug(LOG_DEBUG_PLUGIN_REMOVE);
        stop();
        if (!pluginDto.pluginYaml().retain()) {
            removeContainer();
            removeImage();
        }
    }

    /**
     * Removes a plugin completely. This will also remove the image.
     */
    public void removeIgnoreRetain() {
        log.debug(LOG_DEBUG_PLUGIN_REMOVE);
        stop();
        removeContainer();
        removeImage();
    }

    /**
     * Removes a plugin completely and starts it again.
     * This will remove the container and image even when the retain flag is set.
     */
    public void reset() {
        log.debug(LOG_DEBUG_PLUGIN_RESET);
        stop();
        removeContainer();
        removeImage();
        reloadDto();
        start();
    }

    /**
     * Reload the PluginDto of this plugin.
     */
    private void reloadDto() {
        this.pluginDto = FileService.get(pluginManager.getProjectName()).getPluginDto(pluginDto.pluginYaml().name());
    }

    /**
     * Returns the current state of the plugin.
     *
     * @return The current state.
     */
    public PluginState getState() {
        if (containerIsRunning()) {
            return PluginState.RUNNING;
        }
        if (containerExists()) {
            return PluginState.STOPPED;
        }
        if (imageExists()) {
            return PluginState.NO_CONTAINER;
        }
        return NO_IMAGE;
    }

    /**
     * Create the image for this plugin.
     */
    private boolean createImage() {
        return docker.image().build(pluginDto.dockerfilePath(), pluginImageName);
    }

    /**
     * Remove the image for this plugin.
     */
    private boolean removeImage() {
        return docker.image().rm(pluginImageName);
    }

    /**
     * Create the container for this plugin.
     * This will add all ports, volumes and environment variables defined in the plugin.yaml.
     */
    private boolean createContainer() {
        List<String> volumeList = getVolumes();
        List<String> portList = getPorts();
        List<String> environmentVariables = getEnvironmentVariables();
        List<String> networkList = getNetworks();

        networkList.forEach(network -> docker.network().create(network));

        return docker.container().create(
                pluginImageName,
                pluginContainerName,
                volumeList,
                portList,
                environmentVariables,
                networkList
        );
    }


    /**
     * Start the container of this plugin.
     */
    private boolean startContainer() {
        return docker.container().start(pluginContainerName);
    }

    /**
     * Stop the container of this plugin.
     */
    private boolean stopContainer() {
        return docker.container().stop(pluginContainerName);
    }

    /**
     * Remove the container of this plugin.
     */
    private boolean removeContainer() {
        return docker.container().rm(pluginContainerName);
    }

    /**
     * Parse the pluginYaml ports and generate an array list containing them.
     *
     * @return And array list of all ports to add to this plugin.
     */
    private List<String> getPorts() {
        log.debug(LOG_DEBUG_LOAD_PORTS);
        return new ArrayList<>(pluginDto.pluginYaml().config().ports());
    }

    /**
     * Look in the pluginYaml for all volumes to add to this plugin.
     * The volumes are under: config->volumes.
     * The volumes templates will be parsed through templateService.parse.
     *
     * @return a List with all volumes to be added to this plugin.
     */
    private List<String> getVolumes() {
        log.debug(LOG_DEBUG_LOAD_VOLUMES);
        List<String> volumeMap = new ArrayList<>(pluginDto.pluginYaml().config().volumes());

        log.debug(LOG_DEBUG_LOAD_TEMPLATE_VOLUMES);
        for (String volumeTemplate : pluginDto.pluginYaml().config().volumesTemplate()) {
            String volumeString = templateService.parse(volumeTemplate);
            log.debug(LOG_DEBUG_ADD_TEMPLATE_VOLUME, volumeTemplate, volumeString);
            volumeMap.add(volumeString);
        }
        log.debug(LOG_DEBUG_ADD_SHARED_VOLUME, sharedVolume);
        volumeMap.add(sharedVolume);
        return volumeMap;
    }

    /**
     * Look in the pluginYaml for all EnvironmentVariables to add to this plugin.
     * The environment is defined in config-env.
     * The environment templates will be parsed through templateService.parse.
     *
     * @return a List with all environment variables to be added to this plugin.
     */
    private List<String> getEnvironmentVariables() {
        log.debug(LOG_DEBUG_LOAD_ENV);
        List<String> environmentVariables = new ArrayList<>(pluginDto.pluginYaml().config().env());

        log.debug(LOG_DEBUG_LOAD_TEMPLATE_ENV);
        for (String envTemplate : pluginDto.pluginYaml().config().envTemplate()) {
            String env = templateService.parse(envTemplate);
            log.debug(LOG_DEBUG_ADD_TEMPLATE_ENV, envTemplate, env);
            environmentVariables.add(env);
        }

        environmentVariables.add(PLUGIN_NAME_ENV_STRING.formatted(pluginDto.pluginYaml().name()));

        return environmentVariables;
    }

    /**
     * Get a list of all the networks of this plugin.
     * Currently, this will be only the shared network.
     *
     * @return A list containing of one element. The name of the shared network.
     */
    private List<String> getNetworks() {
        return new ArrayList<>(List.of(sharedNetwork));
    }


    /**
     * Checks if the container for this plugin is running.
     *
     * @return true when the container is running.
     */
    private boolean containerIsRunning() {
        return docker.container().isRunning(pluginContainerName);
    }

    /**
     * Checks if the container for this plugin exists.
     *
     * @return true when the container exists.
     */
    private boolean containerExists() {
        return docker.container().exists(pluginContainerName);
    }

    /**
     * Checks if the image for this plugin exists.
     *
     * @return true when the image exists.
     */
    private boolean imageExists() {
        return docker.image().exists(pluginImageName);
    }

}
