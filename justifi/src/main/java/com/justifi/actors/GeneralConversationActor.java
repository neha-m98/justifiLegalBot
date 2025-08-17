package com.justifi.actors;

import akka.actor.typed.*;
import akka.actor.typed.javadsl.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class GeneralConversationActor extends AbstractBehavior<GeneralConversationActor.Command> {

    public interface Command {}

    public static final class GeneralQuery implements Command {
        public final String query;
        public final ActorRef<GeneralConversationActor.Response> replyTo;

        public GeneralQuery(String query, ActorRef<GeneralConversationActor.Response> replyTo) {
            this.query = query;
            this.replyTo = replyTo;
        }
    }

    public static final class Response {
        public final String answer;
        public final boolean isLegalQuery;

        public Response(String answer, boolean isLegalQuery) {
            this.answer = answer;
            this.isLegalQuery = isLegalQuery;
        }
    }

    private final List<String> greetings = Arrays.asList(
        "hi", "hello", "hey", "good morning", "good afternoon", "good evening", 
        "good night", "morning", "afternoon", "evening", "night", "sup", "yo"
    );

    private final List<String> farewells = Arrays.asList(
        "bye", "goodbye", "see you", "take care", "farewell", "adios", "ciao"
    );

    private final List<String> thanks = Arrays.asList(
        "thank you", "thanks", "thx", "appreciate it", "grateful"
    );

    private final List<String> legalKeywords = Arrays.asList(
        "clause", "contract", "agreement", "legal", "law", "liability", "indemnify", 
        "damages", "breach", "termination", "confidentiality", "non-disclosure",
        "party", "obligation", "warranty", "representation", "force majeure",
        "arbitration", "jurisdiction", "governing law", "amendment", "waiver"
    );

    private final Random random = new Random();

    public static Behavior<Command> create() {
        return Behaviors.setup(GeneralConversationActor::new);
    }

    private GeneralConversationActor(ActorContext<Command> context) {
        super(context);
    }

    @Override
    public Receive<Command> createReceive() {
        return newReceiveBuilder()
                .onMessage(GeneralQuery.class, this::onGeneralQuery)
                .build();
    }

    private Behavior<Command> onGeneralQuery(GeneralQuery msg) {
        String query = msg.query.toLowerCase().trim();
        String response;
        boolean isLegalQuery = false;

        // Check for greetings
        if (isGreeting(query)) {
            response = generateGreetingResponse();
        }
        // Check for farewells
        else if (isFarewell(query)) {
            response = generateFarewellResponse();
        }
        // Check for thanks
        else if (isThanks(query)) {
            response = generateThanksResponse();
        }
        // Check for time/date queries
        else if (isTimeQuery(query)) {
            response = generateTimeResponse();
        }
        // Check for help queries
        else if (isHelpQuery(query)) {
            response = generateHelpResponse();
        }
        // Check for legal queries
        else if (isLegalQuery(query)) {
            response = "I can help you analyze legal clauses! Please provide the legal text you'd like me to examine. I can:\n" +
                      "• Explain complex legal language in simple terms\n" +
                      "• Summarize key points and obligations\n" +
                      "• Identify potential risks and issues\n" +
                      "• Generate FAQs about the clause\n" +
                      "• Find similar clauses using vector search\n\n" +
                      "Just paste your legal clause and I'll analyze it for you!";
            isLegalQuery = true;
        }
        // Default response
        else {
            response = "Hello! I'm JustiFi, your legal AI assistant. I can help you understand and analyze legal clauses. " +
                      "You can ask me to:\n" +
                      "• Explain legal language\n" +
                      "• Summarize contracts\n" +
                      "• Identify risks\n" +
                      "• Generate FAQs\n\n" +
                      "Just paste any legal clause and I'll help you understand it!";
        }

        msg.replyTo.tell(new Response(response, isLegalQuery));
        return this;
    }

    private boolean isGreeting(String query) {
        return greetings.stream().anyMatch(query::contains);
    }

    private boolean isFarewell(String query) {
        return farewells.stream().anyMatch(query::contains);
    }

    private boolean isThanks(String query) {
        return thanks.stream().anyMatch(query::contains);
    }

    private boolean isTimeQuery(String query) {
        return query.contains("time") || query.contains("date") || query.contains("what time") || 
               query.contains("what date") || query.contains("current time") || query.contains("current date");
    }

    private boolean isHelpQuery(String query) {
        return query.contains("help") || query.contains("what can you do") || query.contains("capabilities") ||
               query.contains("features") || query.contains("assist") || query.contains("support");
    }

    private boolean isLegalQuery(String query) {
        return legalKeywords.stream().anyMatch(query::contains);
    }

    private String generateGreetingResponse() {
        String[] responses = {
            "Hello! 👋 I'm JustiFi, your legal AI assistant. How can I help you today?",
            "Hi there! 🤖 I'm here to help you understand legal documents and clauses.",
            "Greetings! ⚖️ I'm JustiFi, ready to assist with your legal analysis needs.",
            "Hello! 📜 I'm your AI legal assistant. What legal clause would you like me to analyze?",
            "Hi! 🎯 I'm JustiFi, specialized in breaking down complex legal language into simple terms."
        };
        return responses[random.nextInt(responses.length)];
    }

    private String generateFarewellResponse() {
        String[] responses = {
            "Goodbye! 👋 Feel free to return anytime for legal assistance.",
            "Take care! 🤖 JustiFi is always here when you need legal analysis.",
            "See you later! ⚖️ Don't hesitate to ask for help with legal documents.",
            "Farewell! 📜 Remember, I'm here to help make legal language accessible.",
            "Bye! 🎯 Have a great day, and remember JustiFi for your legal needs!"
        };
        return responses[random.nextInt(responses.length)];
    }

    private String generateThanksResponse() {
        String[] responses = {
            "You're welcome! 😊 I'm happy to help with your legal analysis.",
            "My pleasure! 🤖 That's what I'm here for - making legal language accessible.",
            "Anytime! ⚖️ Don't hesitate to ask for more legal assistance.",
            "Glad I could help! 📜 JustiFi is always ready to assist.",
            "You're very welcome! 🎯 Feel free to ask for more legal analysis anytime."
        };
        return responses[random.nextInt(responses.length)];
    }

    private String generateTimeResponse() {
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy 'at' h:mm a");
        return "The current time is " + now.format(formatter) + ". ⏰\n\n" +
               "I'm JustiFi, your legal AI assistant, ready to help you analyze legal clauses whenever you need me!";
    }

    private String generateHelpResponse() {
        return "🤖 **JustiFi Legal AI Assistant** - Here's what I can do:\n\n" +
               "**📋 Legal Analysis Capabilities:**\n" +
               "• **Explain** - Break down complex legal language into simple terms\n" +
               "• **Summarize** - Extract key points and obligations from contracts\n" +
               "• **Risk Analysis** - Identify potential legal issues and risks\n" +
               "• **FAQ Generation** - Create common questions and answers about clauses\n" +
               "• **Vector Search** - Find similar clauses for comparison\n\n" +
               "**🚀 Advanced Features:**\n" +
               "• Distributed processing across multiple nodes\n" +
               "• Real-time AI analysis using LLaMA 3.1 70B model\n" +
               "• Professional chat interface\n\n" +
               "**💡 How to use:**\n" +
               "Simply paste any legal clause or contract text, and I'll analyze it for you!\n\n" +
               "Ready to get started? Just share a legal clause! ⚖️";
    }
}

