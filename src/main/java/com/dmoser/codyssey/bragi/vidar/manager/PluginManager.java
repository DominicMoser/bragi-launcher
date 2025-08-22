package com.dmoser.codyssey.bragi.vidar.manager;

import com.dmoser.codyssey.bragi.snapcast.api.Constants;
import com.dmoser.codyssey.bragi.vidar.api.PluginDto;
import com.dmoser.codyssey.bragi.vidar.docker.Docker;
import com.dmoser.codyssey.bragi.vidar.service.FileService;
import com.dmoser.codyssey.bragi.vidar.service.SystemService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Used to manage plugins.
 */
public class PluginManager {

    private static final Logger log = LogManager.getLogger(PluginManager.class);

    private static final String LOG_INFO_PLUGIN_MANAGER_INITIALIZING = "Attempting to create PluginManager for project: {}";
    private static final String LOG_INFO_PLUGIN_MANAGER_INITIALIZATION_COMPLETE = "Completed initialization of PluginManager for project: {}";
    private static final String LOG_INFO_PLUGIN_MANAGER_SHUTDOWN = "Shutting down PluginManager";
    private static final String LOG_INFO_PLUGIN_MANAGER_SHUTDOWN_COMPLETE = "Completed shut down procedure";
    private static final String LOG_DEBUG_PLUGIN_MANAGER_CONSTRUCTOR = "Initializing PluginManager";
    private static final String LOG_DEBUG_FOUND_NEW_PLUGIN = "Found new plugin with name: {} and version: {}";
    private static final String LOG_DEBUG_REMOVE_DELETED_PLUGIN = "Removing plugin with name: {}";
    private static final String LOG_DEBUG_REMOVE_UPDATED_PLUGIN = "Removing plugin with name: {} and version: {}. Newer plugin with version {} is available";
    private static final String LOG_DEBUG_RUN_PLUGIN_UPDATE_CYCLE = "Running update cycle. Updates every {}ms";
    private static final String LOG_DEBUG_STOPPING_SCHEDULER = "Stopping update cycle scheduler";
    private static final String LOG_DEBUG_REMOVING_PLUGINS = "Removing plugins from the PluginManager";
    private static final String LOG_DEBUG_REMOVING_VOLUME = "Removing the shared volume {}";
    private static final String LOG_DEBUG_REMOVING_NETWORK = "Removing the shared network {}";
    private static final String LOG_DEBUG_LISTENER_ADD = "Adding pluginListener with sendExisting set to {}";
    private static final String LOG_DEBUG_LISTENER_REMOVE = "Removing pluginListener";
    private static final String LOG_DEBUG_LISTENER_CALL_REMOVE = "Publish pluginRemoved({}) to all pluginListeners";
    private static final String LOG_DEBUG_LISTENER_CALL_ADD = "Publish pluginAdded({}) to all pluginListeners";
    private static final String LOG_DEBUG_PLUGIN_WRONG_API_VERSION = "Could not load plugin {}, because plugin api version: {} is not manager api version: {}";
    private static final String LOG_INFO_UPDATE_GIT_PLUGINS = "Updating all git plugins.";

    /**
     * The name of the shared volume without the project name added.
     */
    private static final String SHARED_VOLUME_ID = "share";

    /**
     * The name of the shared network without the project name added.
     */
    private static final String SHARED_NETWORK_ID = "internal-plugin-network";
    /**
     * Sets the interval in which plugins will be reloaded.
     */
    private static final Long PLUGIN_LOADER_INTERVAL = 5000L;

    private static final Map<String, PluginManager> pluginManagerList = new HashMap<>();

    /**
     * The name of the project
     */
    private final String projectName;
    /**
     * The list with all currently existing plugins.
     */
    private final Map<String, Plugin> plugins;
    /**
     * The fileService used by this PluginManager to load plugins files.
     */
    private final FileService fileService;
    /**
     * The docker api used to run the plugins.
     */
    private final Docker docker;
    /**
     * The volume shared between all plugins.
     */
    private final String sharedPluginVolumeString;

    private final String sharedNetworkString;
    /**
     * The scheduler needed for updating the plugin list in regular intervals.
     */
    private final ScheduledExecutorService scheduler;

    private final Set<PluginListener> pluginListeners;

    /**
     * Private constructor to initialize the PluginManager with the given FileService.
     * This constructor is only called internally by the factory methods.
     * Also registers two shutdown hooks for save shutdown.
     *
     * @param projectName The name of the project.
     * @param fileService The FileService instance that handles loading plugin files.
     */
    private PluginManager(String projectName, FileService fileService) {
        log.debug(LOG_DEBUG_PLUGIN_MANAGER_CONSTRUCTOR);

        this.projectName = projectName;
        this.fileService = fileService;
        this.plugins = new HashMap<>();
        this.docker = Docker.api();
        this.sharedPluginVolumeString = createSharedVolume();
        this.sharedNetworkString = createSharedNetwork();
        this.scheduler = Executors.newScheduledThreadPool(1);
        this.pluginListeners = new HashSet<>();

        scheduler.scheduleWithFixedDelay(this::updatePluginMap, PLUGIN_LOADER_INTERVAL, PLUGIN_LOADER_INTERVAL, TimeUnit.MILLISECONDS);

        Runtime.getRuntime().addShutdownHook(new Thread(this::pluginManagerShutdown));

        loadNewPlugins();
        log.info(LOG_INFO_PLUGIN_MANAGER_INITIALIZATION_COMPLETE, projectName);

    }


    /**
     * Load this plugin manager by using the project name.
     * Plugins are stored under [USERDIR]/.config/[PROJECT_NAME]/plugins.
     *
     * @param projectName The name of the project. (The value of [PROJECT_NAME])
     * @return The plugin manager for this project
     * @throws IllegalStateException if Docker is not installed on the system,
     *                               because the plugins run in docker containers.
     */
    public static PluginManager get(String projectName) {
        log.info(LOG_INFO_PLUGIN_MANAGER_INITIALIZING, projectName);
        if (!SystemService.isDockerInstalled()) {
            throw new IllegalStateException("Docker needs to be installed for the pluginManager to work!");
        }
        if (!SystemService.isGitInstalled()) {
            throw new IllegalStateException("Git needs to be installed for the pluginManager to work!");
        }

        if (!pluginManagerList.containsKey(projectName)) {
            pluginManagerList.put(projectName, new PluginManager(projectName, FileService.get(projectName)));
        }

        return pluginManagerList.get(projectName);
    }

    /**
     * Load this plugin manager and setting its plugin path.
     *
     * @param projectName The name of this project.
     * @param pluginPath  The path to the plugin folder. Can be relative or absolute.
     * @return The plugin manager for this project
     * @throws IllegalStateException if Docker is not installed on the system,
     *                               because the plugins run in docker containers.
     */
    public static PluginManager get(String projectName, Path pluginPath) {
        log.info(LOG_INFO_PLUGIN_MANAGER_INITIALIZING, pluginPath.toString());
        if (!SystemService.isDockerInstalled()) {
            throw new IllegalStateException("Docker needs to be installed for the pluginManager to work!");
        }

        if (!pluginManagerList.containsKey(pluginPath.toString())) {
            pluginManagerList.put(pluginPath.toString(), new PluginManager(projectName, FileService.get(pluginPath)));
        }

        return pluginManagerList.get(pluginPath.toString());
    }

    /**
     * Create a new Bind object.
     * The name of the volume will be [PROJECT_NAME]-[volumeId] and the mount point will be /[volumeId]
     *
     * @return The name of the volume. With is mount point.
     */
    private String createSharedVolume() {
        String volumeName = projectName + "-" + SHARED_VOLUME_ID;
        docker.volume().create(volumeName);
        return volumeName + ":/share";
    }

    /**
     * Create the shared network for internal plugin communication.
     *
     * @return The name of the network.
     */
    private String createSharedNetwork() {
        String networkName = projectName.toLowerCase() + "-" + SHARED_NETWORK_ID;
        docker.network().create(networkName);
        return networkName;
    }

    /**
     * Uses the FileService to find Plugins currently not in the Path and removes them.
     * Removed plugins will be stopped.
     */
    private void removeDeletedPlugins() {
        Set<PluginDto> pluginSet = fileService.getAllPlugins();

        Set<String> toRemove = new HashSet<>();

        plugins.keySet()
                .stream()
                .filter(pluginName -> pluginSet.stream()
                        .noneMatch(plugin -> plugin.pluginYaml().name().equals(pluginName)))
                .peek(p -> log.debug(LOG_DEBUG_REMOVE_DELETED_PLUGIN, p))
                .forEach(toRemove::add);

        toRemove.forEach(this::removePlugin);
    }


    /**
     * Uses the FileService to check for updates in existing Plugins and updates them.
     */
    private void removeUpdatedPlugins() {
        Set<PluginDto> pluginSet = fileService.getAllPlugins();

        for (PluginDto plugin : pluginSet) {

            String pluginName = plugin.pluginYaml().name();
            int pluginVersion = plugin.pluginYaml().version();

            if (plugins.containsKey(pluginName)) {
                if (plugins.get(pluginName).pluginDto.pluginYaml().version() >= pluginVersion) {
                    continue;
                }
                log.debug(LOG_DEBUG_REMOVE_UPDATED_PLUGIN, pluginName, plugins.get(pluginName).pluginDto.pluginYaml().version(), pluginVersion);
                Plugin pluginToRemove = plugins.get(pluginName);
                log.debug(LOG_DEBUG_LISTENER_CALL_REMOVE, pluginName);
                pluginListeners.forEach(listener -> listener.pluginRemoved(pluginToRemove));
                pluginToRemove.removeIgnoreRetain();
                plugins.remove(pluginName);
            }
        }
    }

    /**
     * Uses the FileService to load new plugins currently in the Path.
     */
    private void loadNewPlugins() {
        Set<PluginDto> pluginSet = fileService.getAllPlugins();
        for (PluginDto plugin : pluginSet) {
            if (!plugin.pluginYaml().api().equals(Constants.API_VERSION)) {
                log.debug(LOG_DEBUG_PLUGIN_WRONG_API_VERSION, plugin.pluginYaml().name(), plugin.pluginYaml().api(), Constants.API_VERSION);
                continue;
            }
            addPlugin(plugin);
        }

    }

    /**
     * Add a plugin with the given pluginDto.
     *
     * @param pluginDto The dto defining the plugin.
     */
    private void addPlugin(PluginDto pluginDto) {
        String pluginName = pluginDto.pluginYaml().name();
        int pluginVersion = pluginDto.pluginYaml().version();
        if (!plugins.containsKey(pluginName)) {
            log.debug(LOG_DEBUG_FOUND_NEW_PLUGIN, pluginName, pluginVersion);
            Plugin plugin = Plugin.create(pluginDto, this, sharedPluginVolumeString, sharedNetworkString);
            plugins.put(pluginName, plugin);
            log.debug(LOG_DEBUG_LISTENER_CALL_ADD, pluginName);
            pluginListeners.forEach(listener -> listener.pluginAdded(plugin));
        }
    }

    /**
     * Removes a plugin with the given Name.
     * This stops the plugin before removing it from the list.
     *
     * @param pluginName The name of the plugin.
     */
    private void removePlugin(String pluginName) {
        Plugin pluginToRemove = plugins.get(pluginName);
        log.debug(LOG_DEBUG_LISTENER_CALL_REMOVE, pluginName);
        pluginListeners.forEach(listener -> listener.pluginRemoved(pluginToRemove));
        pluginToRemove.remove();
        plugins.remove(pluginName);
    }

    /**
     * Updates the currently plugins which are available by executing removeDeletedPlugins, removeUpdatedPlugins and loadNewPlugins.
     */
    private void updatePluginMap() {
        log.debug(LOG_DEBUG_RUN_PLUGIN_UPDATE_CYCLE, PLUGIN_LOADER_INTERVAL);
        removeDeletedPlugins();
        removeUpdatedPlugins();
        loadNewPlugins();
    }

    /**
     * Shuts down the PluginManager by stopping the scheduler and gracefully removing all Plugins.
     */
    private void pluginManagerShutdown() {
        log.info(LOG_INFO_PLUGIN_MANAGER_SHUTDOWN);
        log.debug(LOG_DEBUG_STOPPING_SCHEDULER);
        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
        }
        log.debug(LOG_DEBUG_REMOVING_PLUGINS);
        new HashSet<>(plugins.keySet())
                .stream()
                .map(this::getPlugin)
                .filter(plugin -> !plugin.getState().equals(PluginState.RUNNING))
                .map(Plugin::getName)
                .forEach(this::removePlugin);
        log.debug(LOG_DEBUG_REMOVING_VOLUME, projectName + "-" + SHARED_VOLUME_ID);
    }

    /**
     * Used to get the projectName of this PluginManager
     *
     * @return the projectName
     */
    public String getProjectName() {
        return projectName;
    }

    /**
     * Get a list of all plugins
     *
     * @return A list of all plugins.
     */
    public Collection<Plugin> getPlugins() {
        return new ArrayList<>(plugins.values());
    }

    /**
     * Get a list of the names of all plugins.
     *
     * @return The list of the names of all plugins.
     */
    public List<String> getPluginNames() {
        return plugins.keySet().stream().toList();
    }

    /**
     * Get a specific plugin by name.
     *
     * @param name The name of the plugin.
     * @return The plugin with the given name.
     */
    public Plugin getPlugin(String name) {
        return plugins.get(name);
    }


    /**
     * Add a pluginListener to the manager. The pluginListener will be informed when a plugin is added or removed.
     * Adding a pluginListener more than one time will be ignored.
     * When updating a plugin, the listener will be notified twice, once for removing the old and once for adding the new one.
     *
     * @param pluginListener The new pluginListener.
     * @param sendExisting   If enabled, all existing plugins will be sent directly to the listener,
     *                       otherwise only new changes will be published to the listener.
     */
    public void addListener(PluginListener pluginListener, boolean sendExisting) {
        log.debug(LOG_DEBUG_LISTENER_ADD, sendExisting);
        pluginListeners.add(pluginListener);
        if (sendExisting) {
            plugins.values().forEach(pluginListener::pluginAdded);
        }
    }

    /**
     * Add a pluginListener to the manager. The pluginListener will be informed when a plugin is added or removed.
     * Adding a pluginListener more than one time will be ignored.
     * When updating a plugin, the listener will be notified twice, once for removing the old and once for adding the new one.
     * Already existing plugins won't be sent to the pluginListener.
     *
     * @param pluginListener The new pluginListener.
     */
    public void addListener(PluginListener pluginListener) {
        addListener(pluginListener, false);
    }

    /**
     * Removes a pluginListener from the manager.
     *
     * @param pluginListener The listener to be removed.
     */
    public void removeListener(PluginListener pluginListener) {
        log.debug(LOG_DEBUG_LISTENER_REMOVE);
        pluginListeners.remove(pluginListener);
    }

    /**
     * Updates all plugins that were created by git clone.
     */
    public void updateGitPlugins() {
        log.info(LOG_INFO_UPDATE_GIT_PLUGINS);
        fileService.updateGitPlugins();
        removeDeletedPlugins();
        removeUpdatedPlugins();
        loadNewPlugins();
    }

    /**
     * Adds a plugin from a git repository by using its url.
     *
     * @param url the url of the git repository.
     */
    public void addGitPlugin(String url) {
        fileService.addGitPlugin(url);
    }
}