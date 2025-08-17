package com.justifi.actors;

import akka.actor.typed.*;
import akka.actor.typed.javadsl.*;
import io.github.cdimascio.dotenv.Dotenv;

import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simplified VectorDBActor that simulates vector database operations
 * without external dependencies for demonstration purposes.
 * In production, this would connect to actual Qdrant instance.
 */
public class VectorDBActor extends AbstractBehavior<VectorDBActor.Command> {

    public interface Command {}

    public static final class StoreClause implements Command {
        public final String clauseId;
        public final String clauseText;
        public final List<Float> embedding;
        public final String category;
        public final ActorRef<Response> replyTo;

        public StoreClause(String clauseId, String clauseText, List<Float> embedding, String category, ActorRef<Response> replyTo) {
            this.clauseId = clauseId;
            this.clauseText = clauseText;
            this.embedding = embedding;
            this.category = category;
            this.replyTo = replyTo;
        }
    }

    public static final class SearchSimilarClauses implements Command {
        public final List<Float> queryEmbedding;
        public final int topK;
        public final ActorRef<SearchResponse> replyTo;

        public SearchSimilarClauses(List<Float> queryEmbedding, int topK, ActorRef<SearchResponse> replyTo) {
            this.queryEmbedding = queryEmbedding;
            this.topK = topK;
            this.replyTo = replyTo;
        }
    }

    public static final class InitializeCollection implements Command {
        public final ActorRef<Response> replyTo;

        public InitializeCollection(ActorRef<Response> replyTo) {
            this.replyTo = replyTo;
        }
    }

    public static final class Response {
        public final boolean success;
        public final String message;

        public Response(boolean success, String message) {
            this.success = success;
            this.message = message;
        }
    }

    public static final class SearchResponse {
        public final List<SimilarClause> similarClauses;
        public final boolean success;
        public final String message;

        public SearchResponse(List<SimilarClause> similarClauses, boolean success, String message) {
            this.similarClauses = similarClauses;
            this.success = success;
            this.message = message;
        }
    }

    public static final class SimilarClause {
        public final String clauseId;
        public final String clauseText;
        public final String category;
        public final float similarity;

        public SimilarClause(String clauseId, String clauseText, String category, float similarity) {
            this.clauseId = clauseId;
            this.clauseText = clauseText;
            this.category = category;
            this.similarity = similarity;
        }
    }

    // In-memory storage for demonstration (in production, this would be Qdrant)
    private final Map<String, StoredClause> clauseStorage = new ConcurrentHashMap<>();
    
    private static class StoredClause {
        final String clauseId;
        final String clauseText;
        final List<Float> embedding;
        final String category;
        
        StoredClause(String clauseId, String clauseText, List<Float> embedding, String category) {
            this.clauseId = clauseId;
            this.clauseText = clauseText;
            this.embedding = new ArrayList<>(embedding);
            this.category = category;
        }
    }

    public static Behavior<Command> create() {
        return Behaviors.setup(VectorDBActor::new);
    }

    private VectorDBActor(ActorContext<Command> context) {
        super(context);
        context.getLog().info("VectorDBActor started (using in-memory simulation for demo)");
        
        // Add some sample clauses for demonstration
        initializeSampleData();
    }

    @Override
    public Receive<Command> createReceive() {
        return newReceiveBuilder()
                .onMessage(StoreClause.class, this::onStoreClause)
                .onMessage(SearchSimilarClauses.class, this::onSearchSimilarClauses)
                .onMessage(InitializeCollection.class, this::onInitializeCollection)
                .build();
    }

    private Behavior<Command> onStoreClause(StoreClause msg) {
        getContext().getLog().info("Storing clause: {}", msg.clauseId);

        getContext().getExecutionContext().execute(() -> {
            try {
                StoredClause storedClause = new StoredClause(msg.clauseId, msg.clauseText, msg.embedding, msg.category);
                clauseStorage.put(msg.clauseId, storedClause);
                
                msg.replyTo.tell(new Response(true, "Clause stored successfully"));
                System.out.println("Successfully stored clause " + msg.clauseId + " in vector database");
            } catch (Exception e) {
                System.out.println("Error storing clause: " + e.getMessage());
                msg.replyTo.tell(new Response(false, "Failed to store clause: " + e.getMessage()));
            }
        });

        return this;
    }

    private Behavior<Command> onSearchSimilarClauses(SearchSimilarClauses msg) {
        getContext().getLog().info("Searching for similar clauses (top {})", msg.topK);

        getContext().getExecutionContext().execute(() -> {
            try {
                List<SimilarClause> similarClauses = new ArrayList<>();
                
                // Calculate cosine similarity with stored clauses
                for (StoredClause stored : clauseStorage.values()) {
                    float similarity = calculateCosineSimilarity(msg.queryEmbedding, stored.embedding);
                    
                    // Only include clauses with reasonable similarity (> 0.7)
                    if (similarity > 0.7f) {
                        similarClauses.add(new SimilarClause(stored.clauseId, stored.clauseText, stored.category, similarity));
                    }
                }
                
                // Sort by similarity (descending) and limit to topK
                similarClauses.sort((a, b) -> Float.compare(b.similarity, a.similarity));
                if (similarClauses.size() > msg.topK) {
                    similarClauses = similarClauses.subList(0, msg.topK);
                }

                msg.replyTo.tell(new SearchResponse(similarClauses, true, "Search completed, found " + similarClauses.size() + " similar clauses"));
                System.out.println("Found " + similarClauses.size() + " similar clauses");
            } catch (Exception e) {
                System.out.println("Error searching for similar clauses: " + e.getMessage());
                msg.replyTo.tell(new SearchResponse(new ArrayList<>(), false, "Search failed: " + e.getMessage()));
            }
        });

        return this;
    }

    private Behavior<Command> onInitializeCollection(InitializeCollection msg) {
        System.out.println("Vector database collection initialized");
        msg.replyTo.tell(new Response(true, "Collection initialized"));
        return this;
    }

    private void initializeSampleData() {
        // Add some sample legal clauses for demonstration
        List<Float> sampleEmbedding1 = generateMockEmbedding("indemnification liability protection");
        clauseStorage.put("sample-1", new StoredClause("sample-1", 
            "The party shall indemnify and hold harmless the counterparty from any third-party claims.", 
            sampleEmbedding1, "indemnification"));
            
        List<Float> sampleEmbedding2 = generateMockEmbedding("liability limitation damages");
        clauseStorage.put("sample-2", new StoredClause("sample-2", 
            "Liability for damages shall be limited to the total amount paid under this agreement.", 
            sampleEmbedding2, "liability"));
            
        List<Float> sampleEmbedding3 = generateMockEmbedding("force majeure excuse performance");
        clauseStorage.put("sample-3", new StoredClause("sample-3", 
            "Performance shall be excused in the event of force majeure circumstances.", 
            sampleEmbedding3, "force_majeure"));
            
        System.out.println("Initialized vector database with " + clauseStorage.size() + " sample clauses");
    }

    private List<Float> generateMockEmbedding(String text) {
        // Generate a mock embedding based on text hash for consistency
        // In production, this would come from OpenAI embeddings API
        List<Float> embedding = new ArrayList<>();
        int hash = text.hashCode();
        
        for (int i = 0; i < 1536; i++) { // OpenAI embedding dimension
            embedding.add((float) Math.sin(hash + i) * 0.1f);
        }
        
        return embedding;
    }

    private float calculateCosineSimilarity(List<Float> vec1, List<Float> vec2) {
        if (vec1.size() != vec2.size()) {
            return 0.0f;
        }
        
        float dotProduct = 0.0f;
        float norm1 = 0.0f;
        float norm2 = 0.0f;
        
        for (int i = 0; i < vec1.size(); i++) {
            dotProduct += vec1.get(i) * vec2.get(i);
            norm1 += vec1.get(i) * vec1.get(i);
            norm2 += vec2.get(i) * vec2.get(i);
        }
        
        if (norm1 == 0.0f || norm2 == 0.0f) {
            return 0.0f;
        }
        
        return dotProduct / (float) (Math.sqrt(norm1) * Math.sqrt(norm2));
    }
}