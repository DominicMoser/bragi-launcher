package com.dmoser.codyssey.bragi.launcher.commands;

import com.dmoser.codyssey.bragi.launcher.commands.snap.*;

import com.dmoser.codyssey.bragi.launcher.service.SnapCastProvider;
import com.dmoser.codyssey.bragi.snapcast.api.Api;
import com.dmoser.codyssey.bragi.snapcast.api.Server;
import picocli.CommandLine.*;

@Command(name="snp",
        subcommands = {
                GroupCommands.class,
                ClientCommands.class,
                StreamCommands.class,
                HelpCommand.class
        },
        description = "The snapserver api.")
public class SnapcastCommands implements Runnable{

    private Api api = SnapCastProvider.api();

    @Override
    public void run() {
        System.out.println("SnapcastApi Connected: " + api.isReady());
    }
}
