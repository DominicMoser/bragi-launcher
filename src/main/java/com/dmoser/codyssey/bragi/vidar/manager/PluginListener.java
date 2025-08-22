package com.dmoser.codyssey.bragi.vidar.manager;

/**
 * An interface for receiving updates on the state of the pluginManager.
 */
public interface PluginListener {

    /**
     * Will be called by the plugin manager when a new plugin is added.
     *
     * @param plugin The new plugin.
     */
    void pluginAdded(Plugin plugin);

    /**
     * Will be called by the plugin manager when a plugin is going to be removed.
     * The actual removal happens after all listeners are called.
     *
     * @param plugin The removed plugin.
     */
    void pluginRemoved(Plugin plugin);

}
