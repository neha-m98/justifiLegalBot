#!/bin/bash

echo "🛑 Stopping JustiFi Multi-Node Akka Cluster..."
echo "============================================="

# Kill all MultiNodeMain processes
echo "🧹 Stopping all cluster nodes..."
pkill -f "MultiNodeMain"

# Kill Node2Main processes (JAR approach)
echo "🧹 Stopping Node2Main processes..."
pkill -f "Node2Main"

# Kill any remaining Java processes related to JustiFi
echo "🧹 Cleaning up Java processes..."
pkill -f "java.*justifi"

# Wait a moment for processes to stop
sleep 3

echo "✅ Cluster stopped successfully!"
echo ""
echo "📊 Remaining processes:"
ps aux | grep -E "(MultiNodeMain|Node2Main|java.*justifi)" | grep -v grep || echo "No JustiFi processes running"
