package com.dmoser.codyssey.bragi.launcher.commands.snap;

import com.dmoser.codyssey.bragi.launcher.service.SnapCastProvider;
import com.dmoser.codyssey.bragi.snapcast.api.Api;
import com.dmoser.codyssey.bragi.snapcast.api.Client;
import com.dmoser.codyssey.bragi.snapcast.api.Server;
import com.dmoser.codyssey.bragi.snapcast.api.Stream;
import picocli.CommandLine.*;

import java.util.Arrays;
import java.util.List;


@Command(name="stream")
public class StreamCommands implements Runnable{

    private static final String CLIENT_LS_STRING = "[name=%s, state=%s]";

    private Api api = SnapCastProvider.api();

    @Override
    public void run() {
        ls();
    }

    @Command(subcommands = {HelpCommand.class})
    public void ls(){
        api.stream().getAllStreams()
                .stream()
                .map(stream -> CLIENT_LS_STRING.formatted(stream.id, stream.status))
                .forEach(System.out::println);
    }

    @Command(subcommands = {HelpCommand.class})
    public void rm(@Parameters()String ... names){
        Arrays.stream(names).forEach(stream -> api.stream().removeStream(stream));
    }

    @Command(subcommands = {HelpCommand.class})
    public void add(@Parameters()String uri){
        api.stream().addStream(uri);
    }


}
