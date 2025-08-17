package com.justifi;

import akka.actor.typed.ActorSystem;
import akka.actor.typed.javadsl.Behaviors;
import com.justifi.actors.RootGuardian;
import com.typesafe.config.Config;
import com.typesafe.config.ConfigFactory;
import com.typesafe.config.ConfigParseOptions;
import com.typesafe.config.ConfigResolveOptions;
import com.justifi.http.HttpServer;

public class Main {
    public static void main(String[] args) {
        // Single node configuration - revert to one cluster
        ConfigParseOptions parseOptions = ConfigParseOptions.defaults().setAllowMissing(false);
        ConfigResolveOptions resolveOptions = ConfigResolveOptions.defaults();

        Config config = ConfigFactory.parseResources("application.conf", parseOptions).resolve(resolveOptions);
        
        // Start single node with HTTP server
        ActorSystem<Void> system = ActorSystem.create(
            Behaviors.setup(ctx -> RootGuardian.create()),
            "JustiFiSystem",
            config
        );
        HttpServer.startHttpServer(system);
    }
}
