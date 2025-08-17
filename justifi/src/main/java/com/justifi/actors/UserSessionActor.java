package com.justifi.actors;

import akka.actor.typed.*;
import akka.actor.typed.javadsl.*;
import akka.cluster.Cluster;

import java.time.Duration;
import java.time.LocalDateTime;

public class UserSessionActor extends AbstractBehavior<UserSessionActor.Command> {

    public interface Command {}

    public static final class UserQuery implements Command {
        public final String query;
        public final ActorRef<UserSessionActor.Response> replyTo;

        public UserQuery(String query, ActorRef<UserSessionActor.Response> replyTo) {
            this.query = query;
            this.replyTo = replyTo;
        }
    }

    public static final class UserQueryWithFunctionality implements Command {
        public final String query;
        public final String functionality;
        public final ActorRef<UserSessionActor.Response> replyTo;

        public UserQueryWithFunctionality(String query, String functionality, ActorRef<UserSessionActor.Response> replyTo) {
            this.query = query;
            this.functionality = functionality;
            this.replyTo = replyTo;
        }
    }

    public static final class UserQueryWithVectorSearch implements Command {
        public final String query;
        public final String functionality;
        public final ActorRef<ClauseAnalyzerActor.EnhancedResponse> replyTo;

        public UserQueryWithVectorSearch(String query, String functionality, ActorRef<ClauseAnalyzerActor.EnhancedResponse> replyTo) {
            this.query = query;
            this.functionality = functionality;
            this.replyTo = replyTo;
        }
    }

    public static final class Response {
        public final String answer;

        public Response(String answer) {
            this.answer = answer;
        }
    }

    private final ActorRef<ClauseAnalyzerActor.Command> clauseAnalyzer;
    private final ActorRef<LoggerActor.Log> loggerActor;
    private final ActorRef<GeneralConversationActor.Command> generalConversationActor;
    private final String nodeId;
    private final String nodeNumber;

    public static Behavior<Command> create(ActorRef<LoggerActor.Log> loggerActor) {
        return Behaviors.setup(context -> new UserSessionActor(context, loggerActor));
    }

    private UserSessionActor(ActorContext<Command> context, ActorRef<LoggerActor.Log> loggerActor) {
        super(context);
        this.loggerActor = loggerActor;
        this.clauseAnalyzer = context.spawn(ClauseAnalyzerActor.create(), "ClauseAnalyzerActor");
        this.generalConversationActor = context.spawn(GeneralConversationActor.create(), "GeneralConversationActor");
        
        // Get cluster information for logging
        Cluster cluster = Cluster.get(context.getSystem());
        this.nodeId = cluster.selfMember().address().toString();
        this.nodeNumber = getNodeNumber();
        
        // Log actor startup
        String startupMsg = String.format("🚀 [ACTOR STARTUP] UserSessionActor started on Node %s (%s)", 
            nodeNumber, "1".equals(nodeNumber) ? "Document Processing & Traditional Analysis" : "Advanced AI & Vector Operations");
        context.getLog().info(startupMsg);
        loggerActor.tell(new LoggerActor.Log(startupMsg));
    }
    
    private String getNodeNumber() {
        if (nodeId.contains("25520")) return "1";
        if (nodeId.contains("25521")) return "2";
        return "Unknown";
    }

    @Override
    public Receive<Command> createReceive() {
        return newReceiveBuilder()
                .onMessage(UserQuery.class, this::onUserQuery)
                .onMessage(UserQueryWithFunctionality.class, this::onUserQueryWithFunctionality)
                .onMessage(UserQueryWithVectorSearch.class, this::onUserQueryWithVectorSearch)
                .build();
    }

    private Behavior<Command> onUserQuery(UserQuery msg) {
        String timestamp = LocalDateTime.now().toString();
        String requestId = java.util.UUID.randomUUID().toString().substring(0, 8);
        
        // Enhanced logging for actor communication tracking
        String logMsg = String.format("📨 [MESSAGE RECEIVED] Node %s - UserQuery | ID: %s | Time: %s | Query: %s", 
            nodeNumber, requestId, timestamp, msg.query);
        getContext().getLog().info(logMsg);
        loggerActor.tell(new LoggerActor.Log(logMsg));

        // Demonstrate tell pattern: send log message to LoggerActor (fire-and-forget)
        loggerActor.tell(new LoggerActor.Log(String.format("🔍 [TELL PATTERN] Node %s - Sending log to LoggerActor (fire-and-forget)", nodeNumber)));

        // First, check if this is a general conversation query
        ActorRef<GeneralConversationActor.Response> generalAdapter = getContext().messageAdapter(
                GeneralConversationActor.Response.class,
                generalResponse -> {
                    String responseTime = LocalDateTime.now().toString();
                    String responseLog = String.format("📤 [ASK PATTERN RESPONSE] Node %s - GeneralConversationActor response | ID: %s | Time: %s | IsLegal: %s", 
                        nodeNumber, requestId, responseTime, generalResponse.isLegalQuery);
                    getContext().getLog().info(responseLog);
                    loggerActor.tell(new LoggerActor.Log(responseLog));
                    
                    if (generalResponse.isLegalQuery) {
                        // If it's a legal query, forward to ClauseAnalyzerActor
                        String forwardLog = String.format("🔄 [FORWARD PATTERN] Node %s - Forwarding to ClauseAnalyzerActor | ID: %s | Time: %s", 
                            nodeNumber, requestId, responseTime);
                        getContext().getLog().info(forwardLog);
                        loggerActor.tell(new LoggerActor.Log(forwardLog));
                        
                        ActorRef<ClauseAnalyzerActor.Response> legalAdapter = getContext().messageAdapter(
                                ClauseAnalyzerActor.Response.class,
                                legalResponse -> {
                                    String finalTime = LocalDateTime.now().toString();
                                    String finalLog = String.format("✅ [FINAL RESPONSE] Node %s - Sending response to UI | ID: %s | Time: %s | Response Length: %d chars", 
                                        nodeNumber, requestId, finalTime, legalResponse.explanation.length());
                                    getContext().getLog().info(finalLog);
                                    loggerActor.tell(new LoggerActor.Log(finalLog));
                                    
                                    msg.replyTo.tell(new UserSessionActor.Response(legalResponse.explanation));
                                    return NoOp.INSTANCE;
                                });
                        clauseAnalyzer.tell(new ClauseAnalyzerActor.AnalyzeClause(msg.query, legalAdapter));
                    } else {
                        // If it's a general conversation, return the response directly
                        String directLog = String.format("✅ [DIRECT RESPONSE] Node %s - Sending general response to UI | ID: %s | Time: %s | Response Length: %d chars", 
                            nodeNumber, requestId, responseTime, generalResponse.answer.length());
                        getContext().getLog().info(directLog);
                        loggerActor.tell(new LoggerActor.Log(directLog));
                        
                        msg.replyTo.tell(new UserSessionActor.Response(generalResponse.answer));
                    }
                    return NoOp.INSTANCE;
                });

        // Demonstrate ask pattern: ask GeneralConversationActor first
        String askLog = String.format("❓ [ASK PATTERN] Node %s - Asking GeneralConversationActor | ID: %s | Time: %s", 
            nodeNumber, requestId, timestamp);
        getContext().getLog().info(askLog);
        loggerActor.tell(new LoggerActor.Log(askLog));
        
        generalConversationActor.tell(new GeneralConversationActor.GeneralQuery(msg.query, generalAdapter));

        return this;
    }

    private Behavior<Command> onUserQueryWithFunctionality(UserQueryWithFunctionality msg) {
        String timestamp = LocalDateTime.now().toString();
        String requestId = java.util.UUID.randomUUID().toString().substring(0, 8);
        
        // Enhanced logging for actor communication tracking
        String logMsg = String.format("📨 [MESSAGE RECEIVED] Node %s - UserQueryWithFunctionality | ID: %s | Time: %s | Functionality: %s | Query: %s", 
            nodeNumber, requestId, timestamp, msg.functionality, msg.query);
        getContext().getLog().info(logMsg);
        loggerActor.tell(new LoggerActor.Log(logMsg));

        // Demonstrate tell pattern: send log message to LoggerActor (fire-and-forget)
        loggerActor.tell(new LoggerActor.Log(String.format("🔍 [TELL PATTERN] Node %s - Sending log to LoggerActor (fire-and-forget)", nodeNumber)));

        // Create an adapter to convert ClauseAnalyzerActor.Response to UserSessionActor.Response and send to original replyTo
        ActorRef<ClauseAnalyzerActor.Response> adapter = getContext().messageAdapter(
                ClauseAnalyzerActor.Response.class,
                response -> {
                    String responseTime = LocalDateTime.now().toString();
                    String responseLog = String.format("✅ [ASK PATTERN RESPONSE] Node %s - ClauseAnalyzerActor response | ID: %s | Time: %s | Response Length: %d chars", 
                        nodeNumber, requestId, responseTime, response.explanation.length());
                    getContext().getLog().info(responseLog);
                    loggerActor.tell(new LoggerActor.Log(responseLog));
                    
                    // Demonstrate ask pattern: reply to original sender with response from ClauseAnalyzerActor
                    msg.replyTo.tell(new UserSessionActor.Response(response.explanation));
                    return NoOp.INSTANCE;
                });

        // Demonstrate forward pattern: forward message to ClauseAnalyzerActor preserving original sender via adapter
        String forwardLog = String.format("🔄 [FORWARD PATTERN] Node %s - Forwarding to ClauseAnalyzerActor | ID: %s | Time: %s", 
            nodeNumber, requestId, timestamp);
        getContext().getLog().info(forwardLog);
        loggerActor.tell(new LoggerActor.Log(forwardLog));
        
        clauseAnalyzer.tell(new ClauseAnalyzerActor.AnalyzeClauseWithFunctionality(msg.query, msg.functionality, adapter));

        return this;
    }

    private Behavior<Command> onUserQueryWithVectorSearch(UserQueryWithVectorSearch msg) {
        String timestamp = LocalDateTime.now().toString();
        String requestId = java.util.UUID.randomUUID().toString().substring(0, 8);
        
        // Enhanced logging for actor communication tracking
        String logMsg = String.format("📨 [MESSAGE RECEIVED] Node %s - UserQueryWithVectorSearch | ID: %s | Time: %s | Functionality: %s | Query: %s", 
            nodeNumber, requestId, timestamp, msg.functionality, msg.query);
        getContext().getLog().info(logMsg);
        loggerActor.tell(new LoggerActor.Log(logMsg));

        // Demonstrate tell pattern: send log message to LoggerActor (fire-and-forget)
        loggerActor.tell(new LoggerActor.Log(String.format("🔍 [TELL PATTERN] Node %s - Sending log to LoggerActor (fire-and-forget)", nodeNumber)));

        // Forward message directly to ClauseAnalyzerActor for vector-enhanced analysis
        String forwardLog = String.format("🔄 [FORWARD PATTERN] Node %s - Forwarding to ClauseAnalyzerActor for vector search | ID: %s | Time: %s", 
            nodeNumber, requestId, timestamp);
        getContext().getLog().info(forwardLog);
        loggerActor.tell(new LoggerActor.Log(forwardLog));
        
        clauseAnalyzer.tell(new ClauseAnalyzerActor.AnalyzeClauseWithSimilarity(msg.query, msg.functionality, msg.replyTo));

        return this;
    }

    private enum NoOp implements Command {
        INSTANCE
    }
}
