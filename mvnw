#!/bin/sh

set -eu

MAVEN_PROJECTBASEDIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
WRAPPER_JAR="$MAVEN_PROJECTBASEDIR/.mvn/wrapper/maven-wrapper.jar"
PROPERTIES="$MAVEN_PROJECTBASEDIR/.mvn/wrapper/maven-wrapper.properties"
WRAPPER_URL="https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.3.2/maven-wrapper-3.3.2.jar"

if [ ! -r "$PROPERTIES" ]; then
  echo "Maven Wrapper configuration was not found." >&2
  exit 1
fi

CONFIGURED_URL=$(sed -n 's/^wrapperUrl=//p' "$PROPERTIES" | head -n 1)
if [ -n "$CONFIGURED_URL" ]; then
  WRAPPER_URL=$CONFIGURED_URL
fi

if [ ! -r "$WRAPPER_JAR" ]; then
  echo "Downloading Maven Wrapper from $WRAPPER_URL"
  if command -v curl >/dev/null 2>&1; then
    curl --fail --location --silent --show-error "$WRAPPER_URL" --output "$WRAPPER_JAR"
  elif command -v wget >/dev/null 2>&1; then
    wget --quiet "$WRAPPER_URL" --output-document="$WRAPPER_JAR"
  else
    echo "Install curl or wget to download Maven Wrapper." >&2
    exit 1
  fi
fi

if [ -n "${JAVA_HOME:-}" ]; then
  JAVA_CMD="$JAVA_HOME/bin/java"
else
  JAVA_CMD=$(command -v java || true)
fi
if [ -z "$JAVA_CMD" ] || [ ! -x "$JAVA_CMD" ]; then
  echo "Java was not found. Install Java 21 and set JAVA_HOME." >&2
  exit 1
fi

exec "$JAVA_CMD" ${MAVEN_OPTS:-} ${MAVEN_DEBUG_OPTS:-} \
  -classpath "$WRAPPER_JAR" \
  "-Dmaven.multiModuleProjectDirectory=$MAVEN_PROJECTBASEDIR" \
  org.apache.maven.wrapper.MavenWrapperMain ${MAVEN_CONFIG:-} "$@"
