package com.dmoser.codyssey.bragi.vidar;

import com.dmoser.codyssey.bragi.vidar.manager.Plugin;
import com.dmoser.codyssey.bragi.vidar.manager.PluginManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Main class, only for testing purpose.
 */
public class main {
    private static final Logger log = LogManager.getLogger(main.class);

    /**
     * Default constructor is private, because all methods in main are static.
     */
    public main() {

    }

    /**
     * Main method. Runs the test procedure.
     *
     * @param args Not used
     * @throws InterruptedException Needed because of the sleep in the end.
     */
    public static void main(String[] args) throws InterruptedException {
        var plm = PluginManager.get("Hello");
        plm.getPluginNames().forEach(System.out::println);
        Plugin server = plm.getPlugin("ExamplePlugin");
        //server.start();
        Plugin client = plm.getPlugin("snapclient");
        //client.start();
        plm.addGitPlugin("git@github.com:DominicMoser/bragi-plugin-radio.git");
        while (true) {
            plm.updateGitPlugins();
            Thread.sleep(100);

        }
    }


}
