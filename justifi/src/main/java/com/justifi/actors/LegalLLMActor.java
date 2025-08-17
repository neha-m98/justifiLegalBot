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
import java.util.concurrent.CompletableFuture;

public class LegalLLMActor extends AbstractBehavior<LegalLLMActor.Command> {

    public interface Command {}

    public static final class SimplifyClause implements Command {
        public final String clauseText;
        public final ActorRef<Response> replyTo;

        public SimplifyClause(String clauseText, ActorRef<Response> replyTo) {
            this.clauseText = clauseText;
            this.replyTo = replyTo;
        }
    }

    public static final class SummarizeClause implements Command {
        public final String clauseText;
        public final ActorRef<Response> replyTo;

        public SummarizeClause(String clauseText, ActorRef<Response> replyTo) {
            this.clauseText = clauseText;
            this.replyTo = replyTo;
        }
    }

    public static final class DetectRiskClause implements Command {
        public final String clauseText;
        public final ActorRef<Response> replyTo;

        public DetectRiskClause(String clauseText, ActorRef<Response> replyTo) {
            this.clauseText = clauseText;
            this.replyTo = replyTo;
        }
    }

    public static final class AnswerFAQ implements Command {
        public final String clauseText;
        public final ActorRef<Response> replyTo;

        public AnswerFAQ(String clauseText, ActorRef<Response> replyTo) {
            this.clauseText = clauseText;
            this.replyTo = replyTo;
        }
    }

    public static final class Response {
        public final String simplifiedText;

        public Response(String simplifiedText) {
            this.simplifiedText = simplifiedText;
        }
    }

    private static final String GROQ_API_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String GROQ_API_KEY = Dotenv.load().get("GROQ_API_KEY");
    static {
        System.out.println("GROQ_API_KEY: " + GROQ_API_KEY); // Debugging line to check if the key is loaded
    }

    private final ObjectMapper mapper = new ObjectMapper();

    public static Behavior<Command> create() {
        return Behaviors.setup(LegalLLMActor::new);
    }

    private LegalLLMActor(ActorContext<Command> context) {
        super(context);
        context.getLog().info("LegalLLMActor started");
    }

    @Override
    public Receive<Command> createReceive() {
        return newReceiveBuilder()
                .onMessage(SimplifyClause.class, this::onSimplifyClause)
                .onMessage(SummarizeClause.class, this::onSummarizeClause)
                .onMessage(DetectRiskClause.class, this::onDetectRiskClause)
                .onMessage(AnswerFAQ.class, this::onAnswerFAQ)
                .onMessage(InternalResponse.class, this::onInternalResponse)
                .build();
    }

    private Behavior<Command> onSimplifyClause(SimplifyClause msg) {
        getContext().getLog().info("Received clause to EXPLAIN/SIMPLIFY: {}", msg.clauseText);

        getContext().getExecutionContext().execute(() -> {
            try {
                getContext().getSystem().log().info("Calling Groq API for EXPLANATION");
                String prompt = buildExplanationPrompt(msg.clauseText);
                String result = callGroq(prompt);
                getContext().getSelf().tell(new InternalResponse(result, msg.replyTo));
            } catch (Exception ex) {
                getContext().getSystem().log().error("Groq API call failed", ex);
                getContext().getSelf().tell(new InternalResponse("Failed to explain clause.", msg.replyTo));
            }
        });

        return this;
    }

    private Behavior<Command> onSummarizeClause(SummarizeClause msg) {
        getContext().getLog().info("Received clause to SUMMARIZE: {}", msg.clauseText);

        getContext().getExecutionContext().execute(() -> {
            try {
                getContext().getSystem().log().info("Calling Groq API for SUMMARIZATION");
                String prompt = buildSummarizationPrompt(msg.clauseText);
                String result = callGroq(prompt);
                getContext().getSelf().tell(new InternalResponse(result, msg.replyTo));
            } catch (Exception ex) {
                getContext().getSystem().log().error("Groq API call failed", ex);
                getContext().getSelf().tell(new InternalResponse("Failed to summarize clause.", msg.replyTo));
            }
        });

        return this;
    }

    private Behavior<Command> onDetectRiskClause(DetectRiskClause msg) {
        getContext().getLog().info("Received clause to DETECT RISKS: {}", msg.clauseText);

        getContext().getExecutionContext().execute(() -> {
            try {
                getContext().getSystem().log().info("Calling Groq API for RISK ANALYSIS");
                String prompt = buildRiskDetectionPrompt(msg.clauseText);
                String result = callGroq(prompt);
                getContext().getSelf().tell(new InternalResponse(result, msg.replyTo));
            } catch (Exception ex) {
                getContext().getSystem().log().error("Groq API call failed", ex);
                getContext().getSelf().tell(new InternalResponse("Failed to analyze risks.", msg.replyTo));
            }
        });

        return this;
    }

    private Behavior<Command> onAnswerFAQ(AnswerFAQ msg) {
        getContext().getLog().info("Received clause to answer FAQ: {}", msg.clauseText);

        getContext().getExecutionContext().execute(() -> {
            try {
                getContext().getSystem().log().info("Calling Groq API for FAQ GENERATION");
                String prompt = buildFAQPrompt(msg.clauseText);
                String result = callGroq(prompt);
                getContext().getSelf().tell(new InternalResponse(result, msg.replyTo));
            } catch (Exception ex) {
                getContext().getSystem().log().error("Groq API call failed", ex);
                getContext().getSelf().tell(new InternalResponse("Failed to generate FAQ.", msg.replyTo));
            }
        });

        return this;
    }

   // Internal message to handle async Groq API responses
 private static final class InternalResponse implements Command {
      public final String result;
      public final ActorRef<Response> replyTo;

       public InternalResponse(String result, ActorRef<Response> replyTo) {
           this.result = result;
           this.replyTo = replyTo;
       }
   }
  

    private Behavior<Command> onInternalResponse(InternalResponse msg) {
        msg.replyTo.tell(new Response(msg.result));
        return this;
    }

    // Specialized prompt builders for each function
    private String buildExplanationPrompt(String clauseText) {
        return "You are a legal expert helping non-lawyers understand contracts. " +
               "Break down this legal clause into simple, everyday language. " +
               "Use analogies and examples where helpful. " +
               "Structure your response with:\n" +
               "1. What this clause means in simple terms\n" +
               "2. Why this clause exists\n" +
               "3. Real-world example or analogy\n\n" +
               "Legal clause: " + clauseText;
    }

    private String buildSummarizationPrompt(String clauseText) {
        return "You are a legal analyst creating executive summaries. " +
               "Provide a concise, structured summary of this legal clause. " +
               "Focus on the key obligations, rights, and conditions. " +
               "Format your response as:\n" +
               "• Main Purpose: [one sentence]\n" +
               "• Key Obligations: [bullet points]\n" +
               "• Important Conditions: [if any]\n" +
               "• Duration/Scope: [if specified]\n\n" +
               "Legal clause: " + clauseText;
    }

    private String buildRiskDetectionPrompt(String clauseText) {
        return "You are a legal risk analyst reviewing contracts for potential issues. " +
               "Analyze this clause for legal risks, unfavorable terms, and potential problems. " +
               "Be specific about what could go wrong and why. " +
               "Structure your response as:\n" +
               "🔴 HIGH RISKS: [serious legal/financial risks]\n" +
               "🟡 MEDIUM RISKS: [moderate concerns]\n" +
               "⚪ CONSIDERATIONS: [things to be aware of]\n" +
               "💡 RECOMMENDATIONS: [suggested actions]\n\n" +
               "Legal clause: " + clauseText;
    }

    private String buildFAQPrompt(String clauseText) {
        return "You are a legal educator creating FAQ content. " +
               "Generate 3-5 frequently asked questions that people would have about this legal clause, " +
               "then provide clear, practical answers. " +
               "Focus on questions a business person or consumer would actually ask. " +
               "Format as:\n" +
               "Q1: [practical question]\n" +
               "A1: [clear answer]\n\n" +
               "Q2: [practical question]\n" +
               "A2: [clear answer]\n" +
               "[continue...]\n\n" +
               "Legal clause: " + clauseText;
    }

    private String callGroq(String prompt) {
        try {
            // Escape quotes in the prompt for JSON
            String escapedPrompt = prompt.replace("\"", "\\\"").replace("\n", "\\n");
            
            String jsonPayload = "{" +
                    "\"model\":\"llama3-70b-8192\"," +
                    "\"messages\":[{\"role\":\"user\",\"content\":\"" + escapedPrompt + "\"}]," +
                    "\"max_tokens\":500," +  // Increased for more detailed responses
                    "\"temperature\":0.3" +
                    "}";

            String response = Request.post(GROQ_API_URL)
                    .addHeader("Authorization", "Bearer " + GROQ_API_KEY)
                    .addHeader("Content-Type", "application/json")
                    .body(EntityBuilder.create()
                            .setText(jsonPayload)
                            .setContentType(ContentType.APPLICATION_JSON)
                            .build())
                    .execute()
                    .returnContent()
                    .asString(StandardCharsets.UTF_8);

            JsonNode root = mapper.readTree(response);
            return root.get("choices").get(0).get("message").get("content").asText();

        } catch (Exception e) {
            getContext().getLog().error("Groq API call error", e);
            return "Error communicating with Groq API.";
        }
    }
}
