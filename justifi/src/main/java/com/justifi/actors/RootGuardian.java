package com.justifi.actors;

import akka.actor.typed.Behavior;
import akka.actor.typed.ActorRef;
import akka.actor.typed.javadsl.*;

public class RootGuardian extends AbstractBehavior<Void> {

    public static Behavior<Void> create() {
        return Behaviors.setup(RootGuardian::new);
    }

    private final ActorRef<UserSessionActor.Command> userSessionActor;
    private final ActorRef<LoggerActor.Log> loggerActor;
    private final ActorRef<DistributedTaskCoordinator.Command> distributedTaskCoordinator;

    private RootGuardian(ActorContext<Void> context) {
        super(context);

        loggerActor = context.spawn(LoggerActor.create(), "LoggerActor");
        userSessionActor = context.spawn(UserSessionActor.create(loggerActor), "UserSessionActor");
        distributedTaskCoordinator = context.spawn(DistributedTaskCoordinator.create(), "DistributedTaskCoordinator");
        context.getLog().info("RootGuardian started and spawned UserSessionActor, LoggerActor, and DistributedTaskCoordinator");
    }

    @Override
    public Receive<Void> createReceive() {
        return newReceiveBuilder().build();
    }

    public ActorRef<UserSessionActor.Command> getUserSessionActor() {
        return userSessionActor;
    }

    public ActorRef<LoggerActor.Log> getLoggerActor() {
        return loggerActor;
    }

    public ActorRef<DistributedTaskCoordinator.Command> getDistributedTaskCoordinator() {
        return distributedTaskCoordinator;
    }
}