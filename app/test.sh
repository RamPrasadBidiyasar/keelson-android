#!/usr/bin/env bash
# Runs the JVM unit tests. Usage: ./test.sh [-Dtest=ClassName]
set -euo pipefail
cd "$(dirname "$0")"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
if [[ -z "${JAVA_HOME:-}" && -x /usr/libexec/java_home ]]; then export JAVA_HOME="$(/usr/libexec/java_home)"; fi
exec mvn -B -q test "$@"
