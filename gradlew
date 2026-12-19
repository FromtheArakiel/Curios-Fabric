#!/bin/sh

APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd) || exit 1

if [ -n "$JAVA_HOME" ]; then
    JAVACMD="$JAVA_HOME/bin/java"
else
    JAVACMD=java
fi

if [ ! -x "$JAVACMD" ] && ! command -v "$JAVACMD" >/dev/null 2>&1; then
    echo "ERROR: Java was not found. Set JAVA_HOME to a Java 25 installation." >&2
    exit 1
fi

exec "$JAVACMD" "-Xmx64m" "-Xms64m" \
    "-Dorg.gradle.appname=gradlew" \
    -jar "$APP_HOME/gradle/wrapper/gradle-wrapper.jar" "$@"
