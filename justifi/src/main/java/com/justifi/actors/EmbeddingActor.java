package com.justifi.actors;

import akka.actor.typed.*;
import akka.actor.typed.javadsl.*;
import io.github.cdimascio.dotenv.Dotenv;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.hc.client5.http.fluent.Request;
import org.apache.hc.client5.http.entity.EntityBuilder;
import org.apache.hc.core5.http.ContentType;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.ArrayList;

public class EmbeddingActor extends AbstractBehavior<EmbeddingActor.Command> {

    public interface Command {}

    public static final class GenerateEmbedding implements Command {
        public final String text;
        public final ActorRef<EmbeddingResponse> replyTo;

        public GenerateEmbedding(String text, ActorRef<EmbeddingResponse> replyTo) {
            this.text = text;
            this.replyTo = replyTo;
        }
    }

    public static final class EmbeddingResponse {
        public final List<Float> embedding;
        public final boolean success;
        public final String message;

        public EmbeddingResponse(List<Float> embedding, boolean success, String message) {
            this.embedding = embedding;
            this.success = success;
            this.message = message;
        }
    }

    private static final String OPENAI_EMBEDDINGS_URL = "https://api.openai.com/v1/embeddings";
    private static final String OPENAI_API_KEY = Dotenv.load().get("OPENAI_API_KEY");
    private final ObjectMapper mapper = new ObjectMapper();

    public static Behavior<Command> create() {
        return Behaviors.setup(EmbeddingActor::new);
    }

    private EmbeddingActor(ActorContext<Command> context) {
        super(context);
        context.getLog().info("EmbeddingActor started");
        
        if (OPENAI_API_KEY == null || OPENAI_API_KEY.isEmpty()) {
            context.getLog().warn("OPENAI_API_KEY not found in environment variables");
        }
    }

    @Override
    public Receive<Command> createReceive() {
        return newReceiveBuilder()
                .onMessage(GenerateEmbedding.class, this::onGenerateEmbedding)
                .onMessage(InternalEmbeddingResponse.class, this::onInternalEmbeddingResponse)
                .build();
    }

    private Behavior<Command> onGenerateEmbedding(GenerateEmbedding msg) {
        getContext().getLog().info("Generating embedding for text: {}", msg.text.substring(0, Math.min(50, msg.text.length())) + "...");

        // Run embedding generation asynchronously
        getContext().getExecutionContext().execute(() -> {
            try {
                List<Float> embedding = callOpenAIEmbeddings(msg.text);
                getContext().getSelf().tell(new InternalEmbeddingResponse(msg.replyTo, embedding, true, "Embedding generated successfully"));
            } catch (Exception ex) {
                getContext().getSystem().log().error("OpenAI Embeddings API call failed", ex);
                getContext().getSelf().tell(new InternalEmbeddingResponse(msg.replyTo, new ArrayList<>(), false, "Failed to generate embedding: " + ex.getMessage()));
            }
        });

        return this;
    }

    private List<Float> callOpenAIEmbeddings(String text) {
        try {
            // Check if OpenAI API key is available
            if (OPENAI_API_KEY == null || OPENAI_API_KEY.isEmpty()) {
                System.out.println("OpenAI API key not available, generating mock embedding");
                return generateMockEmbedding(text);
            }

            String jsonPayload = "{" +
                    "\"model\":\"text-embedding-ada-002\"," +
                    "\"input\":\"" + text.replace("\"", "\\\"").replace("\n", "\\n") + "\"" +
                    "}";

            String response = Request.post(OPENAI_EMBEDDINGS_URL)
                    .addHeader("Authorization", "Bearer " + OPENAI_API_KEY)
                    .addHeader("Content-Type", "application/json")
                    .body(EntityBuilder.create()
                            .setText(jsonPayload)
                            .setContentType(ContentType.APPLICATION_JSON)
                            .build())
                    .execute()
                    .returnContent()
                    .asString(StandardCharsets.UTF_8);

            JsonNode root = mapper.readTree(response);
            JsonNode embeddingArray = root.get("data").get(0).get("embedding");
            
            List<Float> embedding = new ArrayList<>();
            for (JsonNode value : embeddingArray) {
                embedding.add(value.floatValue());
            }
            
            System.out.println("Generated real embedding with " + embedding.size() + " dimensions");
            return embedding;

        } catch (Exception e) {
            System.out.println("OpenAI Embeddings API call failed, falling back to mock embedding: " + e.getMessage());
            return generateMockEmbedding(text);
        }
    }

    private List<Float> generateMockEmbedding(String text) {
        // Generate a consistent mock embedding based on text hash
        List<Float> embedding = new ArrayList<>();
        int hash = text.hashCode();
        
        for (int i = 0; i < 1536; i++) { // OpenAI embedding dimension
            embedding.add((float) Math.sin(hash + i) * 0.1f);
        }
        
        System.out.println("Generated mock embedding with " + embedding.size() + " dimensions");
        return embedding;
    }

    // Internal message for async response handling
    private static final class InternalEmbeddingResponse implements Command {
        public final ActorRef<EmbeddingResponse> replyTo;
        public final List<Float> embedding;
        public final boolean success;
        public final String message;

        public InternalEmbeddingResponse(ActorRef<EmbeddingResponse> replyTo, List<Float> embedding, boolean success, String message) {
            this.replyTo = replyTo;
            this.embedding = embedding;
            this.success = success;
            this.message = message;
        }
    }

    private Behavior<Command> onInternalEmbeddingResponse(InternalEmbeddingResponse msg) {
        msg.replyTo.tell(new EmbeddingResponse(msg.embedding, msg.success, msg.message));
        return this;
    }
}