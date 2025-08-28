#!/bin/bash

echo "🧹 Cleaning repository secrets and large files..."

# Create backup
echo "📋 Creating backup branch..."
git branch backup-$(date +%Y%m%d-%H%M%S)

# Remove sensitive files from git tracking
echo "🔒 Removing secrets from git tracking..."
git rm --cached .env 2>/dev/null || echo ".env already removed"
git rm --cached justifi/.env 2>/dev/null || echo "justifi/.env already removed"
git rm --cached justifi/logs/node2-jar.log 2>/dev/null || echo "justifi/logs/node2-jar.log already removed"
git rm --cached logs/node1.log 2>/dev/null || echo "logs/node1.log already removed"
git rm --cached logs/node2-jar.log 2>/dev/null || echo "logs/node2-jar.log already removed"

# Remove large JAR files
echo "📦 Removing large JAR files..."
git rm --cached justifi/target/legal-assistant-bot-1.0-SNAPSHOT.jar 2>/dev/null || echo "JAR already removed"
git rm --cached justifi/target/original-legal-assistant-bot-1.0-SNAPSHOT.jar 2>/dev/null || echo "Original JAR already removed"

# Create .gitattributes for LFS if needed
echo "🗂️ Setting up Git LFS for future large files..."
git lfs install 2>/dev/null || echo "Git LFS not installed, skipping..."

# Add updated .gitignore
git add .gitignore

# Commit changes
echo "💾 Committing changes..."
git commit -m "Remove secrets and large files from repository

- Remove .env files containing API keys
- Remove log files with sensitive data
- Remove large JAR files (use Git LFS or build artifacts)
- Update .gitignore to prevent future issues"

echo "✅ Repository cleaned successfully!"
echo ""
echo "Next steps:"
echo "1. Review the changes with: git log --oneline -5"
echo "2. If you need to clean git history, run: git filter-branch command"
echo "3. Push changes: git push origin main"
echo ""
echo "⚠️  If push fails due to history rewrite, you may need to force push:"
echo "   git push origin main --force"
echo ""
echo "🔙 To restore from backup if needed:"
echo "   git checkout backup-[timestamp]"
