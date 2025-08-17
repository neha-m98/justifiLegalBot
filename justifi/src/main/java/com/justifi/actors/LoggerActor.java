package com.justifi.actors;

import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.*;
import akka.cluster.Cluster;

import java.time.LocalDateTime;

public class LoggerActor extends AbstractBehavior<LoggerActor.Log> {

    public static class Log {
        public final String message;
        public Log(String message) {
            this.message = message;
        }
    }

    public static Behavior<Log> create() {
        return Behaviors.setup(LoggerActor::new);
    }

    private final String nodeId;
    private final String nodeNumber;

    private LoggerActor(ActorContext<Log> context) {
        super(context);
        
        // Get cluster information for logging
        Cluster cluster = Cluster.get(context.getSystem());
        this.nodeId = cluster.selfMember().address().toString();
        this.nodeNumber = getNodeNumber();
        
        String startupMsg = String.format("📝 [LOGGER STARTUP] LoggerActor started on Node %s (%s) | Address: %s", 
            nodeNumber, "1".equals(nodeNumber) ? "Document Processing & Traditional Analysis" : "Advanced AI & Vector Operations", nodeId);
        context.getLog().info(startupMsg);
    }
    
    private String getNodeNumber() {
        if (nodeId.contains("25520")) return "1";
        if (nodeId.contains("25521")) return "2";
        return "Unknown";
    }

    @Override
    public Receive<Log> createReceive() {
        return newReceiveBuilder()
                .onMessage(Log.class, this::onLog)
                .build();
    }

    private Behavior<Log> onLog(Log log) {
        String timestamp = LocalDateTime.now().toString();
        String enhancedMessage = String.format("[%s] Node %s - %s", timestamp, nodeNumber, log.message);
        getContext().getLog().info(enhancedMessage);
        return this;
    }
}