package com.dmoser.codyssey.bragi.vidar.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Path;

/**
 * Used for everything that has to do with git.
 */
public class GitService {

    private static final Logger log = LogManager.getLogger(GitService.class);
    private static final String LOG_INFO_GIT_PULL = "Pulling git repository at {}";
    private static final String LOG_DEBUG_GIT_PULL_RESULT = "{}";
    private static final String LOG_ERROR_GIT_PULL_FAILED = "Failed to pull repository at {}";
    private static final String LOG_INFO_GIT_CLONE = "Cloning git repository {}";
    private static final String LOG_DEBUG_GIT_CLONE_RESULT = "{}";
    private static final String LOG_ERROR_GIT_CLONE_FAILED = "Failed to clone git repository {}";

    /**
     * Default constructor is private, because all functions are static, so there should never be an instance of
     * GitService.
     */
    private GitService() {

    }

    /**
     * Check if a plugin folder is a git repository.
     *
     * @param path The Path to the repository. Must be the root of the repository
     * @return True when it is a git repository.
     */
    public static boolean isGitRepository(Path path) {
        try {
            ProcessBuilder builder = new ProcessBuilder("git", "rev-parse", "--show-toplevel");
            builder.directory(path.toFile());
            builder.redirectErrorStream(true);

            Process process = builder.start();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String toplevelPath = reader.readLine();
                int exitCode = process.waitFor();

                return exitCode == 0 && path.toRealPath().toString().equals(Path.of(toplevelPath).toRealPath().toString());
            }
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Executes gitPull on a given path.
     *
     * @param path The path to the git repository.
     */
    public static void gitPull(Path path) {
        log.info(LOG_INFO_GIT_PULL, path);
        try {
            ProcessBuilder builder = new ProcessBuilder("git", "pull");
            builder.directory(path.toFile());
            builder.redirectErrorStream(true);

            Process process = builder.start();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    log.debug(LOG_DEBUG_GIT_PULL_RESULT, line);
                }
            }

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                log.error(LOG_ERROR_GIT_PULL_FAILED, path);
            }

        } catch (Exception e) {
            log.error(LOG_ERROR_GIT_PULL_FAILED, path);
        }
    }

    /**
     * Clones a git repository into a folder
     *
     * @param url  The url of the repository
     * @param path The plugin base dir where this plugin should be saved in.
     */
    public static void clone(String url, Path path) {
        try {
            log.info(LOG_INFO_GIT_CLONE, url);
            String repoName = extractRepoName(url);
            Path clonePath = path.resolve(repoName);
            ProcessBuilder builder = new ProcessBuilder("git", "clone", url, clonePath.toString());
            builder.redirectErrorStream(true);

            Process process = builder.start();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    log.debug(LOG_DEBUG_GIT_CLONE_RESULT, line);// Optional: use logger
                }
            }

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                log.error(LOG_ERROR_GIT_CLONE_FAILED, url);
            }

        } catch (Exception e) {
            log.error(LOG_ERROR_GIT_CLONE_FAILED, url);
        }
    }

    private static String extractRepoName(String url) {
        // Handles both HTTPS and SSH URLs
        String name = url;
        if (url.endsWith(".git")) {
            name = url.substring(0, url.length() - 4);
        }
        int slash = name.lastIndexOf('/');
        return (slash >= 0) ? name.substring(slash + 1) : name;
    }
}
