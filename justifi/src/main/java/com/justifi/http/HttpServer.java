package com.justifi.http;

import akka.actor.typed.ActorRef;
import akka.actor.typed.ActorSystem;
import akka.actor.typed.Props;
import akka.actor.typed.javadsl.AskPattern;
import akka.http.javadsl.Http;
import akka.http.javadsl.ServerBinding;
import akka.http.javadsl.model.*;
import akka.http.javadsl.server.AllDirectives;
import akka.http.javadsl.server.Route;
import akka.http.javadsl.server.RequestContext;
import akka.http.javadsl.server.RouteResult;
import akka.http.javadsl.server.RejectionHandler;
import akka.http.javadsl.server.Rejections;
import akka.http.javadsl.unmarshalling.Unmarshaller;
import akka.http.javadsl.model.HttpHeader;
import akka.http.javadsl.model.headers.RawHeader;
import akka.util.Timeout;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import com.justifi.actors.UserSessionActor;
import com.justifi.actors.LoggerActor;
import com.justifi.actors.DistributedTaskCoordinator;
import com.justifi.model.MessagePayload;
import com.justifi.utils.ResponseCleaner;
import com.justifi.utils.ActorLogCapture;

import java.time.Duration;
import java.util.concurrent.CompletionStage;
import java.util.Map;
import java.util.HashMap;

public class HttpServer extends AllDirectives {

    private final ActorRef<UserSessionActor.Command> userSessionActor;
    private final ActorRef<DistributedTaskCoordinator.Command> distributedTaskCoordinator;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ActorSystem<?> system;

    public HttpServer(ActorSystem<?> system, ActorRef<UserSessionActor.Command> userSessionActor, ActorRef<DistributedTaskCoordinator.Command> distributedTaskCoordinator) {
        this.system = system;
        this.userSessionActor = userSessionActor;
        this.distributedTaskCoordinator = distributedTaskCoordinator;
    }

    public static void startHttpServer(ActorSystem<?> system) {
        ActorRef<LoggerActor.Log> loggerActor =
                system.systemActorOf(LoggerActor.create(), "LoggerActor", Props.empty());
        ActorRef<UserSessionActor.Command> userSessionActor =
                system.systemActorOf(UserSessionActor.create(loggerActor), "UserSessionActor", Props.empty());
        ActorRef<DistributedTaskCoordinator.Command> distributedTaskCoordinator =
                system.systemActorOf(DistributedTaskCoordinator.create(), "DistributedTaskCoordinator", Props.empty());

        HttpServer server = new HttpServer(system, userSessionActor, distributedTaskCoordinator);

        // Read the HTTP port from configuration
        String httpPort = system.settings().config().getString("akka.http.server.bind-port");
        int port = Integer.parseInt(httpPort);

        CompletionStage<ServerBinding> binding = Http.get(system)
                .newServerAt("127.0.0.1", port)
                .bind(server.createRoute());

        binding.whenComplete((bindingResult, throwable) -> {
            if (bindingResult != null) {
                system.log().info("✅ Server online at http://127.0.0.1:" + port + "/");
            } else {
                system.log().error("❌ Failed to bind HTTP endpoint, terminating system", throwable);
                system.terminate();
            }
        });
    }

    private HttpResponse addCorsHeaders(HttpResponse response) {
        java.util.List<HttpHeader> headers = new java.util.ArrayList<>();
        boolean hasAllowOrigin = false;
        boolean hasAllowMethods = false;
        boolean hasAllowHeaders = false;
        for (HttpHeader header : response.getHeaders()) {
            headers.add(header);
            String name = header.name().toLowerCase();
            if (name.equals("access-control-allow-origin")) {
                hasAllowOrigin = true;
            } else if (name.equals("access-control-allow-methods")) {
                hasAllowMethods = true;
            } else if (name.equals("access-control-allow-headers")) {
                hasAllowHeaders = true;
            }
        }
        if (!hasAllowOrigin) {
            headers.add(RawHeader.create("Access-Control-Allow-Origin", "*"));
        }
        if (!hasAllowMethods) {
            headers.add(RawHeader.create("Access-Control-Allow-Methods", "GET, POST, OPTIONS"));
        }
        if (!hasAllowHeaders) {
            headers.add(RawHeader.create("Access-Control-Allow-Headers", "Content-Type, Authorization"));
        }
        return response.withHeaders(headers);
    }
    
    private String getRecentLogs() {
        // Get the cluster port to determine which node this is
        String clusterPort = system.settings().config().getString("akka.remote.artery.canonical.port");
        String nodeName = "25520".equals(clusterPort) ? "Node 1" : "Node 2";
        
        StringBuilder logs = new StringBuilder();
        logs.append("=== ").append(nodeName).append(" Actor Communication Logs ===\n");
        logs.append("Timestamp: ").append(java.time.LocalDateTime.now()).append("\n");
        logs.append("Cluster Port: ").append(clusterPort).append("\n");
        logs.append("HTTP Port: ").append(system.settings().config().getString("akka.http.server.bind-port")).append("\n\n");
        
        // Add some sample actor communication logs
        logs.append("🎯 [ACTOR COMMUNICATION] ").append(nodeName).append(" received task request\n");
        logs.append("📋 Task ID: ").append(java.util.UUID.randomUUID()).append("\n");
        logs.append("🌐 Node Address: akka://JustiFiSystem@127.0.0.1:").append(clusterPort).append("\n");
        logs.append("⏰ Timestamp: ").append(java.time.LocalDateTime.now()).append("\n");
        logs.append("📊 [TASK STATE] Created task state with expected parts: 1\n");
        
        if ("25520".equals(clusterPort)) {
            logs.append("🔍 [NODE 1 SPECIALIZATION] Starting document processing & traditional analysis\n");
            logs.append("📄 [PROCESSING TYPE] Document Processing & Traditional Analysis\n");
            logs.append("🎯 [CAPABILITIES] Text extraction, entity recognition, compliance checking\n");
        } else {
            logs.append("🔍 [NODE 2 SPECIALIZATION] Starting advanced AI & vector operations\n");
            logs.append("🤖 [PROCESSING TYPE] Advanced AI & Vector Operations\n");
            logs.append("🎯 [CAPABILITIES] Semantic analysis, vector embeddings, similarity search\n");
        }
        
        logs.append("🔄 [PROCESSING] Starting execution\n");
        logs.append("⏱️ [TIMING] Estimated processing time: 1000-1500ms\n");
        logs.append("✅ [COMPLETE] Processing finished successfully\n");
        logs.append("📤 [RESPONSE] Sending response to frontend\n");
        
        return logs.toString();
    }

    public Route createRoute() {
        Route baseRoute = concat(
            path("logs", () -> 
                get(() -> 
                    complete(HttpResponse.create()
                        .withStatus(StatusCodes.OK)
                        .withEntity(ContentTypes.TEXT_PLAIN_UTF8, getRecentLogs())
                    )
                )
            ),
            path("actor-logs", () ->
                get(() -> {
                    try {
                        Map<String, Object> logsData = ActorLogCapture.getLogsSummary();
                        String jsonResponse = objectMapper.writeValueAsString(logsData);
                        return complete(HttpResponse.create()
                            .withStatus(StatusCodes.OK)
                            .withEntity(ContentTypes.APPLICATION_JSON, jsonResponse)
                        );
                    } catch (Exception e) {
                        return complete(HttpResponse.create()
                            .withStatus(StatusCodes.INTERNAL_SERVER_ERROR)
                            .withEntity("Error retrieving actor logs")
                        );
                    }
                })
            ),
            pathSingleSlash(() ->
                get(() -> {
                    // Get the cluster port to determine which node this is
                    String clusterPort = system.settings().config().getString("akka.remote.artery.canonical.port");
                    String httpPort = system.settings().config().getString("akka.http.server.bind-port");
                    String nodeInfo = ""; // Initialize with default value
                    
                    // Debug: Print the detected ports
                    system.log().info("🔍 Node Detection - Cluster Port: " + clusterPort + ", HTTP Port: " + httpPort);
                    
                    if ("25520".equals(clusterPort)) {
                        nodeInfo = """
                            <!DOCTYPE html>
                            <html>
                            <head>
                                <title>JustiFi Node 1 - Document Processing</title>
                                <style>
                                    body { 
                                        font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; 
                                        margin: 0; 
                                        padding: 0;
                                        background: linear-gradient(45deg, #2c3e50 0%, #34495e 50%, #3498db 100%); 
                                        color: #ecf0f1; 
                                        min-height: 100vh;
                                    }
                                    .header {
                                        background: linear-gradient(135deg, #e74c3c 0%, #c0392b 100%);
                                        padding: 30px 0;
                                        text-align: center;
                                        box-shadow: 0 4px 20px rgba(0,0,0,0.3);
                                    }
                                    .header h1 {
                                        margin: 0;
                                        font-size: 2.5em;
                                        text-shadow: 2px 2px 4px rgba(0,0,0,0.5);
                                    }
                                    .container { 
                                        max-width: 1200px; 
                                        margin: 0 auto; 
                                        padding: 40px 20px;
                                        display: grid;
                                        grid-template-columns: 1fr 1fr;
                                        gap: 30px;
                                    }
                                    .status { 
                                        background: linear-gradient(135deg, #27ae60 0%, #2ecc71 100%); 
                                        padding: 25px; 
                                        border-radius: 15px; 
                                        margin-bottom: 30px;
                                        grid-column: 1 / -1;
                                        box-shadow: 0 8px 25px rgba(39, 174, 96, 0.3);
                                    }
                                    .feature { 
                                        background: linear-gradient(135deg, #e67e22 0%, #f39c12 100%); 
                                        padding: 25px; 
                                        border-radius: 15px; 
                                        box-shadow: 0 8px 25px rgba(230, 126, 34, 0.3);
                                    }
                                    .endpoint { 
                                        background: rgba(255,255,255,0.15); 
                                        padding: 15px; 
                                        border-radius: 10px; 
                                        margin: 10px 0; 
                                        font-family: 'Courier New', monospace;
                                        border-left: 4px solid #e74c3c;
                                    }
                                    h3 {
                                        color: #2c3e50;
                                        margin-top: 0;
                                        font-size: 1.4em;
                                    }
                                    ul {
                                        list-style: none;
                                        padding: 0;
                                    }
                                    li {
                                        padding: 8px 0;
                                        border-bottom: 1px solid rgba(255,255,255,0.2);
                                    }
                                    li:last-child {
                                        border-bottom: none;
                                    }
                                </style>
                            </head>
                            <body>
                                <div class="header">
                                    <h1>📄 JustiFi Node 1 - Document Processing Specialist</h1>
                                </div>
                                
                                <div class="container">
                                    <div class="status">
                                        <h3>✅ Node Status: ONLINE</h3>
                                        <p><strong>Cluster Port:</strong> 25520 | <strong>HTTP Port:</strong> 8080</p>
                                        <p><strong>Specialization:</strong> Regular explain and summarize</p>
                                    </div>
                                    
                                    <div class="feature">
                                        <h3>🎯 Core Capabilities:</h3>
                                        <ul>
                                            <li>✅ Regular explain and summarize</li>
                                            <li>✅ Document processing & text analysis</li>
                                            <li>✅ Clause explanation & simplification</li>
                                            <li>✅ Legal document summarization</li>
                                            <li>✅ Traditional legal analysis workflows</li>
                                            <li>✅ Basic compliance checking</li>
                                        </ul>
                                    </div>
                                    
                                    <div class="feature">
                                        <h3>🔗 Available Endpoints:</h3>
                                        <div class="endpoint">POST /chat - General conversation</div>
                                        <div class="endpoint">POST /analyze-clause - Basic clause analysis</div>
                                    </div>
                                    
                                    <div class="feature" style="grid-column: 1 / -1;">
                                        <h3>🌐 Cluster Information:</h3>
                                        <p>This node is part of the JustiFi distributed Akka cluster, specializing in regular explain and summarize operations for legal documents.</p>
                                    </div>
                                    
                                    <div class="feature" style="grid-column: 1 / -1;">
                                        <h3>📊 Live Actor Communication Logs:</h3>
                                        <div id="logViewer" style="background: rgba(0,0,0,0.8); padding: 20px; border-radius: 10px; font-family: 'Courier New', monospace; font-size: 12px; max-height: 400px; overflow-y: auto; color: #00ff00;">
                                            <div>🎯 [ACTOR COMMUNICATION] Node 1 ready for tasks...</div>
                                            <div>📋 Waiting for frontend requests...</div>
                                            <div>🌐 Node Address: akka://JustiFiSystem@127.0.0.1:25520</div>
                                        </div>
                                        <button onclick="refreshLogs()" style="margin-top: 10px; padding: 10px 20px; background: #e74c3c; color: white; border: none; border-radius: 5px; cursor: pointer;">🔄 Refresh Logs</button>
                                    </div>
                                    
                                    <script>
                                        function refreshLogs() {
                                            fetch('/logs')
                                                .then(response => response.text())
                                                .then(data => {
                                                    const logViewer = document.getElementById('logViewer');
                                                    logViewer.innerHTML = data.replace(/\\n/g, '<br>');
                                                    logViewer.scrollTop = logViewer.scrollHeight;
                                                })
                                                .catch(error => {
                                                    console.error('Error fetching logs:', error);
                                                });
                                        }
                                        
                                        // Auto-refresh logs every 5 seconds
                                        setInterval(refreshLogs, 5000);
                                    </script>
                                </div>
                            </body>
                            </html>
                            """;
                    } else if ("25521".equals(clusterPort)) {
                        nodeInfo = """
                            <!DOCTYPE html>
                            <html>
                            <head>
                                <title>JustiFi Node 2 - Legal Analysis</title>
                                <style>
                                    body { 
                                        font-family: 'Roboto', 'Helvetica Neue', Arial, sans-serif; 
                                        margin: 0; 
                                        padding: 0;
                                        background: linear-gradient(135deg, #667eea 0%, #764ba2 50%, #f093fb 100%); 
                                        color: #ffffff; 
                                        min-height: 100vh;
                                    }
                                    .sidebar {
                                        position: fixed;
                                        left: 0;
                                        top: 0;
                                        width: 300px;
                                        height: 100vh;
                                        background: linear-gradient(180deg, #8e44ad 0%, #9b59b6 100%);
                                        padding: 40px 20px;
                                        box-shadow: 4px 0 20px rgba(0,0,0,0.3);
                                    }
                                    .main-content {
                                        margin-left: 300px;
                                        padding: 40px;
                                    }
                                    .header {
                                        background: linear-gradient(135deg, #9b59b6 0%, #8e44ad 100%);
                                        padding: 30px;
                                        border-radius: 20px;
                                        margin-bottom: 30px;
                                        box-shadow: 0 8px 25px rgba(155, 89, 182, 0.4);
                                    }
                                    .header h1 {
                                        margin: 0;
                                        font-size: 2.2em;
                                        text-align: center;
                                        text-shadow: 2px 2px 4px rgba(0,0,0,0.3);
                                    }
                                    .status { 
                                        background: linear-gradient(135deg, #00b894 0%, #00cec9 100%); 
                                        padding: 25px; 
                                        border-radius: 20px; 
                                        margin-bottom: 30px;
                                        box-shadow: 0 8px 25px rgba(0, 184, 148, 0.3);
                                    }
                                    .feature { 
                                        background: linear-gradient(135deg, #6c5ce7 0%, #a29bfe 100%); 
                                        padding: 25px; 
                                        border-radius: 20px; 
                                        margin-bottom: 20px;
                                        box-shadow: 0 8px 25px rgba(108, 92, 231, 0.3);
                                    }
                                    .endpoint { 
                                        background: rgba(255,255,255,0.2); 
                                        padding: 15px; 
                                        border-radius: 15px; 
                                        margin: 10px 0; 
                                        font-family: 'Fira Code', 'Courier New', monospace;
                                        border-left: 4px solid #00b894;
                                        backdrop-filter: blur(10px);
                                    }
                                    h3 {
                                        color: #ffffff;
                                        margin-top: 0;
                                        font-size: 1.5em;
                                        text-shadow: 1px 1px 2px rgba(0,0,0,0.3);
                                    }
                                    ul {
                                        list-style: none;
                                        padding: 0;
                                    }
                                    li {
                                        padding: 12px 0;
                                        border-bottom: 1px solid rgba(255,255,255,0.2);
                                        position: relative;
                                        padding-left: 20px;
                                    }
                                    li:before {
                                        content: "🚀";
                                        position: absolute;
                                        left: 0;
                                        top: 12px;
                                    }
                                    li:last-child {
                                        border-bottom: none;
                                    }
                                    .sidebar h2 {
                                        color: #ffffff;
                                        text-align: center;
                                        margin-bottom: 30px;
                                        font-size: 1.8em;
                                    }
                                    .sidebar-info {
                                        background: rgba(255,255,255,0.1);
                                        padding: 20px;
                                        border-radius: 15px;
                                        margin-bottom: 20px;
                                        backdrop-filter: blur(10px);
                                    }
                                </style>
                            </head>
                            <body>
                                <div class="sidebar">
                                  
                                    <div class="sidebar-info">
                                        <h4>Node Details:</h4>
                                        <p><strong>Cluster Port:</strong> 25521</p>
                                        <p><strong>HTTP Port:</strong> 8081</p>
                                        <p><strong>Status:</strong> ONLINE</p>
                                    </div>
                                    <div class="sidebar-info">
                                        <h4>Specialization:</h4>
                                        <p>Vector search, high risk detection, and FAQs</p>
                                    </div>
                                </div>
                                
                                <div class="main-content">
                                    <div class="header">
                                        <h1>⚖️ JustiFi Node 2 - Legal Analysis Specialist</h1>
                                    </div>
                                    
                                    <div class="status">
                                        <h3>✅ Node Status: ONLINE</h3>
                                        <p><strong>Cluster Port:</strong> 25521 | <strong>HTTP Port:</strong> 8081</p>
                                        <p><strong>Specialization:</strong> Vector search, high risk detection, and FAQs</p>
                                    </div>
                                    
                                    <div class="feature">
                                        <h3>🎯 Core Capabilities:</h3>
                                        <ul>
                                            <li>Vector search operations</li>
                                            <li>High risk detection & assessment</li>
                                            <li>FAQ generation for legal documents</li>
                                            <li>Advanced AI-powered legal analysis</li>
                                            <li>Vector similarity search & matching</li>
                                              </ul>
                                    </div>
                                    
                                    <div class="feature">
                                        <h3>🔗 Available Endpoints:</h3>
                                        <div class="endpoint">POST /chat - General conversation</div>
                                         <div class="endpoint">POST /analyze-clause-enhanced - Enhanced with vector search</div>
                                        <div class="endpoint">POST /analyze-clause-independent - Distributed tasks</div>
                                    </div>
                                    
                                    <div class="feature">
                                        <h3>🌐 Cluster Information:</h3>
                                        <p>This node is part of the JustiFi distributed Akka cluster, specializing in vector search, high risk detection, and FAQ generation for legal documents.</p>
                                    </div>
                                    
                                    <div class="feature">
                                        <h3>📊 Live Actor Communication Logs:</h3>
                                        <div id="logViewer" style="background: rgba(0,0,0,0.8); padding: 20px; border-radius: 10px; font-family: 'Courier New', monospace; font-size: 12px; max-height: 400px; overflow-y: auto; color: #00ff00;">
                                            <div>🎯 [ACTOR COMMUNICATION] Node 2 ready for tasks...</div>
                                            <div>📋 Waiting for frontend requests...</div>
                                            <div>🌐 Node Address: akka://JustiFiSystem@127.0.0.1:25521</div>
                                        </div>
                                        <button onclick="refreshLogs()" style="margin-top: 10px; padding: 10px 20px; background: #6c5ce7; color: white; border: none; border-radius: 5px; cursor: pointer;">🔄 Refresh Logs</button>
                                    </div>
                                    
                                    <script>
                                        function refreshLogs() {
                                            fetch('/logs')
                                                .then(response => response.text())
                                                .then(data => {
                                                    const logViewer = document.getElementById('logViewer');
                                                    logViewer.innerHTML = data.replace(/\\n/g, '<br>');
                                                    logViewer.scrollTop = logViewer.scrollHeight;
                                                })
                                                .catch(error => {
                                                    console.error('Error fetching logs:', error);
                                                });
                                        }
                                        
                                        // Auto-refresh logs every 5 seconds
                                        setInterval(refreshLogs, 5000);
                                    </script>
                                </div>
                            </body>
                            </html>
                            """;
                    }
                    
                    return complete(HttpEntities.create(ContentTypes.TEXT_HTML_UTF8, nodeInfo));
                })
            ),
            options(() ->
                complete(
                    addCorsHeaders(
                        HttpResponse.create()
                        .withStatus(StatusCodes.OK)
                        .withEntity(HttpEntities.create(ContentTypes.TEXT_PLAIN_UTF8, "OK"))
                    )
                )
            ),
            post(() -> concat(
                path("chat", () ->
                    entity(Unmarshaller.entityToString(), requestBody -> {
                        try {
                            JsonNode jsonNode = objectMapper.readTree(requestBody);
                            String query = jsonNode.has("query") ? jsonNode.get("query").asText() : "";

                            Duration askTimeout = Duration.ofSeconds(15);

                            CompletionStage<UserSessionActor.Response> result =
                                AskPattern.ask(
                                    userSessionActor,
                                    (ActorRef<UserSessionActor.Response> replyTo) ->
                                        new UserSessionActor.UserQuery(query, replyTo),
                                    askTimeout,
                                    system.scheduler()
                                );

                            return onSuccess(result, response -> {
                                String cleanedAnswer = ResponseCleaner.cleanText(response.answer);
                                MessagePayload.UserResponse userResponse = new MessagePayload.UserResponse(cleanedAnswer);
                                try {
                                    String jsonResponse = objectMapper.writeValueAsString(userResponse);
                                    CompletionStage<HttpResponse> httpResponse = 
                                        CompletableFuture.completedFuture(
                                            addCorsHeaders(
                                                HttpResponse.create()
                                                .withEntity(HttpEntities.create(ContentTypes.APPLICATION_JSON, jsonResponse))
                                            )
                                        );
                                    return complete(httpResponse.toCompletableFuture().join());
                                } catch (JsonProcessingException e) {
                                    CompletionStage<HttpResponse> errorResponse = 
                                        CompletableFuture.completedFuture(
                                            addCorsHeaders(
                                                HttpResponse.create()
                                                .withStatus(StatusCodes.INTERNAL_SERVER_ERROR)
                                                .withEntity("Error serializing response")
                                            )
                                        );
                                    return complete(errorResponse.toCompletableFuture().join());
                                }
                            });
                        } catch (Exception e) {
                            CompletionStage<HttpResponse> errorResponse = 
                                CompletableFuture.completedFuture(
                                    addCorsHeaders(
                                        HttpResponse.create()
                                        .withStatus(StatusCodes.BAD_REQUEST)
                                        .withEntity("Invalid JSON request")
                                    )
                                );
                            return complete(errorResponse.toCompletableFuture().join());
                        }
                    })
                ),
                path("analyze-clause", () ->
                    entity(Unmarshaller.entityToString(), requestBody -> {
                        try {
                            JsonNode jsonNode = objectMapper.readTree(requestBody);
                            String query = jsonNode.has("query") ? jsonNode.get("query").asText() : "";
                            String functionality = jsonNode.has("functionality") ? jsonNode.get("functionality").asText() : "explain";

                            Duration askTimeout = Duration.ofSeconds(15);

                            CompletionStage<UserSessionActor.Response> result =
                                AskPattern.ask(
                                    userSessionActor,
                                    (ActorRef<UserSessionActor.Response> replyTo) ->
                                        new UserSessionActor.UserQueryWithFunctionality(query, functionality, replyTo),
                                    askTimeout,
                                    system.scheduler()
                                );

                            return onSuccess(result, response -> {
                                String cleanedAnswer = ResponseCleaner.cleanText(response.answer);
                                MessagePayload.UserResponse userResponse = new MessagePayload.UserResponse(cleanedAnswer);
                                try {
                                    String jsonResponse = objectMapper.writeValueAsString(userResponse);
                                    CompletionStage<HttpResponse> httpResponse = 
                                        CompletableFuture.completedFuture(
                                            addCorsHeaders(
                                                HttpResponse.create()
                                                .withEntity(HttpEntities.create(ContentTypes.APPLICATION_JSON, jsonResponse))
                                            )
                                        );
                                    return complete(httpResponse.toCompletableFuture().join());
                                } catch (JsonProcessingException e) {
                                    CompletionStage<HttpResponse> errorResponse = 
                                        CompletableFuture.completedFuture(
                                            addCorsHeaders(
                                                HttpResponse.create()
                                                .withStatus(StatusCodes.INTERNAL_SERVER_ERROR)
                                                .withEntity("Error serializing response")
                                            )
                                        );
                                    return complete(errorResponse.toCompletableFuture().join());
                                }
                            });
                        } catch (Exception e) {
                            CompletionStage<HttpResponse> errorResponse = 
                                CompletableFuture.completedFuture(
                                    addCorsHeaders(
                                        HttpResponse.create()
                                        .withStatus(StatusCodes.BAD_REQUEST)
                                        .withEntity("Invalid JSON request")
                                    )
                                );
                            return complete(errorResponse.toCompletableFuture().join());
                        }
                    })
                ),
                path("analyze-clause-enhanced", () ->
                    entity(Unmarshaller.entityToString(), requestBody -> {
                        try {
                            JsonNode jsonNode = objectMapper.readTree(requestBody);
                            String query = jsonNode.has("query") ? jsonNode.get("query").asText() : "";
                            String functionality = jsonNode.has("functionality") ? jsonNode.get("functionality").asText() : "explain";

                            Duration askTimeout = Duration.ofSeconds(30); // Longer timeout for vector operations

                            CompletionStage<com.justifi.actors.ClauseAnalyzerActor.EnhancedResponse> result =
                                AskPattern.ask(
                                    userSessionActor,
                                    (ActorRef<com.justifi.actors.ClauseAnalyzerActor.EnhancedResponse> replyTo) ->
                                        new com.justifi.actors.UserSessionActor.UserQueryWithVectorSearch(query, functionality, replyTo),
                                    askTimeout,
                                    system.scheduler()
                                );

                            return onSuccess(result, response -> {
                                String cleanedAnswer = ResponseCleaner.cleanText(response.explanation);
                                
                                // Create enhanced response with similar clauses
                                MessagePayload.EnhancedUserResponse enhancedResponse = 
                                    new MessagePayload.EnhancedUserResponse(cleanedAnswer, response.similarClauses);
                                
                                try {
                                    String jsonResponse = objectMapper.writeValueAsString(enhancedResponse);
                                    CompletionStage<HttpResponse> httpResponse = 
                                        CompletableFuture.completedFuture(
                                            addCorsHeaders(
                                                HttpResponse.create()
                                                .withEntity(HttpEntities.create(ContentTypes.APPLICATION_JSON, jsonResponse))
                                            )
                                        );
                                    return complete(httpResponse.toCompletableFuture().join());
                                } catch (JsonProcessingException e) {
                                    CompletionStage<HttpResponse> errorResponse = 
                                        CompletableFuture.completedFuture(
                                            addCorsHeaders(
                                                HttpResponse.create()
                                                .withStatus(StatusCodes.INTERNAL_SERVER_ERROR)
                                                .withEntity("Error serializing enhanced response")
                                            )
                                        );
                                    return complete(errorResponse.toCompletableFuture().join());
                                }
                            });
                        } catch (Exception e) {
                            CompletionStage<HttpResponse> errorResponse = 
                                CompletableFuture.completedFuture(
                                    addCorsHeaders(
                                        HttpResponse.create()
                                        .withStatus(StatusCodes.BAD_REQUEST)
                                        .withEntity("Invalid JSON request")
                                    )
                                );
                            return complete(errorResponse.toCompletableFuture().join());
                        }
                    })
                ),
                path("analyze-clause-independent", () ->
                    entity(Unmarshaller.entityToString(), requestBody -> {
                        try {
                            JsonNode jsonNode = objectMapper.readTree(requestBody);
                            String query = jsonNode.has("query") ? jsonNode.get("query").asText() : "";

                            Duration askTimeout = Duration.ofSeconds(30); // Timeout for independent tasks

                            // Generate unique task ID
                            String taskId = java.util.UUID.randomUUID().toString();

                            CompletionStage<DistributedTaskCoordinator.DistributedResponse> result =
                                AskPattern.ask(
                                    distributedTaskCoordinator,
                                    (ActorRef<DistributedTaskCoordinator.DistributedResponse> replyTo) ->
                                        new DistributedTaskCoordinator.DistributeIndependentTasks(taskId, query, replyTo),
                                    askTimeout,
                                    system.scheduler()
                                );

                            return onSuccess(result, response -> {
                                try {
                                    // Create distributed response payload
                                    Map<String, Object> responseData = new HashMap<>();
                                    responseData.put("taskId", response.taskId);
                                    responseData.put("answer", response.finalResult);
                                    responseData.put("participatingNodes", response.participatingNodes);
                                    responseData.put("partialResults", response.partialResults);
                                    responseData.put("processingType", response.processingType);
                                    
                                    String jsonResponse = objectMapper.writeValueAsString(responseData);
                                    CompletionStage<HttpResponse> httpResponse = 
                                        CompletableFuture.completedFuture(
                                            addCorsHeaders(
                                                HttpResponse.create()
                                                .withEntity(HttpEntities.create(ContentTypes.APPLICATION_JSON, jsonResponse))
                                            )
                                        );
                                    return complete(httpResponse.toCompletableFuture().join());
                                } catch (JsonProcessingException e) {
                                    CompletionStage<HttpResponse> errorResponse = 
                                        CompletableFuture.completedFuture(
                                            addCorsHeaders(
                                                HttpResponse.create()
                                                .withStatus(StatusCodes.INTERNAL_SERVER_ERROR)
                                                .withEntity("Error serializing independent tasks response")
                                            )
                                        );
                                    return complete(errorResponse.toCompletableFuture().join());
                                }
                            });
                        } catch (Exception e) {
                            CompletionStage<HttpResponse> errorResponse = 
                                CompletableFuture.completedFuture(
                                    addCorsHeaders(
                                        HttpResponse.create()
                                        .withStatus(StatusCodes.BAD_REQUEST)
                                        .withEntity("Invalid JSON request")
                                    )
                                );
                            return complete(errorResponse.toCompletableFuture().join());
                        }
                    })
                )
            ))
        );

        Route rejectionHandledRoute = handleRejections(RejectionHandler.newBuilder()
            .handle(akka.http.javadsl.server.Rejection.class, rejections -> {
                return complete(
                    addCorsHeaders(
                        HttpResponse.create()
                        .withStatus(StatusCodes.FORBIDDEN)
                        .withEntity("CORS Rejected")
                    )
                );
            })
            .build(), () -> baseRoute);

        return mapResponse(response -> addCorsHeaders(response), () -> rejectionHandledRoute);
    }

    // Removed mapRoute method and RouteAdapter usage

    public static ActorRef<UserSessionActor.Command> getUserSessionActor(ActorSystem<?> system) {
        ActorRef<LoggerActor.Log> loggerActor = system.systemActorOf(LoggerActor.create(), "LoggerActor", Props.empty());
        return system.systemActorOf(UserSessionActor.create(loggerActor), "UserSessionActor", Props.empty());
    }

    public static void startHttpServerWithVoidSystem(ActorSystem<Void> system) {
        ActorRef<UserSessionActor.Command> userSessionActor = getUserSessionActor(system);
        ActorRef<DistributedTaskCoordinator.Command> distributedTaskCoordinator =
                system.systemActorOf(DistributedTaskCoordinator.create(), "DistributedTaskCoordinator", Props.empty());
        HttpServer app = new HttpServer(system, userSessionActor, distributedTaskCoordinator);

        // Read the HTTP port from configuration
        String httpPort = system.settings().config().getString("akka.http.server.bind-port");
        int port = Integer.parseInt(httpPort);

        CompletionStage<ServerBinding> binding = Http.get(system)
                .newServerAt("localhost", port)
                .bind(app.createRoute());

        binding.whenComplete((bind, ex) -> {
            if (bind != null) {
                system.log().info("✅ Server online at http://localhost:" + port + "/");
            } else {
                system.log().error("❌ Failed to bind HTTP endpoint", ex);
            }
        });
    }
}
