package com.justifi;

import akka.actor.typed.ActorSystem;
import akka.actor.typed.javadsl.Behaviors;
import com.justifi.actors.RootGuardian;
import com.justifi.http.HttpServer;
import com.typesafe.config.Config;
import com.typesafe.config.ConfigFactory;
import com.typesafe.config.ConfigParseOptions;
import com.typesafe.config.ConfigResolveOptions;

public class MultiNodeMain {

    public static void main(String[] args) {
        System.out.println("🚀 MultiNodeMain starting with args: " + java.util.Arrays.toString(args));
        String nodeType = args.length > 0 ? args[0] : "both";
        System.out.println("🔧 Node type determined: " + nodeType);
        
        if ("node1".equals(nodeType)) {
            System.out.println("🎯 Starting Node 1 only...");
            startNode1();
        } else if ("node2".equals(nodeType)) {
            System.out.println("🎯 Starting Node 2 only...");
            startNode2();
        } else {
            System.out.println("🎯 Starting both nodes...");
            // Default: start both nodes in separate threads (for single terminal)
            startBothNodes();
        }
    }
    
    private static void startNode1() {
        try {
            System.out.println("🚀 Starting Node 1 (port 25520, HTTP 8080)...");
            
            // Explicitly load the configuration file
            ConfigParseOptions parseOptions = ConfigParseOptions.defaults().setAllowMissing(false);
            ConfigResolveOptions resolveOptions = ConfigResolveOptions.defaults();
            Config config1 = ConfigFactory.parseResources("application.conf", parseOptions).resolve(resolveOptions);
            
            // Debug: Print the configuration being used
            System.out.println("🔧 Node 1 Config Debug:");
            System.out.println("   Cluster port: " + config1.getString("akka.remote.artery.canonical.port"));
            System.out.println("   HTTP port: " + config1.getString("akka.http.server.bind-port"));
            System.out.println("   Seed nodes: " + config1.getStringList("akka.cluster.seed-nodes"));
            
            ActorSystem<Void> system1 = ActorSystem.create(
                Behaviors.setup(ctx -> RootGuardian.create()),
                "JustiFiSystem",
                config1
            );
            
            // Start HTTP server on node 1
            HttpServer.startHttpServer(system1);
            System.out.println("✅ Node 1 started successfully!");
            System.out.println("📡 Cluster port: 25520");
            System.out.println("🌐 HTTP server: http://localhost:8080");
            
        } catch (Exception e) {
            System.err.println("❌ Failed to start Node 1: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void startNode2() {
        try {
            System.out.println("🚀 Starting Node 2 (port 25521, HTTP 8081)...");
            
            // Clear any existing system properties that might interfere
            System.clearProperty("config.resource");
            System.clearProperty("akka.config.resource");
            System.clearProperty("akka.remote.artery.canonical.port");
            System.clearProperty("akka.http.server.bind-port");
            
            // Explicitly set system properties for Node 2
            System.setProperty("config.resource", "application2.conf");
            System.setProperty("akka.config.resource", "application2.conf");
            System.setProperty("akka.remote.artery.canonical.port", "25521");
            System.setProperty("akka.http.server.bind-port", "8081");
            
            // Explicitly load the configuration file with fallback
            ConfigParseOptions parseOptions = ConfigParseOptions.defaults().setAllowMissing(false);
            ConfigResolveOptions resolveOptions = ConfigResolveOptions.defaults();
            Config config2 = ConfigFactory.parseResources("application2.conf", parseOptions)
                .withFallback(ConfigFactory.systemProperties())
                .resolve(resolveOptions);
            
            // Debug: Print the configuration being used
            System.out.println("🔧 Node 2 Config Debug:");
            System.out.println("   Cluster port: " + config2.getString("akka.remote.artery.canonical.port"));
            System.out.println("   HTTP port: " + config2.getString("akka.http.server.bind-port"));
            System.out.println("   Seed nodes: " + config2.getStringList("akka.cluster.seed-nodes"));
            
            ActorSystem<Void> system2 = ActorSystem.create(
                Behaviors.setup(ctx -> RootGuardian.create()),
                "JustiFiSystem",
                config2
            );
            
            // Start HTTP server on node 2 (port 8081)
            HttpServer.startHttpServerWithVoidSystem(system2);
            System.out.println("✅ Node 2 started successfully!");
            System.out.println("📡 Cluster port: 25521");
            System.out.println("🌐 HTTP server: http://localhost:8081");
            
        } catch (Exception e) {
            System.err.println("❌ Failed to start Node 2: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private static void startBothNodes() {
        System.out.println("🚀 Starting JustiFi Cluster with 2 nodes...");
        
        // Start first node with application.conf (port 25520)
        Thread node1 = new Thread(() -> {
            try {
                ConfigParseOptions parseOptions = ConfigParseOptions.defaults().setAllowMissing(false);
                ConfigResolveOptions resolveOptions = ConfigResolveOptions.defaults();
                Config config1 = ConfigFactory.parseResources("application.conf", parseOptions).resolve(resolveOptions);
                
                ActorSystem<Void> system1 = ActorSystem.create(
                    Behaviors.setup(ctx -> RootGuardian.create()),
                    "JustiFiSystem",
                    config1
                );
                
                // Start HTTP server on node 1
                HttpServer.startHttpServer(system1);
                System.out.println("✅ Started Node 1 on port 25520 with HTTP server on port 8080");
                
            } catch (Exception e) {
                System.err.println("❌ Failed to start Node 1: " + e.getMessage());
                e.printStackTrace();
            }
        });

        // Start second node with application2.conf (port 25521)
        Thread node2 = new Thread(() -> {
            try {
                ConfigParseOptions parseOptions = ConfigParseOptions.defaults().setAllowMissing(false);
                ConfigResolveOptions resolveOptions = ConfigResolveOptions.defaults();
                Config config2 = ConfigFactory.parseResources("application2.conf", parseOptions).resolve(resolveOptions);
                
                ActorSystem<Void> system2 = ActorSystem.create(
                    Behaviors.setup(ctx -> RootGuardian.create()),
                    "JustiFiSystem",
                    config2
                );
                
                // Start HTTP server on node 2 (port 8081)
                HttpServer.startHttpServerWithVoidSystem(system2);
                System.out.println("✅ Started Node 2 on port 25521 with HTTP server on port 8081");
                
            } catch (Exception e) {
                System.err.println("❌ Failed to start Node 2: " + e.getMessage());
                e.printStackTrace();
            }
        });

        node1.start();
        
        // Wait a bit for node1 to start before starting node2
        try {
            Thread.sleep(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        node2.start();

        try {
            node1.join();
            node2.join();
        } catch (InterruptedException e) {
            System.err.println("Cluster startup interrupted");
            Thread.currentThread().interrupt();
        }
    }
}
