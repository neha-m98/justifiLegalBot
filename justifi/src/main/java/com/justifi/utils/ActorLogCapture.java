package com.justifi.utils;

import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;

public class ActorLogCapture {
    
    public static class ActorLog {
        public final String message;
        public final String timestamp;
        public final String nodeId;
        public final String nodeNumber;
        public final String actorType;
        public final String logLevel;
        
        public ActorLog(String message, String nodeId, String nodeNumber, String actorType, String logLevel) {
            this.message = message;
            this.timestamp = LocalDateTime.now().toString();
            this.nodeId = nodeId;
            this.nodeNumber = nodeNumber;
            this.actorType = actorType;
            this.logLevel = logLevel;
        }
    }
    
    private static final ConcurrentLinkedQueue<ActorLog> logQueue = new ConcurrentLinkedQueue<>();
    private static final int MAX_LOGS = 500;
    
    public static void captureLog(String message, String nodeId, String nodeNumber, String actorType, String logLevel) {
        ActorLog log = new ActorLog(message, nodeId, nodeNumber, actorType, logLevel);
        logQueue.offer(log);
        
        // Keep only the last MAX_LOGS entries
        while (logQueue.size() > MAX_LOGS) {
            logQueue.poll();
        }
    }
    
    public static List<ActorLog> getRecentLogs(int maxLogs) {
        List<ActorLog> logs = new ArrayList<>();
        int count = 0;
        
        for (ActorLog log : logQueue) {
            if (count >= maxLogs) break;
            logs.add(0, log); // Add to beginning to maintain reverse chronological order
            count++;
        }
        
        return logs;
    }
    
    public static Map<String, Object> getLogsSummary() {
        List<ActorLog> recentLogs = getRecentLogs(50);
        Map<String, Object> summary = new HashMap<>();
        
        summary.put("totalLogs", logQueue.size());
        summary.put("recentLogs", recentLogs);
        summary.put("node1Logs", recentLogs.stream().filter(log -> "1".equals(log.nodeNumber)).count());
        summary.put("node2Logs", recentLogs.stream().filter(log -> "2".equals(log.nodeNumber)).count());
        summary.put("timestamp", LocalDateTime.now().toString());
        
        return summary;
    }
    
    public static void clearLogs() {
        logQueue.clear();
    }
}
