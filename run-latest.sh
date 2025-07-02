#!/bin/bash

# Exit on any error
set -e

# Optional: go to project directory (edit as needed)
echo "🔄 Pulling latest code..."
git pull

echo "⚙️ Building shadow JAR..."
./gradlew shadowJar --refresh-dependencies
./run.sh