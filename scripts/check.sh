#!/bin/bash
# Quality gate for Crossdrive Android (Constitution §10).
set -euo pipefail
cd "$(dirname "$0")/.."

if [ -z "${JAVA_HOME:-}" ]; then
  if [ -d "/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home" ]; then
    export JAVA_HOME="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
    export PATH="$JAVA_HOME/bin:$PATH"
  elif [ -d "/Applications/Android Studio.app/Contents/jbr/Contents/Home" ]; then
    export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
    export PATH="$JAVA_HOME/bin:$PATH"
  fi
fi

if [ -z "${ANDROID_HOME:-}" ] && [ -d "$HOME/Library/Android/sdk" ]; then
  export ANDROID_HOME="$HOME/Library/Android/sdk"
fi

if [ "${1:-}" = "test" ]; then
  ./gradlew testDebugUnitTest
  exit 0
fi

if [ "${1:-}" = "androidTest" ]; then
  ./gradlew connectedDebugAndroidTest
  exit 0
fi

echo "==> 1/5 Secrets & hygiene scan"
bash scripts/check-secrets.sh

echo "==> 2/5 ktlint & detekt"
./gradlew ktlintCheck detekt

echo "==> 3/5 Android Lint"
./gradlew lintDebug

echo "==> 4/5 Unit tests"
./gradlew testDebugUnitTest

echo "==> 5/5 Assemble debug & release"
./gradlew assembleDebug assembleRelease

echo "check.sh: ALL GREEN"
