package com.justifi;

import akka.actor.testkit.typed.javadsl.ActorTestKit;
import akka.actor.typed.ActorRef;
import akka.actor.typed.javadsl.Behaviors;
import akka.actor.typed.ActorSystem;
import com.justifi.actors.RootGuardian;
import com.justifi.actors.UserSessionActor;
import com.justifi.actors.UserSessionActor.Response;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

public class MessageFlowDemoTest {

    static ActorTestKit testKit;

    @BeforeAll
    public static void setup() {
        testKit = ActorTestKit.create();
    }

    @AfterAll
    public static void teardown() {
        testKit.shutdownTestKit();
    }

    @Test
    public void testMessageFlowExample() throws Exception {
        ActorSystem<Void> system = testKit.system();

        // Spawn RootGuardian which spawns UserSessionActor and LoggerActor
        ActorRef<Void> rootGuardian = system.systemActorOf(RootGuardian.create(), "RootGuardian", akka.actor.typed.Props.empty());

        // Get reference to UserSessionActor from RootGuardian (simulate by spawning separately)
        ActorRef<UserSessionActor.Command> userSessionActor = system.systemActorOf(
                Behaviors.setup(ctx -> UserSessionActor.create(ctx.spawnAnonymous(Behaviors.empty()))),
                "UserSessionActorTest",
                akka.actor.typed.Props.empty()
        );

        // Create a probe to receive the response
        var probe = testKit.createTestProbe(UserSessionActor.Response.class);

        // Send a UserQuery message to UserSessionActor using ask pattern
        userSessionActor.tell(new UserSessionActor.UserQuery("What is Akka Cluster?", probe.getRef()));

        // Expect a response within timeout
        Response response = probe.receiveMessage(java.time.Duration.ofSeconds(20));

        assertNotNull(response);
        System.out.println("Received response: " + response.answer);

        assertTrue(response.answer.length() > 0);
    }
}
