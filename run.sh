#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"

if ! command -v javac >/dev/null 2>&1; then
    if [ -x "$HOME/.local/jdk/jdk-17/bin/javac" ]; then
        export JAVA_HOME="$HOME/.local/jdk/jdk-17"
        export PATH="$JAVA_HOME/bin:$PATH"
    else
        echo "JDK not found. Install JDK 8+ or set JAVA_HOME." >&2
        exit 1
    fi
fi

CP="out:lib/*"
mkdir -p out
javac -cp "$CP" -d out $(find src -name "*.java")
java -cp "$CP" railway.Main
