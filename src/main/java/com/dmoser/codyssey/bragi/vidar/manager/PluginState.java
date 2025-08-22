package com.dmoser.codyssey.bragi.vidar.manager;

/**
 * Defining the state of a plugin.
 */
public enum PluginState {
    /**
     * The container for this plugin is currently running.
     */
    RUNNING,
    /**
     * The container for this plugin is currently stopped.
     */
    STOPPED,
    /**
     * There exists no container for this plugin.
     */
    NO_CONTAINER,
    /**
     * There exists no image for this plugin.
     */
    NO_IMAGE
}
