package com.dmoser.codyssey.bragi.vidar.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.stream.Collectors;

/**
 * Used to check for system dependencies.
 */
public class SystemService {

    private static final Logger log = LogManager.getLogger(SystemService.class);
    private static final String LOG_DEBUG_COMMAND_FOUND = "Found {}. Output: {}";
    private static final String LOG_ERROR_COMMAND_NOT_FOUND = "Could not find {} command";
    private static final String LOG_DEBUG_IP_LOOKUP = "Looking for IP address resulted in {}";
    private static final String LOG_ERROR_IP_NOT_FOUND = "Could not find IP address. Returning 127.0.0.1";
    private static final String LOG_DEBUG_UID_LOOKUP = "Looking for UID resulted in {}";
    private static final String LOG_ERROR_UID_NOT_FOUND = "Could not find UID. Returning -1";
    private static final String LOG_WARN_COMMAND_EXIT_CODE_NOT_0 = "Command {} did exit with code {}. ErrorOutput is {}";
    private static final String LOG_WARN_COMMAND_THREW_EXCEPTION = "Command {} did throw an exception. ErrorOutput is {}";
    private static final String LOG_DEBUG_COMMAND_EXIT_CODE_0 = "Command {} was successful. Output is {}";
    private static final String COMMAND_IP_ADDRESS = "ip -o -4 addr show | grep -v '127.0.0.1' | grep -Ev 'docker|br-|veth' | awk '{print $4}' | cut -d/ -f1 | head -n1";
    private static final String COMMAND_UID = "id -u";

    /**
     * Default constructor is private, because all functions are static, so there should never be an instance of
     * System service.
     */
    private SystemService() {

    }

    /**
     * Checks if Docker is installed by executing the `docker --version` command.
     *
     * @return true if Docker is installed and the command succeeds; false otherwise.
     */
    public static boolean isDockerInstalled() {
        return isCommandInstalled("docker --version");
    }

    /**
     * Check if git is installed.
     *
     * @return true if Git is installed and the command succeeds; false otherwise.
     */
    public static boolean isGitInstalled() {
        return isCommandInstalled("git --version");
    }

    /**
     * Executes a command.
     * Command will be prefixed with /bin/sh -c.
     *
     * @param command The command to be executed.
     * @return The command output or error when the program is not found.
     */
    public static String executeCommand(String command) {
        ProcessBuilder builder = new ProcessBuilder("/bin/sh", "-c", command);
        String error = "";

        try {
            Process process = builder.start();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                BufferedReader r2 = new BufferedReader(new InputStreamReader(process.getErrorStream()));
                String output = reader.lines()
                        .collect(Collectors.joining("\n"))
                        .trim();

                error = r2.lines()
                        .collect(Collectors.joining("\n"))
                        .trim();
                int exitCode = process.waitFor();

                if (exitCode == 0) {
                    log.debug(LOG_DEBUG_COMMAND_EXIT_CODE_0, command, output);
                    return output;
                }
                log.warn(LOG_WARN_COMMAND_EXIT_CODE_NOT_0, command, exitCode, error);
            }
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt(); // Preserve interrupt status
            }
            log.warn(LOG_WARN_COMMAND_THREW_EXCEPTION, command, error);
        }
        return "error";
    }

    /**
     * Checks if a command is installed by executing it.
     *
     * @param command The command to be executed for checking its existence.
     * @return true if the command is installed and the command succeeds; false otherwise.
     */
    public static boolean isCommandInstalled(String command) {
        String output = executeCommand(command);
        if (output.equals("error")) {
            log.error(LOG_ERROR_COMMAND_NOT_FOUND, command);
            return false;
        }
        log.debug(LOG_DEBUG_COMMAND_FOUND, command, output);
        return true;
    }

    /**
     * Get the IP Address of the current host.
     *
     * @return The IP Address or 127.0.0.1 if not found.
     */
    public static String getIP() {
        String result = SystemService.executeCommand(COMMAND_IP_ADDRESS);
        if (result.equals("error") || result.isEmpty()) {
            log.warn(LOG_ERROR_IP_NOT_FOUND);
            return "127.0.0.1";
        }
        log.debug(LOG_DEBUG_IP_LOOKUP, result);
        return result;
    }

    /**
     * Get the UID of the current user
     *
     * @return The uid or -1 if the uid is not found.
     */
    public static String getUID() {
        String result = SystemService.executeCommand(COMMAND_UID);
        if (result.equals("error") || result.isEmpty()) {
            log.warn(LOG_ERROR_UID_NOT_FOUND);
            return "-1";
        }
        log.debug(LOG_DEBUG_UID_LOOKUP, result);
        return result;
    }

}
