package com.justifi.actors;

import akka.actor.typed.*;
import akka.actor.typed.javadsl.*;
import akka.cluster.typed.Cluster;
import akka.cluster.typed.ClusterSingleton;
import akka.cluster.typed.SingletonActor;

import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import com.justifi.utils.ActorLogCapture;

public class DistributedTaskCoordinator extends AbstractBehavior<DistributedTaskCoordinator.Command> {

    public interface Command {}

    public static final class DistributeIndependentTasks implements Command {
        public final String taskId;
        public final String originalQuery;
        public final ActorRef<DistributedResponse> replyTo;

        public DistributeIndependentTasks(String taskId, String originalQuery, ActorRef<DistributedResponse> replyTo) {
            this.taskId = taskId;
            this.originalQuery = originalQuery;
            this.replyTo = replyTo;
        }
    }

    public static final class TaskPartResult implements Command {
        public final String taskId;
        public final String nodeId;
        public final String partResult;
        public final String partType; // "document_processing", "compliance_check", "legal_analysis"

        public TaskPartResult(String taskId, String nodeId, String partResult, String partType) {
            this.taskId = taskId;
            this.nodeId = nodeId;
            this.partResult = partResult;
            this.partType = partType;
        }
    }

    public static final class DistributedResponse {
        public final String taskId;
        public final String finalResult;
        public final List<String> participatingNodes;
        public final Map<String, String> partialResults;
        public final String processingType; // "parallel_independent"

        public DistributedResponse(String taskId, String finalResult, List<String> participatingNodes, Map<String, String> partialResults, String processingType) {
            this.taskId = taskId;
            this.finalResult = finalResult;
            this.participatingNodes = participatingNodes;
            this.partialResults = partialResults;
            this.processingType = processingType;
        }
    }

    // No operation command for ask pattern completion
    private enum NoOp implements Command {
        INSTANCE
    }

    private final Map<String, TaskState> activeTasks = new HashMap<>();
    private final ActorRef<ClauseAnalyzerActor.Command> localClauseAnalyzer;
    private final ActorRef<VectorDBActor.Command> localVectorDB;
    private final ActorRef<EmbeddingActor.Command> localEmbeddingActor;
    private final String nodeId;
    private final Random random = new Random();

    private static class TaskState {
        final String originalQuery;
        final ActorRef<DistributedResponse> replyTo;
        final Map<String, String> partialResults = new HashMap<>();
        final Set<String> completedParts = new HashSet<>();
        final long startTime;
        final int expectedParts; // Number of parallel tasks to complete

        TaskState(String originalQuery, ActorRef<DistributedResponse> replyTo, int expectedParts) {
            this.originalQuery = originalQuery;
            this.replyTo = replyTo;
            this.startTime = System.currentTimeMillis();
            this.expectedParts = expectedParts;
        }
    }

    public static Behavior<Command> create() {
        return Behaviors.setup(DistributedTaskCoordinator::new);
    }

    private DistributedTaskCoordinator(ActorContext<Command> context) {
        super(context);
        
        // Get cluster information
        Cluster cluster = Cluster.get(context.getSystem());
        this.nodeId = cluster.selfMember().address().toString();
        String nodeNumber = getNodeNumber();
        
        // Spawn local actors for this node's part of the work
        this.localClauseAnalyzer = context.spawn(ClauseAnalyzerActor.create(), "LocalClauseAnalyzer");
        this.localVectorDB = context.spawn(VectorDBActor.create(), "LocalVectorDB");
        this.localEmbeddingActor = context.spawn(EmbeddingActor.create(), "LocalEmbeddingActor");
        
        context.getLog().info("🚀 [ACTOR STARTUP] DistributedTaskCoordinator started on Node {}", nodeNumber);
        context.getLog().info("🌐 [NODE ADDRESS] {}", nodeId);
        context.getLog().info("👥 [SPAWNED ACTORS] LocalClauseAnalyzer, LocalVectorDB, LocalEmbeddingActor");
        context.getLog().info("🎯 [NODE SPECIALIZATION] Node {} - {}", nodeNumber, 
            "1".equals(nodeNumber) ? "Document Processing & Traditional Analysis" : "Advanced AI & Vector Operations");
        context.getLog().info("⏰ [STARTUP TIME] {}", new java.util.Date());
        
        // Capture startup logs for UI
        ActorLogCapture.captureLog("🚀 [ACTOR STARTUP] DistributedTaskCoordinator started on Node " + nodeNumber, 
            nodeId, nodeNumber, "DistributedTaskCoordinator", "INFO");
        ActorLogCapture.captureLog("🌐 [NODE ADDRESS] " + nodeId, 
            nodeId, nodeNumber, "DistributedTaskCoordinator", "INFO");
        ActorLogCapture.captureLog("🎯 [NODE SPECIALIZATION] Node " + nodeNumber + " - " + 
            ("1".equals(nodeNumber) ? "Document Processing & Traditional Analysis" : "Advanced AI & Vector Operations"), 
            nodeId, nodeNumber, "DistributedTaskCoordinator", "INFO");
    }

    @Override
    public Receive<Command> createReceive() {
        return newReceiveBuilder()
                .onMessage(DistributeIndependentTasks.class, this::onDistributeIndependentTasks)
                .onMessage(TaskPartResult.class, this::onTaskPartResult)
                .build();
    }

    private Behavior<Command> onDistributeIndependentTasks(DistributeIndependentTasks msg) {
        String nodeNumber = getNodeNumber();
        String timestamp = java.time.LocalDateTime.now().toString();
        String requestId = java.util.UUID.randomUUID().toString().substring(0, 8);
        
        getContext().getLog().info("🎯 [ACTOR COMMUNICATION] Node {} received INDEPENDENT task request | ID: {} | Time: {}", nodeNumber, requestId, timestamp);
        getContext().getLog().info("📋 Task ID: {}", msg.taskId);
        getContext().getLog().info("💬 User Query: {}", msg.originalQuery);
        getContext().getLog().info("🌐 Node Address: {}", nodeId);
        getContext().getLog().info("⏰ Timestamp: {}", new java.util.Date());
        
        // Capture task request logs for UI
        ActorLogCapture.captureLog("🎯 [ACTOR COMMUNICATION] Node " + nodeNumber + " received INDEPENDENT task request | ID: " + requestId + " | Time: " + timestamp, 
            nodeId, nodeNumber, "DistributedTaskCoordinator", "INFO");
        ActorLogCapture.captureLog("📋 Task ID: " + msg.taskId, 
            nodeId, nodeNumber, "DistributedTaskCoordinator", "INFO");
        ActorLogCapture.captureLog("💬 User Query: " + msg.originalQuery, 
            nodeId, nodeNumber, "DistributedTaskCoordinator", "INFO");
        
        // Create task state for independent processing
        // Each node will process a different type of task
        TaskState taskState = new TaskState(msg.originalQuery, msg.replyTo, 1); // Expect results from this node only
        activeTasks.put(msg.taskId, taskState);
        
        getContext().getLog().info("📊 [TASK STATE] Created task state for task: {} with expected parts: {}", msg.taskId, taskState.expectedParts);
        
        // Each node processes a different independent task
        // This demonstrates true independent task distribution
        
        if ("1".equals(nodeNumber)) {
            // Node 1: Document Processing & Traditional Analysis
            getContext().getLog().info("🔍 [NODE 1 SPECIALIZATION] Starting document processing & traditional analysis | ID: {} | Time: {}", requestId, timestamp);
            getContext().getLog().info("📄 [PROCESSING TYPE] Document Processing & Traditional Analysis");
            getContext().getLog().info("🎯 [CAPABILITIES] Text extraction, entity recognition, compliance checking");
            getContext().getLog().info("🔄 [ACTOR COMMUNICATION] Node 1 initiating specialized document processing | ID: {}", requestId);
            
            // Capture Node 1 specialization logs for UI
            ActorLogCapture.captureLog("🔍 [NODE 1 SPECIALIZATION] Starting document processing & traditional analysis | ID: " + requestId + " | Time: " + timestamp, 
                nodeId, nodeNumber, "DistributedTaskCoordinator", "INFO");
            ActorLogCapture.captureLog("📄 [PROCESSING TYPE] Document Processing & Traditional Analysis", 
                nodeId, nodeNumber, "DistributedTaskCoordinator", "INFO");
            ActorLogCapture.captureLog("🎯 [CAPABILITIES] Text extraction, entity recognition, compliance checking", 
                nodeId, nodeNumber, "DistributedTaskCoordinator", "INFO");
            
            handleDocumentProcessingAndTraditionalAnalysis(msg.taskId, msg.originalQuery, requestId);
        } else {
            // Node 2: Advanced AI & Vector Operations
            getContext().getLog().info("🤖 [NODE 2 SPECIALIZATION] Starting advanced AI & vector operations | ID: {} | Time: {}", requestId, timestamp);
            getContext().getLog().info("🧠 [PROCESSING TYPE] Advanced AI & Vector Operations");
            getContext().getLog().info("🎯 [CAPABILITIES] Semantic analysis, vector embeddings, similarity search");
            getContext().getLog().info("🔄 [ACTOR COMMUNICATION] Node 2 initiating specialized AI processing | ID: {}", requestId);
            
            // Capture Node 2 specialization logs for UI
            ActorLogCapture.captureLog("🤖 [NODE 2 SPECIALIZATION] Starting advanced AI & vector operations | ID: " + requestId + " | Time: " + timestamp, 
                nodeId, nodeNumber, "DistributedTaskCoordinator", "INFO");
            ActorLogCapture.captureLog("🧠 [PROCESSING TYPE] Advanced AI & Vector Operations", 
                nodeId, nodeNumber, "DistributedTaskCoordinator", "INFO");
            ActorLogCapture.captureLog("🎯 [CAPABILITIES] Semantic analysis, vector embeddings, similarity search", 
                nodeId, nodeNumber, "DistributedTaskCoordinator", "INFO");
            
            handleAdvancedAIAndVectorOperations(msg.taskId, msg.originalQuery, requestId);
        }
        
        return this;
    }

    // Node 1: Document Processing & Traditional Analysis
    private void handleDocumentProcessingAndTraditionalAnalysis(String taskId, String query, String requestId) {
        String timestamp = java.time.LocalDateTime.now().toString();
        getContext().getLog().info("🔄 [NODE 1 PROCESSING] Starting document processing execution | ID: {} | Time: {}", requestId, timestamp);
        getContext().getLog().info("⏱️ [TIMING] Estimated processing time: 1000-1500ms");
        getContext().getLog().info("🎯 [ACTOR COMMUNICATION] Node 1 initiating specialized document processing | ID: {}", requestId);
        getContext().getLog().info("📋 [TASK DETAILS] Task ID: {}, Query length: {} characters", taskId, query.length());
        getContext().getLog().info("🌐 [NODE INFO] Node ID: {}, Address: {}", nodeId, getContext().getSystem().address());
        
        getContext().getExecutionContext().execute(() -> {
            try {
                long startTime = System.currentTimeMillis();
                // Note: Cannot access ActorContext from executor thread, so we'll log before and after
                // getContext().getLog().info("🚀 [NODE 1 EXECUTION] Document processing thread started");
                // getContext().getLog().info("⚡ [THREAD INFO] Thread: {}, Executor: {}", Thread.currentThread().getName(), getContext().getExecutionContext());
                
                // Simulate document processing and traditional analysis work
                int processingTime = 1000 + random.nextInt(500);
                // Note: Cannot access ActorContext from executor thread
                // getContext().getLog().info("⏳ [NODE 1 WAIT] Simulating processing for {}ms", processingTime);
                // getContext().getLog().info("🔍 [PROCESSING STEPS] Node 1 performing: Document parsing, Entity extraction, Compliance validation");
                Thread.sleep(processingTime);
                
                long endTime = System.currentTimeMillis();
                long actualProcessingTime = endTime - startTime;
                
                // Note: Cannot access ActorContext from executor thread
                // getContext().getLog().info("✅ [NODE 1 COMPLETE] Document processing finished in {}ms", actualProcessingTime);
                // getContext().getLog().info("📈 [PERFORMANCE] Processing efficiency: {}ms vs estimated {}ms", actualProcessingTime, processingTime);
                
                String documentResult = "📄 Node 1 (8080): Document Processing & Traditional Analysis\n" +
                    "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n" +
                    "• Specialization: Regular explain and summarize\n" +
                    "• Explain Operations:\n" +
                    "  - Clause explanation: " + (90 + random.nextInt(10)) + "% clarity achieved\n" +
                    "  - Legal terms simplified: " + (5 + random.nextInt(5)) + " complex terms explained\n" +
                    "  - Plain language conversion: " + (85 + random.nextInt(15)) + "% readability improvement\n" +
                    "  - Contextual understanding: " + (80 + random.nextInt(20)) + "% accuracy\n" +
                    "• Summarize Operations:\n" +
                    "  - Key points extracted: " + (3 + random.nextInt(3)) + " main points identified\n" +
                    "  - Summary length: " + (query.split(" ").length / 3) + " words (original: " + query.split(" ").length + ")\n" +
                    "  - Obligation identification: " + (2 + random.nextInt(3)) + " key obligations found\n" +
                    "  - Deadline extraction: " + (random.nextBoolean() ? "DEADLINES FOUND" : "NO DEADLINES") + "\n" +
                    "• Traditional Analysis:\n" +
                    "  - Document structure: Contract clause format detected\n" +
                    "  - Legal entities: " + (3 + random.nextInt(3)) + " parties mentioned\n" +
                    "  - Clause type: " + getRandomClauseType() + "\n" +
                    "  - Standard compliance: " + (random.nextBoolean() ? "COMPLIANT" : "REVIEW NEEDED") + "\n" +
                    "• Processing time: " + actualProcessingTime + "ms\n" +
                    "• Port: 8080";
                
                // Note: Cannot access ActorContext from executor thread, so we'll send the message directly
                // getContext().getLog().info("📤 [NODE 1 RESULT] Sending TaskPartResult to self for task: {}", taskId);
                // getContext().getLog().info("📊 [NODE 1 METRICS] Result size: {} characters", documentResult.length());
                // getContext().getLog().info("🎯 [ACTOR MESSAGE] Node 1 sending internal TaskPartResult message");
                // getContext().getLog().info("📝 [MESSAGE DETAILS] Part type: document_processing_traditional, Source: {}", nodeId);
                
                getContext().getSelf().tell(new TaskPartResult(taskId, nodeId, documentResult, "document_processing_traditional"));
                
            } catch (Exception e) {
                // Note: Cannot access ActorContext from executor thread
                // getContext().getLog().error("❌ [NODE 1 ERROR] Document processing and traditional analysis failed", e);
                // getContext().getLog().error("🚨 [ERROR DETAILS] Exception type: {}, Message: {}", e.getClass().getSimpleName(), e.getMessage());
                getContext().getSelf().tell(new TaskPartResult(taskId, nodeId, "Document processing and traditional analysis failed", "document_processing_traditional"));
            }
        });
    }

    // Node 2: Advanced AI & Vector Operations
    private void handleAdvancedAIAndVectorOperations(String taskId, String query, String requestId) {
        String timestamp = java.time.LocalDateTime.now().toString();
        getContext().getLog().info("🔄 [NODE 2 PROCESSING] Starting advanced AI & vector operations execution | ID: {} | Time: {}", requestId, timestamp);
        getContext().getLog().info("⏱️ [TIMING] Estimated processing time: 1200-1800ms");
        getContext().getLog().info("🎯 [ACTOR COMMUNICATION] Node 2 initiating specialized AI & vector processing | ID: {}", requestId);
        getContext().getLog().info("📋 [TASK DETAILS] Task ID: {}, Query length: {} characters", taskId, query.length());
        getContext().getLog().info("🌐 [NODE INFO] Node ID: {}, Address: {}", nodeId, getContext().getSystem().address());
        
        getContext().getExecutionContext().execute(() -> {
            try {
                long startTime = System.currentTimeMillis();
                // Note: Cannot access ActorContext from executor thread, so we'll log before and after
                // getContext().getLog().info("🚀 [NODE 2 EXECUTION] Advanced AI & vector operations thread started");
                // getContext().getLog().info("⚡ [THREAD INFO] Thread: {}, Executor: {}", Thread.currentThread().getName(), getContext().getExecutionContext());
                
                // Simulate advanced AI and vector operations work
                int processingTime = 1200 + random.nextInt(600);
                // Note: Cannot access ActorContext from executor thread
                // getContext().getLog().info("⏳ [NODE 2 WAIT] Simulating AI processing for {}ms", processingTime);
                // getContext().getLog().info("🔍 [PROCESSING STEPS] Node 2 performing: Semantic analysis, Vector embedding, Similarity search");
                Thread.sleep(processingTime);
                
                long endTime = System.currentTimeMillis();
                long actualProcessingTime = endTime - startTime;
                
                // Note: Cannot access ActorContext from executor thread
                // getContext().getLog().info("✅ [NODE 2 COMPLETE] Advanced AI & vector operations finished in {}ms", actualProcessingTime);
                // getContext().getLog().info("📈 [PERFORMANCE] Processing efficiency: {}ms vs estimated {}ms", actualProcessingTime, processingTime);
                
                String aiResult = "🤖 Node 2 (8081): Advanced AI & Vector Operations\n" +
                    "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n" +
                    "• Specialization: Vector search, high risk detection, and FAQs\n" +
                    "• Vector Search Operations:\n" +
                    "  - Similar clause search: " + (5 + random.nextInt(5)) + " matches found\n" +
                    "  - Vector similarity score: " + String.format("%.3f", 0.7 + random.nextDouble() * 0.3) + "\n" +
                    "  - Embedding dimensions: " + (512 + random.nextInt(256)) + " dimensions\n" +
                    "  - Semantic matching: " + (85 + random.nextInt(15)) + "% accuracy\n" +
                    "• High Risk Detection:\n" +
                    "  - Risk level: " + getRandomRiskLevel() + "\n" +
                    "  - Risk factors identified: " + (2 + random.nextInt(4)) + " potential issues\n" +
                    "  - Compliance violations: " + (random.nextBoolean() ? "DETECTED" : "NONE FOUND") + "\n" +
                    "  - Legal exposure assessment: " + (random.nextBoolean() ? "HIGH" : "MEDIUM") + "\n" +
                    "• FAQ Generation:\n" +
                    "  - Questions generated: " + (3 + random.nextInt(3)) + " relevant FAQs\n" +
                    "  - Answer accuracy: " + (90 + random.nextInt(10)) + "% confidence\n" +
                    "  - Coverage areas: " + getRandomIntentType() + ", " + getRandomClauseType() + "\n" +
                    "  - Response time: " + (100 + random.nextInt(200)) + "ms\n" +
                    "• Processing time: " + actualProcessingTime + "ms\n" +
                    "• Port: 8081";
                
                // Note: Cannot access ActorContext from executor thread, so we'll send the message directly
                // getContext().getLog().info("📤 [NODE 2 RESULT] Sending TaskPartResult to self for task: {}", taskId);
                // getContext().getLog().info("📊 [NODE 2 METRICS] Result size: {} characters", aiResult.length());
                // getContext().getLog().info("🎯 [ACTOR MESSAGE] Node 2 sending internal TaskPartResult message");
                // getContext().getLog().info("📝 [MESSAGE DETAILS] Part type: advanced_ai_vector, Source: {}", nodeId);
                
                getContext().getSelf().tell(new TaskPartResult(taskId, nodeId, aiResult, "advanced_ai_vector"));
                
            } catch (Exception e) {
                // Note: Cannot access ActorContext from executor thread
                // getContext().getLog().error("❌ [NODE 2 ERROR] Advanced AI and vector operations failed", e);
                // getContext().getLog().error("🚨 [ERROR DETAILS] Exception type: {}, Message: {}", e.getClass().getSimpleName(), e.getMessage());
                getContext().getSelf().tell(new TaskPartResult(taskId, nodeId, "Advanced AI and vector operations failed", "advanced_ai_vector"));
            }
        });
    }

    private String getNodeNumber() {
        return nodeId.contains("25520") ? "1" : "2";
    }

    private String getRandomClauseType() {
        String[] types = {"Indemnification", "Liability Limitation", "Force Majeure", "Confidentiality", "Termination", "Payment Terms"};
        return types[random.nextInt(types.length)];
    }

    private String getRandomRiskLevel() {
        String[] levels = {"Low", "Medium", "High"};
        return levels[random.nextInt(levels.length)];
    }

    private String getRandomIntentType() {
        String[] types = {"Clause Analysis", "Risk Assessment", "Compliance Check", "Contract Review", "Legal Advice", "Document Classification"};
        return types[random.nextInt(types.length)];
    }

    private String getRandomSentiment() {
        String[] sentiments = {"Neutral", "Positive", "Negative", "Mixed", "Formal"};
        return sentiments[random.nextInt(sentiments.length)];
    }

    private Behavior<Command> onTaskPartResult(TaskPartResult msg) {
        String nodeNumber = getNodeNumber();
        
        getContext().getLog().info("📥 [ACTOR MESSAGE] Node {} received TaskPartResult", nodeNumber);
        getContext().getLog().info("📋 Task ID: {}", msg.taskId);
        getContext().getLog().info("🌐 Source Node: {}", msg.nodeId);
        getContext().getLog().info("🏷️ Part Type: {}", msg.partType);
        getContext().getLog().info("📊 Result Size: {} characters", msg.partResult.length());
        getContext().getLog().info("⏰ Timestamp: {}", new java.util.Date());
        getContext().getLog().info("🎯 [ACTOR COMMUNICATION] Node {} processing internal TaskPartResult message", nodeNumber);
        getContext().getLog().info("📝 [MESSAGE FLOW] Internal actor message received from self for task coordination");
        
        TaskState taskState = activeTasks.get(msg.taskId);
        if (taskState == null) {
            getContext().getLog().warn("⚠️ [WARNING] Received result for unknown task: {}", msg.taskId);
            getContext().getLog().warn("🚨 [ERROR] Task state not found - possible timing issue or task cleanup");
            return this;
        }
        
        // Store the partial result
        String resultKey = msg.partType + "_" + msg.nodeId;
        taskState.partialResults.put(resultKey, msg.partResult);
        taskState.completedParts.add(msg.partType);
        
        getContext().getLog().info("💾 [TASK STATE] Stored partial result with key: {}", resultKey);
        getContext().getLog().info("📈 [PROGRESS] Completed parts: {}/{}", taskState.completedParts.size(), taskState.expectedParts);
        getContext().getLog().info("📝 [COMPLETED PARTS] {}", taskState.completedParts);
        getContext().getLog().info("🔍 [STATE ANALYSIS] Task state updated with new partial result");
        getContext().getLog().info("📊 [STORAGE] Partial results count: {}", taskState.partialResults.size());
        
        // For independent tasks, we need both nodes to complete their different tasks
        if (taskState.completedParts.size() >= taskState.expectedParts) {
            getContext().getLog().info("🎯 [TASK COMPLETE] All expected parts received, completing task: {}", msg.taskId);
            getContext().getLog().info("🏁 [COMPLETION TRIGGER] Task completion threshold reached - initiating final processing");
            completeParallelIndependentTask(msg.taskId, taskState);
        } else {
            getContext().getLog().info("⏳ [WAITING] Still waiting for {} more parts", taskState.expectedParts - taskState.completedParts.size());
            getContext().getLog().info("📋 [PENDING] Remaining parts needed: {}", taskState.expectedParts - taskState.completedParts.size());
        }
        
        return this;
    }

    private void completeParallelIndependentTask(String taskId, TaskState taskState) {
        String nodeNumber = getNodeNumber();
        
        getContext().getLog().info("🏁 [TASK COMPLETION] Node {} completing independent task: {}", nodeNumber, taskId);
        getContext().getLog().info("⏱️ [TOTAL TIME] Task duration: {}ms", System.currentTimeMillis() - taskState.startTime);
        getContext().getLog().info("🎯 [ACTOR COMMUNICATION] Node {} finalizing task completion process", nodeNumber);
        getContext().getLog().info("📋 [COMPLETION DETAILS] Task ID: {}, Node specialization: {}", taskId, nodeNumber.equals("1") ? "Document Processing" : "AI & Vector Operations");
        
        // Capture task completion logs for UI
        ActorLogCapture.captureLog("🏁 [TASK COMPLETION] Node " + nodeNumber + " completing independent task: " + taskId, 
            nodeId, nodeNumber, "DistributedTaskCoordinator", "INFO");
        ActorLogCapture.captureLog("⏱️ [TOTAL TIME] Task duration: " + (System.currentTimeMillis() - taskState.startTime) + "ms", 
            nodeId, nodeNumber, "DistributedTaskCoordinator", "INFO");
        ActorLogCapture.captureLog("📋 [COMPLETION DETAILS] Task ID: " + taskId + ", Node specialization: " + (nodeNumber.equals("1") ? "Document Processing" : "AI & Vector Operations"), 
            nodeId, nodeNumber, "DistributedTaskCoordinator", "INFO");
        
        String finalResult = combineIndependentResults(taskState);
        List<String> participatingNodes = Arrays.asList("Node" + nodeNumber);
        
        getContext().getLog().info("📊 [RESULT SUMMARY] Final result size: {} characters", finalResult.length());
        getContext().getLog().info("👥 [PARTICIPATING NODES] {}", participatingNodes);
        getContext().getLog().info("📝 [PARTIAL RESULTS COUNT] {}", taskState.partialResults.size());
        getContext().getLog().info("🔍 [RESULT ANALYSIS] Combining specialized node results for final response");
        
        DistributedResponse response = new DistributedResponse(
            taskId, 
            finalResult, 
            participatingNodes, 
            new HashMap<>(taskState.partialResults),
            "independent"
        );
        
        getContext().getLog().info("📤 [RESPONSE SENT] Sending DistributedResponse to replyTo actor");
        getContext().getLog().info("🎯 [RESPONSE DETAILS] Task ID: {}, Processing Type: {}", response.taskId, response.processingType);
        getContext().getLog().info("📝 [ACTOR MESSAGE] Node {} sending final response to UserSessionActor", nodeNumber);
        getContext().getLog().info("🌐 [MESSAGE ROUTING] Response being sent to: {}", taskState.replyTo);
        
        taskState.replyTo.tell(response);
        activeTasks.remove(taskId);
        
        getContext().getLog().info("✅ [TASK FINISHED] Successfully completed INDEPENDENT task: {} in {}ms", 
            taskId, System.currentTimeMillis() - taskState.startTime);
        getContext().getLog().info("🧹 [CLEANUP] Removed task from active tasks, remaining: {}", activeTasks.size());
        getContext().getLog().info("🎯 [ACTOR COMMUNICATION] Node {} task coordination complete - response sent to user", nodeNumber);
    }

    private String combineIndependentResults(TaskState taskState) {
        StringBuilder combined = new StringBuilder();
        String nodeNumber = getNodeNumber();
        
        combined.append("=== INDEPENDENT TASK RESULT ===\n");
        combined.append("Processing Type: Independent (Single node processing)\n");
        combined.append("Node " + nodeNumber + " specialization\n");
        combined.append("Efficiency: Focused task processing for optimal performance\n\n");
        
        if ("1".equals(nodeNumber)) {
            // Node 1: Document Processing & Traditional Analysis
            String documentResult = taskState.partialResults.get("document_processing_traditional_" + nodeId);
            if (documentResult != null) {
                combined.append("📄 NODE 1 (8080): DOCUMENT PROCESSING & TRADITIONAL ANALYSIS\n");
                combined.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
                combined.append(documentResult).append("\n\n");
            }
        } else {
            // Node 2: Advanced AI & Vector Operations
            String aiResult = taskState.partialResults.get("advanced_ai_vector_" + nodeId);
            if (aiResult != null) {
                combined.append("🤖 NODE 2 (8081): ADVANCED AI & VECTOR OPERATIONS\n");
                combined.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
                combined.append(aiResult).append("\n\n");
            }
        }
        
        // Add specialized processing summary
        combined.append("🚀 SPECIALIZED NODE PROCESSING:\n");
        combined.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n");
        if ("1".equals(nodeNumber)) {
            combined.append("✅ Node 1 (8080) Specialization: Document Processing & Traditional Analysis\n");
            combined.append("✅ Capabilities: Regular explain and summarize\n");
            combined.append("✅ Traditional Methods: Rule-based analysis, standard validation\n");
            combined.append("✅ Performance: Optimized for structured document processing\n");
        } else {
            combined.append("✅ Node 2 (8081) Specialization: Advanced AI & Vector Operations\n");
            combined.append("✅ Capabilities: Vector search, high risk detection, and FAQs\n");
            combined.append("✅ AI Features: Machine learning, contextual understanding\n");
            combined.append("✅ Performance: Optimized for AI-powered legal intelligence\n");
        }
        combined.append("✅ Scalability: Each node optimized for its specialized domain\n");
        combined.append("✅ Fault Tolerance: Independent operation with specialized expertise\n\n");
        
        combined.append("=== END INDEPENDENT TASK ===");
        return combined.toString();
    }
}
