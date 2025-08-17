package com.justifi;

import akka.actor.typed.ActorSystem;
import akka.actor.typed.javadsl.Behaviors;
import com.justifi.actors.RootGuardian;
import com.justifi.http.HttpServer;
import com.typesafe.config.Config;
import com.typesafe.config.ConfigFactory;
import com.typesafe.config.ConfigParseOptions;
import com.typesafe.config.ConfigResolveOptions;

public class Node2Main {
    public static void main(String[] args) {
        System.out.println("🚀 Node2Main starting...");
        try {
            System.out.println("🚀 Starting Node 2 (port 25521, HTTP 8081)...");
            
            // Clear any existing system properties that might interfere
            System.clearProperty("config.resource");
            System.clearProperty("akka.config.resource");
            System.clearProperty("akka.remote.artery.canonical.port");
            System.clearProperty("akka.http.server.bind-port");
            
            // Load configuration explicitly with proper fallback
            ConfigParseOptions parseOptions = ConfigParseOptions.defaults().setAllowMissing(false);
            ConfigResolveOptions resolveOptions = ConfigResolveOptions.defaults();
            Config config = ConfigFactory.parseResources("application2.conf", parseOptions)
                .withFallback(ConfigFactory.systemProperties())
                .resolve(resolveOptions);
            
            // Debug: Print the configuration being used
            System.out.println("🔧 Node 2 Config Debug:");
            System.out.println("   Cluster port: " + config.getString("akka.remote.artery.canonical.port"));
            System.out.println("   HTTP port: " + config.getString("akka.http.server.bind-port"));
            System.out.println("   Seed nodes: " + config.getStringList("akka.cluster.seed-nodes"));
            
            ActorSystem<Void> system = ActorSystem.create(
                Behaviors.setup(ctx -> RootGuardian.create()),
                "JustiFiSystem",
                config
            );
            
            // Start HTTP server on node 2 (port 8081)
            HttpServer.startHttpServerWithVoidSystem(system);
            System.out.println("✅ Node 2 started successfully!");
            System.out.println("📡 Cluster port: 25521");
            System.out.println("🌐 HTTP server: http://localhost:8081");
        } catch (Exception e) {
            System.err.println("❌ Failed to start Node 2: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
