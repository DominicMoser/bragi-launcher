#!/bin/bash

# Exit on any error
set -e

# Optional: go to project directory (edit as needed)
cd /path/to/your/project || exit 1

echo "🔄 Pulling latest code..."
git pull

echo "⚙️ Building shadow JAR..."
./gradlew shadowJar

JAR_PATH="build/libs/bragi-1.0.jar"

if [[ ! -f "$JAR_PATH" ]]; then
  echo "❌ JAR not found at $JAR_PATH"
  exit 1
fi

echo "🚀 Running $JAR_PATH..."
java -jar "$JAR_PATH"