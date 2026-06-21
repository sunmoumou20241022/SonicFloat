#!/bin/sh
# Gradle wrapper stub - download if not present
GRADLE_VERSION="8.9"
GRADLE_HOME="$HOME/.gradle/wrapper/dists/gradle-${GRADLE_VERSION}-bin"
GRADLE_ZIP="https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip"

if [ ! -f "${GRADLE_HOME}/gradle-${GRADLE_VERSION}/bin/gradle" ]; then
    echo "Downloading Gradle ${GRADLE_VERSION}..."
    mkdir -p "${GRADLE_HOME}"
    TMPFILE=$(mktemp)
    curl -fsSL "${GRADLE_ZIP}" -o "${TMPFILE}"
    unzip -q "${TMPFILE}" -d "${GRADLE_HOME}"
    rm "${TMPFILE}"
fi

exec "${GRADLE_HOME}/gradle-${GRADLE_VERSION}/bin/gradle" "$@"
