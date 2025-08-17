#!/bin/bash

echo "🧪 Testing JustiFi Cluster Nodes..."
echo "=================================="

# Test Node 1 (Port 8080)
echo "📡 Testing Node 1 (Port 8080)..."
if curl -s http://localhost:8080 > /dev/null; then
    echo "✅ Node 1 is running and responding"
else
    echo "❌ Node 1 is not responding"
fi

# Test Node 2 (Port 8081)
echo "📡 Testing Node 2 (Port 8081)..."
if curl -s http://localhost:8081 > /dev/null; then
    echo "✅ Node 2 is running and responding"
else
    echo "❌ Node 2 is not responding"
fi

# Test Frontend (Port 3000)
echo "🌐 Testing Frontend (Port 3000)..."
if curl -s http://localhost:3000 > /dev/null; then
    echo "✅ Frontend is running and responding"
else
    echo "❌ Frontend is not responding"
fi

echo ""
echo "🎯 Quick Status Check Complete!"
