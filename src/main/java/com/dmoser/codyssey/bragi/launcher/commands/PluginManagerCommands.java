package com.dmoser.codyssey.bragi.launcher.commands;

import com.dmoser.codyssey.bragi.vidar.manager.Plugin;
import com.dmoser.codyssey.bragi.vidar.manager.PluginManager;
import picocli.CommandLine;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.Arrays;
import java.util.Comparator;

@CommandLine.Command(name = "plm", subcommands = {CommandLine.HelpCommand.class},
        description = "The plugin manager. Runs all commands for plugins.")
public class PluginManagerCommands implements Runnable{

    PluginManager plm = PluginManager.get("Bragi");
    @Override
    public void run() {
        ls();
    }

    @CommandLine.Command(subcommands = {CommandLine.HelpCommand.class}, description = "Lists all plugins and their states")
    public void ls(){
        var plugins = plm.getPlugins();
        plugins.stream()
                .map(plugin -> "[name=%s, state=%s]".formatted(plugin.getName(), plugin.getState()))
                .sorted(Comparator.comparing(string -> string.substring(string.indexOf("state="))))
                .forEach(System.out::println);
    }

    @CommandLine.Command(subcommands = {CommandLine.HelpCommand.class}, description = "Lists all plugins and their " +
            "states")
    public void state(@CommandLine.Parameters()String name){
        Plugin plugin = plm.getPlugin(name);
        System.out.println("Plugin state is " + plugin.getState());
    }

    @CommandLine.Command(subcommands = {CommandLine.HelpCommand.class}, description = "Starts a plugin")
    public void start(@CommandLine.Parameters()String ... pluginNames){
        Arrays.stream(pluginNames).forEach(pluginName -> {
            System.out.println("Starting " + pluginName);
            plm.getPlugin(pluginName).start();
            state(pluginName);
        });
    }

    @CommandLine.Command(subcommands = {CommandLine.HelpCommand.class}, description = "Stops a plugin")
    public void stop(@CommandLine.Parameters() String ... pluginNames){
        Arrays.stream(pluginNames).forEach(pluginName -> {
            System.out.println("Stopping " + pluginName);
            plm.getPlugin(pluginName).stop();
            state(pluginName);
        });
    }

    @CommandLine.Command(subcommands = {CommandLine.HelpCommand.class}, description = "Removes a plugin")
    public void remove(@CommandLine.Parameters() String ... pluginNames){
        Arrays.stream(pluginNames).forEach(pluginName-> {
            System.out.println("Removing " + pluginName);
            Plugin plugin = plm.getPlugin(pluginName);
            if (plugin.pluginDto.pluginYaml().retain()) {
                System.out.println("Retain flag is set to true. The container will not be removed.");
            }
            plugin.remove();
            state(pluginName);
        });
    }

    @CommandLine.Command(subcommands = {CommandLine.HelpCommand.class}, description = "Resets (Removes and Restarts) " +
            "a plugin.")
    public void reset(@CommandLine.Parameters() String ... pluginNames){
        Arrays.stream(pluginNames).forEach(pluginName-> {
            System.out.println("Resetting "+ pluginName);
            plm.getPlugin(pluginName).reset();
            state(pluginName);
        });
    }

    @CommandLine.Command(subcommands = {CommandLine.HelpCommand.class}, description = "Restarts (Stop and Start) a " +
            "plugin")
    public void restart(@CommandLine.Parameters String ... pluginNames){
        Arrays.stream(pluginNames).forEach(pluginName-> {
            System.out.println("Restarting "+pluginName);
            plm.getPlugin(pluginName).restart();
            state(pluginName);
        });
    }

    @CommandLine.Command(subcommands = {CommandLine.HelpCommand.class}, description = "Get the pluginDto of a plugin")
    public void peek(@CommandLine.Parameters() String ... pluginNames){
        Arrays.stream(pluginNames).forEach(pluginName-> {
            System.out.println(plm.getPlugin(pluginName).pluginDto);
        });
    }

    @CommandLine.Command(subcommands = {CommandLine.HelpCommand.class}, description = "Add a new plugin through a git url")
    public void addPlugin(@CommandLine.Parameters()String gitUrl){
        if(!isValidURL(gitUrl)) {
            System.out.println("Url " + gitUrl + " is not valid!");
            return;
        }
        plm.addGitPlugin(gitUrl);

    }

    @CommandLine.Command(subcommands = {CommandLine.HelpCommand.class}, description = "Update all plugins installed")
    public void updateGit(){
        plm.updateGitPlugins();
    }

    public static boolean isValidURL(String urlStr) {
        try {
            new URL(urlStr);
            return true;
        } catch (MalformedURLException e) {
            return false;
        }
    }

}
