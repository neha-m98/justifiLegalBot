#!/bin/bash

echo "🚀 Setting up Git LFS for large files..."

# Check if git-lfs is installed
if ! command -v git-lfs &> /dev/null; then
    echo "❌ Git LFS is not installed. Please install it first:"
    echo "   macOS: brew install git-lfs"
    echo "   Ubuntu: sudo apt-get install git-lfs"
    echo "   Windows: Download from https://git-lfs.github.com/"
    exit 1
fi

# Initialize Git LFS
git lfs install

# Track large file types
git lfs track "justifi/target/*.jar"
git lfs track "*.jar"
git lfs track "*.zip"
git lfs track "*.tar.gz"

# Create .gitattributes if it doesn't exist
if [ ! -f .gitattributes ]; then
    echo "📄 Creating .gitattributes..."
    cat > .gitattributes << EOF
# Auto detect text files and perform LF normalization
* text=auto

# Java archives
*.jar filter=lfs diff=lfs merge=lfs -text
*.war filter=lfs diff=lfs merge=lfs -text
*.ear filter=lfs diff=lfs merge=lfs -text

# Archives
*.zip filter=lfs diff=lfs merge=lfs -text
*.tar.gz filter=lfs diff=lfs merge=lfs -text
*.rar filter=lfs diff=lfs merge=lfs -text

# Large binaries
*.exe filter=lfs diff=lfs merge=lfs -text
*.dll filter=lfs diff=lfs merge=lfs -text
*.so filter=lfs diff=lfs merge=lfs -text
*.dylib filter=lfs diff=lfs merge=lfs -text
EOF
fi

# Add .gitattributes to git
git add .gitattributes
git add .gitignore

echo "✅ Git LFS setup complete!"
echo ""
echo "📋 Next steps:"
echo "1. Run ./clean-repo.sh to remove existing large files"
echo "2. Re-add large files with LFS: git add justifi/target/*.jar"
echo "3. Commit and push"
