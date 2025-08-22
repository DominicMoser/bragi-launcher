#!/bin/bash

cd "$(dirname "$0")" || exit 1
JAR_PATH="build/libs/bragi-launcher.jar"

if [[ ! -f "$JAR_PATH" ]]; then
  echo "❌ JAR not found at $JAR_PATH"
  exit 1
fi

echo "🚀 Running $JAR_PATH..."
java -jar "$JAR_PATH"
