package com.dmoser.codyssey.bragi.launcher;

import com.dmoser.codyssey.bragi.launcher.commands.PluginManagerCommands;
import com.dmoser.codyssey.bragi.launcher.commands.SnapcastCommands;
import com.dmoser.codyssey.bragi.launcher.service.SnapCastProvider;
import com.dmoser.codyssey.bragi.vidar.manager.PluginManager;
import org.fusesource.jansi.AnsiConsole;
import org.jline.builtins.Completers;
import org.jline.console.SystemRegistry;
import org.jline.console.impl.SystemRegistryImpl;
import org.jline.keymap.KeyMap;
import org.jline.reader.*;
import org.jline.reader.impl.DefaultParser;
import org.jline.reader.impl.completer.AggregateCompleter;
import org.jline.reader.impl.completer.ArgumentCompleter;
import org.jline.reader.impl.completer.NullCompleter;
import org.jline.reader.impl.completer.StringsCompleter;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.AttributedStringBuilder;
import org.jline.utils.AttributedStyle;
import org.jline.widget.TailTipWidgets;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.shell.jline3.PicocliCommands;
import picocli.shell.jline3.PicocliCommands.PicocliCommandsFactory;

import java.io.PrintWriter;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Example that demonstrates how to build an interactive shell with JLine3 and picocli.
 * This example requires JLine 3.16+ and picocli 4.4+.
 * <p>
 * The built-in {@code PicocliCommands.ClearScreen} command was introduced in picocli 4.6.
 * </p>
 */
public class Launcher {

    /**
     * Top-level command that just prints help.
     */
    @Command(name = "",
            subcommands = {PluginManagerCommands.class,
                    SnapcastCommands.class,
                    PicocliCommands.ClearScreen.class,
                    CommandLine.HelpCommand.class})

    static class CliCommands implements Runnable {
        PrintWriter out;

        CliCommands() {}

        public void setReader(LineReader reader){
            out = reader.getTerminal().writer();
        }

        CommandLine.Model.CommandSpec spec;

        public void run() {
            out.println(new CommandLine(this).getUsageMessage());
        }

        @Command(name = "quit", subcommands = {CommandLine.HelpCommand.class})
        public void quit(){
            System.out.println("Exit");
            System.exit(0);
        }

    }


    public static List<Completer> exitCompleter(String command) {
        List<Completer> completers = new ArrayList<>();
        completers.add(new ArgumentCompleter(
                NullCompleter.INSTANCE, new Completers.OptionCompleter(NullCompleter.INSTANCE, List.of(), 1)));
        return completers;
    }

    public static void main(String[] args) {

        PluginManager.get("Bragi");
        SnapCastProvider.api();

        AnsiConsole.systemInstall();
        System.out.println(ResourceReader.readFileFromResources("banner.txt"));


        try {
            Supplier<Path> workDir = () -> Paths.get(System.getProperty("user.dir"));
            // set up JLine built-in commands
            // set up picocli commands
            PicocliCommandsFactory factory = new PicocliCommandsFactory();

            CliCommands commands = new CliCommands();
            CommandLine cmd = new CommandLine(commands, factory);
            PicocliCommands picocliCommands = new PicocliCommands(cmd);

            Parser parser = new DefaultParser();
            try (Terminal terminal = TerminalBuilder.builder().build()) {
                SystemRegistry systemRegistry = new SystemRegistryImpl(parser, terminal, workDir, null);
                systemRegistry.setCommandRegistries(picocliCommands);
                systemRegistry.register("help", picocliCommands);
                //systemRegistry.register("exit", picocliCommands);

                LineReader reader = LineReaderBuilder.builder()
                        .terminal(terminal)
                        .completer(systemRegistry.completer())
                        .parser(parser)
                        .variable(LineReader.LIST_MAX, 50)   // max tab completion candidates
                        .build();

                commands.setReader(reader);
                factory.setTerminal(terminal);
                TailTipWidgets widgets = new TailTipWidgets(reader, systemRegistry::commandDescription, 5, TailTipWidgets.TipType.COMPLETER);
                widgets.enable();
                KeyMap<Binding> keyMap = reader.getKeyMaps().get("main");
                keyMap.bind(new Reference("tailtip-toggle"), KeyMap.alt("s"));

                AttributedStringBuilder sb = new AttributedStringBuilder();
                sb.append("bragi",AttributedStyle.DEFAULT.foreground(75, 230, 255));
                sb.append("> ", AttributedStyle.DEFAULT.foreground(75, 230, 255));

                String prompt = sb.toAnsi();
                String rightPrompt = null;

                // start the shell and process input until the user quits with Ctrl-D
                String line;
                while (true) {
                    try {
                        systemRegistry.cleanUp();
                        line = reader.readLine(prompt, rightPrompt, (MaskingCallback) null, null);
                        systemRegistry.execute(line);
                    } catch (UserInterruptException e) {
                        // Ignore
                    } catch (EndOfFileException e) {
                        return;
                    } catch (InterruptedException i){
                        break;
                    } catch (Exception e) {
                        systemRegistry.trace(e);
                    }
                }
            }
        } catch (Throwable t) {
            t.printStackTrace();
        } finally {
            AnsiConsole.systemUninstall();
        }
    }
}