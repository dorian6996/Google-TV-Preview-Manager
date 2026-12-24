#!/bin/bash
# Fast logic check against the classes of the latest build.
set -eu
cd "$(dirname "$0")"
: "${JAVA_HOME:?JDK 17 required}"
: "${ANDROID_SDK_ROOT:?Android SDK required}"
b=$(ls -td build.*/manager/classes | head -1)
cp="$b:$ANDROID_SDK_ROOT/platforms/android-35/android.jar"
t=$(mktemp -d)
"$JAVA_HOME/bin/javac" -encoding UTF-8 -classpath "$cp" -d "$t" test/Check.java
"$JAVA_HOME/bin/java" -classpath "$t:$cp" local.gtvpm.manager.Check
# Every Russian string on screen needs its English pair.
if perl -CSD -Mutf8 -ne 'while(/(\bt\()?"([^"]*\p{Cyrillic}[^"]*)"/g){print "$.: $2\n" if !$1&&$2 ne "Русский"}' manager/Main.java | grep .; then echo "Не переведено" >&2; exit 1; fi
