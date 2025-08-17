package com.justifi;

import akka.actor.typed.Behavior;
import akka.actor.typed.javadsl.Behaviors;
import com.justifi.actors.LegalLLMActor;

public class MockLegalLLMActor {

    public static Behavior<LegalLLMActor.Command> create() {
        return Behaviors.receiveMessage(msg -> {
            if (msg instanceof LegalLLMActor.SimplifyClause) {
                LegalLLMActor.SimplifyClause simplify = (LegalLLMActor.SimplifyClause) msg;
                simplify.replyTo.tell(new LegalLLMActor.Response("Simplified clause for: " + simplify.clauseText));
            } else if (msg instanceof LegalLLMActor.SummarizeClause) {
                LegalLLMActor.SummarizeClause summarize = (LegalLLMActor.SummarizeClause) msg;
                summarize.replyTo.tell(new LegalLLMActor.Response("Summary for: " + summarize.clauseText));
            } else if (msg instanceof LegalLLMActor.DetectRiskClause) {
                LegalLLMActor.DetectRiskClause detect = (LegalLLMActor.DetectRiskClause) msg;
                detect.replyTo.tell(new LegalLLMActor.Response("Risk detection for: " + detect.clauseText));
            } else if (msg instanceof LegalLLMActor.AnswerFAQ) {
                LegalLLMActor.AnswerFAQ faq = (LegalLLMActor.AnswerFAQ) msg;
                faq.replyTo.tell(new LegalLLMActor.Response("FAQ answer for: " + faq.clauseText));
            }
            return Behaviors.same();
        });
    }
}
