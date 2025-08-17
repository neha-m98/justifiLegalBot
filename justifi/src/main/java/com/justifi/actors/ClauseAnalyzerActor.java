package com.justifi.actors;

import akka.actor.typed.*;
import akka.actor.typed.javadsl.*;
import com.justifi.actors.LegalLLMActor;

import java.time.Duration;

public class ClauseAnalyzerActor extends AbstractBehavior<ClauseAnalyzerActor.Command> {

    // Marker interface for commands
    public interface Command {}

    // Command for analyzing clause with default "explain" functionality
    public static final class AnalyzeClause implements Command {
        public final String clauseText;
        public final ActorRef<Response> replyTo;

        public AnalyzeClause(String clauseText, ActorRef<Response> replyTo) {
            this.clauseText = clauseText;
            this.replyTo = replyTo;
        }
    }

    // Command for analyzing clause with specified functionality (explain, summarize, risk-detect, faq)
    public static final class AnalyzeClauseWithFunctionality implements Command {
        public final String clauseText;
        public final String functionality;
        public final ActorRef<Response> replyTo;

        public AnalyzeClauseWithFunctionality(String clauseText, String functionality, ActorRef<Response> replyTo) {
            this.clauseText = clauseText;
            this.functionality = functionality;
            this.replyTo = replyTo;
        }
    }

    // New command for vector-enhanced analysis with similarity search
    public static final class AnalyzeClauseWithSimilarity implements Command {
        public final String clauseText;
        public final String functionality;
        public final ActorRef<EnhancedResponse> replyTo;

        public AnalyzeClauseWithSimilarity(String clauseText, String functionality, ActorRef<EnhancedResponse> replyTo) {
            this.clauseText = clauseText;
            this.functionality = functionality;
            this.replyTo = replyTo;
        }
    }

    // Enhanced response that includes similar clauses
    public static final class EnhancedResponse {
        public final String explanation;
        public final java.util.List<VectorDBActor.SimilarClause> similarClauses;

        public EnhancedResponse(String explanation, java.util.List<VectorDBActor.SimilarClause> similarClauses) {
            this.explanation = explanation;
            this.similarClauses = similarClauses;
        }
    }

    // Response wrapper for returning explanation/result
    public static final class Response {
        public final String explanation;

        public Response(String explanation) {
            this.explanation = explanation;
        }
    }

    private final ActorRef<LegalLLMActor.Command> legalLlmActor;
    private final ActorRef<VectorDBActor.Command> vectorDBActor;
    private final ActorRef<EmbeddingActor.Command> embeddingActor;

    public static Behavior<Command> create() {
        return Behaviors.setup(ClauseAnalyzerActor::new);
    }

    private ClauseAnalyzerActor(ActorContext<Command> context) {
        super(context);
        // Spawn the LLM actor responsible for communicating with the large language model
        legalLlmActor = context.spawn(LegalLLMActor.create(), "LegalLLMActor");
        // Spawn the Vector Database actor for similarity search
        vectorDBActor = context.spawn(VectorDBActor.create(), "VectorDBActor");
        // Spawn the Embedding actor for text vectorization
        embeddingActor = context.spawn(EmbeddingActor.create(), "EmbeddingActor");
        context.getLog().info("ClauseAnalyzerActor started and spawned LegalLLMActor, VectorDBActor, and EmbeddingActor");
    }

    @Override
    public Receive<Command> createReceive() {
        return newReceiveBuilder()
                .onMessage(AnalyzeClause.class, this::onAnalyzeClause)
                .onMessage(AnalyzeClauseWithFunctionality.class, this::onAnalyzeClauseWithFunctionality)
                .onMessage(AnalyzeClauseWithSimilarity.class, this::onAnalyzeClauseWithSimilarity)
                .build();
    }

    private Behavior<Command> onAnalyzeClause(AnalyzeClause msg) {
        getContext().getLog().info("Received clause to analyze: {}", msg.clauseText);

        // Ask LegalLLMActor to simplify/explain clause
        getContext().ask(
                LegalLLMActor.Response.class,
                legalLlmActor,
                Duration.ofSeconds(15),
                replyTo -> new LegalLLMActor.SimplifyClause(msg.clauseText, replyTo),
                (response, throwable) -> {
                    if (throwable == null) {
                        // Fix: Convert LegalLLMActor.Response to ClauseAnalyzerActor.Response properly
                        if (response instanceof LegalLLMActor.Response) {
                            String simplifiedText = ((LegalLLMActor.Response) response).simplifiedText;
                            msg.replyTo.tell(new Response(simplifiedText));
                        } else {
                            msg.replyTo.tell(new Response("Unexpected response type."));
                        }
                    } else {
                        getContext().getLog().error("Error from LegalLLMActor", throwable);
                        msg.replyTo.tell(new Response("Sorry, I couldn't process your request."));
                    }
                    return NoOp.INSTANCE;
                }
        );

        return this;
    }

    private Behavior<Command> onAnalyzeClauseWithFunctionality(AnalyzeClauseWithFunctionality msg) {
        getContext().getLog().info("Received clause with functionality '{}' to analyze: {}", msg.functionality, msg.clauseText);

        // Use ask pattern to get LegalLLMActor.Response and convert to ClauseAnalyzerActor.Response
        switch (msg.functionality.toLowerCase()) {
            case "summarize":
                getContext().ask(
                    LegalLLMActor.Response.class,
                    legalLlmActor,
                    java.time.Duration.ofSeconds(15),
                    replyTo -> new LegalLLMActor.SummarizeClause(msg.clauseText, replyTo),
                    (response, throwable) -> {
                        if (throwable == null) {
                            String simplifiedText = response.simplifiedText;
                            msg.replyTo.tell(new Response(simplifiedText));
                        } else {
                            msg.replyTo.tell(new Response("Error processing request."));
                        }
                        return NoOp.INSTANCE;
                    }
                );
                break;
            case "risk-detect":
                getContext().ask(
                    LegalLLMActor.Response.class,
                    legalLlmActor,
                    java.time.Duration.ofSeconds(15),
                    replyTo -> new LegalLLMActor.DetectRiskClause(msg.clauseText, replyTo),
                    (response, throwable) -> {
                        if (throwable == null) {
                            String simplifiedText = response.simplifiedText;
                            msg.replyTo.tell(new Response(simplifiedText));
                        } else {
                            msg.replyTo.tell(new Response("Error processing request."));
                        }
                        return NoOp.INSTANCE;
                    }
                );
                break;
            case "faq":
                getContext().ask(
                    LegalLLMActor.Response.class,
                    legalLlmActor,
                    java.time.Duration.ofSeconds(15),
                    replyTo -> new LegalLLMActor.AnswerFAQ(msg.clauseText, replyTo),
                    (response, throwable) -> {
                        if (throwable == null) {
                            String simplifiedText = response.simplifiedText;
                            msg.replyTo.tell(new Response(simplifiedText));
                        } else {
                            msg.replyTo.tell(new Response("Error processing request."));
                        }
                        return NoOp.INSTANCE;
                    }
                );
                break;
            case "explain":
            default:
                getContext().ask(
                    LegalLLMActor.Response.class,
                    legalLlmActor,
                    java.time.Duration.ofSeconds(15),
                    replyTo -> new LegalLLMActor.SimplifyClause(msg.clauseText, replyTo),
                    (response, throwable) -> {
                        if (throwable == null) {
                            String simplifiedText = response.simplifiedText;
                            msg.replyTo.tell(new Response(simplifiedText));
                        } else {
                            msg.replyTo.tell(new Response("Error processing request."));
                        }
                        return NoOp.INSTANCE;
                    }
                );
                break;
        }

        return this;
    }

    private Behavior<Command> onAnalyzeClauseWithSimilarity(AnalyzeClauseWithSimilarity msg) {
        getContext().getLog().info("Received clause for similarity-enhanced analysis: {}", msg.clauseText);

        // First, generate embedding for the clause
        getContext().ask(
            EmbeddingActor.EmbeddingResponse.class,
            embeddingActor,
            java.time.Duration.ofSeconds(10),
            replyTo -> new EmbeddingActor.GenerateEmbedding(msg.clauseText, replyTo),
            (embeddingResponse, throwable) -> {
                if (throwable == null && embeddingResponse.success) {
                    // Search for similar clauses using the embedding
                    getContext().ask(
                        VectorDBActor.SearchResponse.class,
                        vectorDBActor,
                        java.time.Duration.ofSeconds(5),
                        replyTo -> new VectorDBActor.SearchSimilarClauses(embeddingResponse.embedding, 3, replyTo),
                        (searchResponse, searchThrowable) -> {
                            if (searchThrowable == null && searchResponse.success) {
                                // Now get LLM analysis with context of similar clauses
                                String enhancedPrompt = buildEnhancedPrompt(msg.clauseText, msg.functionality, searchResponse.similarClauses);
                                
                                getContext().ask(
                                    LegalLLMActor.Response.class,
                                    legalLlmActor,
                                    java.time.Duration.ofSeconds(15),
                                    replyTo -> createLLMCommand(enhancedPrompt, msg.functionality, replyTo),
                                    (llmResponse, llmThrowable) -> {
                                        if (llmThrowable == null) {
                                            msg.replyTo.tell(new EnhancedResponse(llmResponse.simplifiedText, searchResponse.similarClauses));
                                        } else {
                                            msg.replyTo.tell(new EnhancedResponse("Error processing request with LLM", searchResponse.similarClauses));
                                        }
                                        return NoOp.INSTANCE;
                                    }
                                );
                            } else {
                                // Fallback to regular analysis if vector search fails
                                performRegularAnalysis(msg.clauseText, msg.functionality, 
                                    response -> msg.replyTo.tell(new EnhancedResponse(response, java.util.List.of())));
                            }
                            return NoOp.INSTANCE;
                        }
                    );
                    
                    // Store the clause in vector database for future similarity searches
                    String clauseId = java.util.UUID.randomUUID().toString();
                    vectorDBActor.tell(new VectorDBActor.StoreClause(clauseId, msg.clauseText, embeddingResponse.embedding, 
                        msg.functionality, getContext().messageAdapter(VectorDBActor.Response.class, resp -> NoOp.INSTANCE)));
                } else {
                    // Fallback to regular analysis if embedding fails
                    performRegularAnalysis(msg.clauseText, msg.functionality, 
                        response -> msg.replyTo.tell(new EnhancedResponse(response, java.util.List.of())));
                }
                return NoOp.INSTANCE;
            }
        );

        return this;
    }

    private String buildEnhancedPrompt(String clauseText, String functionality, java.util.List<VectorDBActor.SimilarClause> similarClauses) {
        StringBuilder prompt = new StringBuilder();
        
        if (!similarClauses.isEmpty()) {
            prompt.append("Based on these similar clauses from our database:\n");
            for (VectorDBActor.SimilarClause similar : similarClauses) {
                prompt.append(String.format("- %s (similarity: %.2f)\n", similar.clauseText, similar.similarity));
            }
            prompt.append("\n");
        }
        
        prompt.append("Please analyze this clause: ").append(clauseText);
        return prompt.toString();
    }

    private LegalLLMActor.Command createLLMCommand(String text, String functionality, akka.actor.typed.ActorRef<LegalLLMActor.Response> replyTo) {
        switch (functionality.toLowerCase()) {
            case "summarize":
                return new LegalLLMActor.SummarizeClause(text, replyTo);
            case "risk-detect":
                return new LegalLLMActor.DetectRiskClause(text, replyTo);
            case "faq":
                return new LegalLLMActor.AnswerFAQ(text, replyTo);
            default:
                return new LegalLLMActor.SimplifyClause(text, replyTo);
        }
    }

    private void performRegularAnalysis(String clauseText, String functionality, java.util.function.Consumer<String> callback) {
        getContext().ask(
            LegalLLMActor.Response.class,
            legalLlmActor,
            java.time.Duration.ofSeconds(15),
            replyTo -> createLLMCommand(clauseText, functionality, replyTo),
            (response, throwable) -> {
                if (throwable == null) {
                    callback.accept(response.simplifiedText);
                } else {
                    callback.accept("Error processing request");
                }
                return NoOp.INSTANCE;
            }
        );
    }

    // No operation command for ask pattern completion
    private enum NoOp implements Command {
        INSTANCE
    }
}
