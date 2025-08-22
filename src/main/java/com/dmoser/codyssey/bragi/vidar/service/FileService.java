package com.dmoser.codyssey.bragi.vidar.service;

import com.dmoser.codyssey.bragi.vidar.api.PluginDto;
import com.dmoser.codyssey.bragi.vidar.api.PluginYaml;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A service to provide the plugin Files. It searches inside the resources folders and under .config of the given project name.
 * TODO Add log messages
 * TODO Check for file API Version
 */
public class FileService {

    private static final Logger log = LogManager.getLogger(FileService.class);

    private static final String LOG_WARN_COULD_NOT_CREATE_PLUGIN_DTO = "An exception happened, while creating the PluginDTO for {}.";
    private static final String EXCEPTION_GET_DTO_OF_NON_EXISTING_PLUGIN = "Could not find plugin. Was the methode executed outside of the plugin class?";

    /**
     * Location of the plugin folder.
     * The Plugins folder is normally located in the user .config dir inside a folder with the project names
     * Plugins inside this folder have priority 3. (1 is the highest)
     */
    private static final String DEFAULT_PLUGIN_DIRECTORY = System.getProperty("user.home") + "/.config/%s/plugins";
    /**
     * Location of the plugin folder for development environments.
     * Plugins inside this folder have priority 2. (1 is the highest)
     */
    private static final String DEVELOPMENT_PLUGIN_DIRECTORY = "src/main/resources/plugins";
    /**
     * Location of the plugin folder for testing environments.
     * Plugins inside this folder have priority 1. (1 is the highest)
     */
    private static final String TESTING_PLUGIN_DIRECTORY = "src/test/resources/plugins";
    /**
     * The instances of the FileService. There can be multiple FileServices for different Projects.
     * They will be stored with the absolute path to the plugin directory.
     * Multiple FileServices will use the same Development and Testing directories.
     * Therefore, caution is needed when putting plugins in those directories while using multiple FileServices.
     */
    private static final Map<Path, FileService> instances = new HashMap<>();
    /**
     * The paths to the plugin directories for this FileService.
     * The First and Second one will be TESTING_PLUGIN_DIRECTORY and DEVELOPMENT_PLUGIN_DIRECTORY respectively.
     * This field is a LinkedHashSet, so that the paths will remain sorted.
     */
    private final Set<Path> pluginPaths = new LinkedHashSet<>();

    /**
     * Create a FileService for the given path.
     * The constructor is private, so that a FileService can only be created by the static get method,
     * so that there won't be new instances when one is already loaded.
     *
     * @param absolutePath The path to the plugin directory.
     */
    private FileService(Path absolutePath) {
        pluginPaths.add(Paths.get(TESTING_PLUGIN_DIRECTORY).toAbsolutePath());
        pluginPaths.add(Paths.get(DEVELOPMENT_PLUGIN_DIRECTORY).toAbsolutePath());
        pluginPaths.add(absolutePath);
    }

    /**
     * Get the FileService for a specific Project. Plugins for this project are saved under [USERDIR]/.config/[PROJECTNAME]/plugins
     * When invocation this function with the same project name again, the same FileService will be returned.
     *
     * @param projectName The name of the Project.
     * @return The FileService instance.
     */
    public static FileService get(String projectName) {
        return get(Paths.get(String.format(DEFAULT_PLUGIN_DIRECTORY, projectName)));
    }

    /**
     * Get the FileService for a specific Path.
     * With the help of this, it is possible to use another location for plugins then the config dir.
     * When invocation this function with the same path again, the same FileService will be returned.
     *
     * @param absolutePath The path of the plugin directory
     * @return The FileService instance.
     */
    public static FileService get(Path absolutePath) {
        instances.putIfAbsent(absolutePath, new FileService(absolutePath));
        return instances.get(absolutePath);
    }

    /**
     * Get the pluginDtos as a set from a given path.
     * This method will only return plugins which are correctly defined.
     *
     * @param pluginBaseDir The directory in which to search.
     * @return The Set of pluginDto or an empty Set
     */
    private static Set<PluginDto> getPluginSet(Path pluginBaseDir) {
        try (Stream<Path> paths = Files.list(pluginBaseDir)) {
            return paths
                    .filter(FileService::isPlugin)
                    .map(FileService::pluginFromPath)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
        } catch (IOException e) {
            return Collections.emptySet();
        }
    }

    /**
     * Check if the given Folder is a plugin.
     * For it to be a plugin, it needs a plugin.yaml, and a build directory containing a Dockerfile.
     *
     * @param path the path to the plugin.
     * @return True the folder is a plugin.
     */
    private static boolean isPlugin(Path path) {
        if (!Files.isDirectory(path)) {
            return false;
        }
        if (!path.resolve("build/Dockerfile").toFile().exists()) {
            return false;
        }
        return path.resolve("plugin.yaml").toFile().exists();
    }

    /**
     * Loads the PluginDto from a directory.
     *
     * @param path The path to the plugin.
     * @return The PluginDto or null when it could not load.
     */
    private static PluginDto pluginFromPath(Path path) {
        try {
            PluginYaml pluginYaml = PluginYaml.get(path.resolve("plugin.yaml"));
            String dockerFilePath = path.resolve("build").toAbsolutePath().toString();
            return new PluginDto(pluginYaml, dockerFilePath);
        } catch (Exception e) {
            log.warn(LOG_WARN_COULD_NOT_CREATE_PLUGIN_DTO, path, e);
            System.out.println("Something went wrong wile getting the file");
            return null;
        }
    }

    /**
     * Checks if a path exists or not.
     * This is just a call to Files.exists() and Files.isDirectory(), with extra log messages.
     *
     * @param path The path to check.
     * @return True when the path exists.
     */
    private static boolean doesPluginPathExist(Path path) {
        return Files.exists(path) && Files.isDirectory(path);
    }

    /**
     * A Custom collector which makes it easier to collect the plugin data and put them into a map.
     * This is used for removing duplicates. Because we want to prioritize the first instance of a plugin
     * when there are multiple in different directories (TESTING_PLUGIN_DIRECTORY is the first one to load),
     * the merge function will use the older one.
     * <p>
     * TODO check plugin version and load newer one.
     *
     * @return The collector.
     */
    public static Collector<PluginDto, ?, Map<String, PluginDto>> collector() {
        Function<PluginDto, String> keyMapper = (pluginDto) -> pluginDto.pluginYaml().name();
        Function<PluginDto, PluginDto> valueMapper = (pluginDto) -> pluginDto;
        return Collectors.toMap(
                keyMapper,
                valueMapper,
                (v1, v2) -> v1 // or v2 or a custom merge logic
        );
    }

    private static Set<Path> pluginPathsFromBaseDir(Path path) {
        try (Stream<Path> paths = Files.list(path)) {
            return Files.list(path)
                    .filter(FileService::isPlugin)
                    .filter(obj -> true)
                    .collect(Collectors.toSet());
        } catch (IOException e) {
            return Collections.emptySet();
        }
    }

    /**
     * Return all PluginDtos for this FileService.
     * This will always recheck all plugins.
     * TODO Create a flag for only reloading cache when necessary.
     *
     * @return all PluginDtos
     */
    public Set<PluginDto> getAllPlugins() {
        return new HashSet<>(pluginPaths.stream()
                .filter(FileService::doesPluginPathExist)
                .flatMap(path -> FileService.getPluginSet(path).stream())
                .collect(FileService.collector())
                .values());
    }

    /**
     * Returns the pluginDto of a plugin with this name.
     * This method should only be used when its 100% save that the plugin exists.
     *
     * @param pluginName The name of the plugin.
     * @return The pluginDto.
     * @throws IllegalStateException when the plugin could not be found.
     */
    public PluginDto getPluginDto(String pluginName) {
        return getAllPlugins()
                .stream()
                .filter(pluginDto -> pluginDto.pluginYaml().name().equals(pluginName))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(EXCEPTION_GET_DTO_OF_NON_EXISTING_PLUGIN));
    }

    /**
     * Updates all plugins that were created by git clone.
     */
    public void updateGitPlugins() {
        pluginPaths.stream()
                .filter(FileService::doesPluginPathExist)
                .flatMap(baseDir -> FileService.pluginPathsFromBaseDir(baseDir).stream())
                .filter(GitService::isGitRepository)
                .peek(System.out::println)
                .forEach(GitService::gitPull);
    }

    /**
     * Adds a plugin from a git repository by using its url.
     *
     * @param url The url of the git repository.
     */
    public void addGitPlugin(String url) {
        // Skip first two paths to get the main path.
        pluginPaths.stream().skip(2).findFirst().ifPresent(path -> {
            GitService.clone(url, path);
        });
    }
}
