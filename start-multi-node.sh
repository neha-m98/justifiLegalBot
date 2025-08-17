#!/bin/bash

echo "🚀 Starting JustiFi Multi-Node Akka Cluster..."
echo "============================================="

start_node1() {
    local node_type=$1
    local port=$2
    local http_port=$3
    local config_file=$4
    
    echo "📡 Starting $node_type on cluster port $port, HTTP port $http_port (Maven approach)..."
    cd justifi
    
    # Use Maven approach for Node 1
    nohup mvn clean compile exec:java \
        -Dexec.mainClass="com.justifi.MultiNodeMain" \
        -Dexec.args="$node_type" \
        -Dconfig.resource="$config_file" \
        -Dakka.config.resource="$config_file" \
        -Dakka.remote.artery.canonical.port="$port" \
        -Dakka.http.server.bind-port="$http_port" \
        > "../logs/$node_type.log" 2>&1 &
    
    local pid=$!
    echo $pid > "../logs/$node_type.pid"
    echo "✅ $node_type started with PID: $pid"
    cd ..
}



mkdir -p logs

echo "🧹 Cleaning up existing processes..."
pkill -f "MultiNodeMain" 2>/dev/null
pkill -f "Node2Main" 2>/dev/null
sleep 2

# Start Node 1 using Maven approach
start_node1 "node1" "25520" "8080" "application.conf"
echo "⏳ Waiting for Node 1 to start up..."
sleep 10

# Build JAR file first (required for Node 2)
echo "🔨 Building JAR file for Node 2..."
cd justifi
mvn clean package -DskipTests > ../logs/jar-build.log 2>&1
cd ..
echo "✅ JAR file built successfully"

# Start Node 2 using JAR approach (exact working command)
echo "📡 Starting node2 on cluster port 25521, HTTP port 8081 (JAR approach)..."
nohup java -Dconfig.resource=application2.conf -cp justifi/target/legal-assistant-bot-1.0-SNAPSHOT.jar com.justifi.Node2Main > logs/node2-jar.log 2>&1 &
NODE2_PID=$!
echo $NODE2_PID > "logs/node2-jar.pid"
echo "✅ node2 started with PID: $NODE2_PID (JAR approach)"
echo "⏳ Waiting for Node 2 to start up..."
sleep 10

echo ""
echo "🎯 Cluster Status:"
echo "=================="
echo "📡 Node 1: Cluster port 25520, HTTP port 8080 (Maven approach)"
echo "📡 Node 2: Cluster port 25521, HTTP port 8081 (JAR approach)"
echo "🌐 Frontend: http://localhost:3000"
echo ""

echo "🧪 Testing cluster nodes..."
sleep 5
./test-cluster-nodes.sh

echo ""
echo "📊 Process Status:"
echo "=================="
ps aux | grep -E "(MultiNodeMain|Node2Main|java.*justifi)" | grep -v grep || echo "No JustiFi processes found"

echo ""
echo "📋 Log Files:"
echo "============="
echo "📄 Node 1 logs: logs/node1.log"
echo "📄 Node 2 logs: logs/node2-jar.log"
echo ""
echo "🔧 To stop the cluster: ./stop-multi-node.sh"
echo "🔧 To view logs: tail -f logs/node1.log or tail -f logs/node2-jar.log"
