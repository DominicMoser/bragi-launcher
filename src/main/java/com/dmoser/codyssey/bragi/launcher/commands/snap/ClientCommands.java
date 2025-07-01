package com.dmoser.codyssey.bragi.launcher.commands.snap;

import com.dmoser.codyssey.bragi.launcher.service.SnapCastProvider;
import com.dmoser.codyssey.bragi.snapcast.api.Api;
import com.dmoser.codyssey.bragi.snapcast.api.Group;
import com.dmoser.codyssey.bragi.snapcast.api.Server;
import com.dmoser.codyssey.bragi.snapcast.api.model.group.Client;
import jdk.jfr.Description;
import picocli.CommandLine.*;

import java.util.Arrays;
import java.util.List;

@Command(name="client",
        subcommands = {HelpCommand.class},
        description = "Command for clients.")
public class ClientCommands implements Runnable{

    private Api api = SnapCastProvider.api();
    private static final String CLIENT_LS_STRING = "[name=%s, id=%s, group=%s]";
    private static final String CLIENT_LS_ALL_STRING = "[name=%s, id=%s, connected=%b, group=%s]";
    private static final String CLIENT_PEEK_STRING = "[name=%s, id=%s, latency=%d, volume=%d, muted=%b, connected=%b," +
            " group=%s]";

    @Override
    public void run() {
        ls(false);
    }

    @Command(subcommands = {HelpCommand.class})
    public void ls(@Option(names = {"-a", "--all"}, description = "Show disconnected clients to") boolean isConnected){
        if(isConnected){
            api.client().getAllClients()
                    .stream()
                    .map(client -> CLIENT_LS_ALL_STRING.formatted(client.config.name, client.id,
                            client.connected,getGroupName(client.id)))
                    .forEach(System.out::println);
            return;
        }
        api.client().getAllClients()
                .stream()
                .filter(client -> client.connected)
                .map(client -> CLIENT_LS_STRING.formatted(client.config.name, client.id,
                        getGroupName(client.id)))
                .forEach(System.out::println);

    }

    @Command(subcommands = {HelpCommand.class})
    public void rename(@Parameters()String from, @Parameters()String to){
        api.client().setName(from, to);
    }

    @Command(subcommands = {HelpCommand.class})
    public void peek(@Parameters()String ... clients){
        getClients(clients).stream()
                .map(client -> CLIENT_PEEK_STRING
                        .formatted(client.config,
                                client.id,
                                client.config.latency,
                                client.config.volume.percent(),
                                client.config.volume.muted(),
                                client.connected,
                                getGroupName(client.id)
                        )
                ).forEach(System.out::println);
    }

    @Command(subcommands = {HelpCommand.class})
    public void mute(@Parameters()String ... clients){
        Arrays.stream(clients).forEach(client -> api.client().setMuted(client, true));
    }

    @Command(subcommands = {HelpCommand.class})
    public void unmute(@Parameters()String ... clients){
        Arrays.stream(clients).forEach(client -> api.client().setMuted(client, false));

    }

    @Command(subcommands = {HelpCommand.class})
    public void setVolume(@Parameters() int volume, @Parameters()String ... clients){
        Arrays.stream(clients).forEach(client -> api.client().setVolume(client, volume));
    }

    @Command(subcommands = {HelpCommand.class})
    public void setLatency(@Parameters() int latency, @Parameters()String ... clients){
        Arrays.stream(clients).forEach(client -> api.client().setLatency(client, latency));
    }

    public List<Client> getClients(String ... names){
        if(names==null){
            return List.of();
        }
        var clientIdList = Arrays.asList(names);
        var clientList = api.client().getAllClients();
        return clientList.stream()
                .filter(client->clientIdList.contains(client.config.name) || clientIdList.contains(client.id))
                .toList();
    }

    private String getGroupName(String clientId){
        return api.group().getAllGroups()
                .stream()
                .filter(group -> group.clients.stream().anyMatch(c -> c.id.equals(clientId)))
                .map(group -> group.name)
                .findFirst()
                .orElse("");
    }

}

