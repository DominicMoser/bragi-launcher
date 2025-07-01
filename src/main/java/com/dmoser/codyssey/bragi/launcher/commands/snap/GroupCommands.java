package com.dmoser.codyssey.bragi.launcher.commands.snap;

import com.dmoser.codyssey.bragi.launcher.service.SnapCastProvider;
import com.dmoser.codyssey.bragi.snapcast.api.*;
import picocli.CommandLine.*;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Command(name="group",subcommands =  {HelpCommand.class}, description = "Command for groups.")
public class GroupCommands implements Runnable {

    //TODO coloring
    private Api api = SnapCastProvider.api();
    private static final String GROUP_LS_STRING = "[name=%s, id=%s, stream=%s, volume=%d, muted=%b]";
    private static final String GROUP_PEEK_STRING = "[name=%s, id=%s, stream=%s, volume=%d, muted=%b, clients=%s]";
    @Override
    public void run() {
        ls(true);
    }

    @Command(subcommands = {HelpCommand.class})
    public void ls(@Option(names = {"-a", "-all"}) boolean showInactive){
        System.out.println("Active Groups");
        List<com.dmoser.codyssey.bragi.snapcast.api.model.Group> activeGroups = api.group().getActiveGroups();
        activeGroups.stream().map(group -> GROUP_PEEK_STRING.formatted(
                        group.name,
                        group.id,
                        group.stream_id,
                        api.group().getVolume(group.id),
                        group.muted,
                        group.clients.stream().map(client->"name="+client.config.name).collect(Collectors.joining(","
                                ,"[","]"))))
                .forEach(System.out::println);

        if(!showInactive){
            return;
        }
        System.out.println("Inactive Groups");
        api.group().getAllGroups()
                .stream()
                .filter(g -> activeGroups.stream().noneMatch(group -> group.id.equals(g.id)))
                .map(group -> GROUP_PEEK_STRING.formatted(
                        group.name,
                        group.id,
                        group.stream_id,
                        api.group().getVolume(group.id),
                        group.muted,
                        group.clients.stream().map(client->"name="+client.config.name).collect(Collectors.joining(","
                                ,"[","]"))))
                .forEach(System.out::println);

    }


    @Command(subcommands = {HelpCommand.class})
    public void rename(@Parameters()String from, @Parameters()String to){
        api.group().setName(from, to);
    }

    @Command(subcommands = {HelpCommand.class})
    public void setVolume(@Parameters() int volume, @Parameters String ... groups){
        Arrays.stream(groups).forEach(group -> api.group().setVolume(group, volume));
    }

    @Command(subcommands = {HelpCommand.class})
    public void mute(@Parameters() String ... groups){
        Arrays.stream(groups).forEach(group -> api.group().setMuted(group, true));
    }

    @Command(subcommands = {HelpCommand.class})
    public void unmute(@Parameters() String ... groups){
        Arrays.stream(groups).forEach(group -> api.group().setMuted(group, false));
    }

    @Command(subcommands = {HelpCommand.class})
    public void peek(@Parameters() String ... groups){
        var groupIdList = Arrays.asList(groups);
        List<com.dmoser.codyssey.bragi.snapcast.api.model.Group> activeGroups = getGroups(groups);
        System.out.println("Active Groups");
        activeGroups.stream()
                .filter(group->groupIdList.contains(group.name) || groupIdList.contains(group.id))
                .map(group -> GROUP_PEEK_STRING.formatted(
                        group.name,
                        group.id,
                        group.stream_id,
                        api.group().getVolume(group.id),
                        group.muted,
                        group.clients.stream().map(client->"name="+client.config.name).collect(Collectors.joining(","
                                ,"[","]"))))
                .forEach(System.out::println);

        System.out.println("Inactive Groups");
        api.group().getAllGroups()
                .stream()
                .filter(group->groupIdList.contains(group.name) || groupIdList.contains(group.id))
                .filter(g -> activeGroups.stream().noneMatch(group -> group.id.equals(g.id)))
                .map(group -> GROUP_PEEK_STRING.formatted(
                        group.name,
                        group.id,
                        group.stream_id,
                        api.group().getVolume(group.id),
                        group.muted,
                        group.clients.stream().map(client->"name="+client.config.name).collect(Collectors.joining(","
                                ,"[","]"))))
                .forEach(System.out::println);
    }

    @Command(subcommands = {HelpCommand.class})
    public void setClients(@Parameters() String group, @Parameters() String ... clients){
        api.group().setClients(group, Arrays.stream(clients).collect(Collectors.toSet()));
    }

    @Command(subcommands = {HelpCommand.class})
    public void setStream(@Parameters(description = "The stream to be played.") String stream,
                          @Parameters(description = "The groups for which the change should be applied to.") String ... groups){
        Arrays.stream(groups).forEach(group-> api.group().setStream(group, stream));
    }

    private List<com.dmoser.codyssey.bragi.snapcast.api.model.Group> getGroups(String ... names){
        if(names==null){
            return List.of();
        }
        var groupIdList = Arrays.asList(names);
        var groupList = api.group().getActiveGroups();
        return groupList.stream()
                .filter(group->groupIdList.contains(group.name) || groupIdList.contains(group.id))
                .toList();
    }

}