#!/bin/bash
# Runs the in-game self test: loads the "New World" save, opens the editor, writes run/animator-selftest.png, exits.
cd "$(dirname "$0")"
rm -f run/animator-selftest.png
export JAVA_TOOL_OPTIONS="-Dkhoa.animator.autotest=1"
./gradlew.bat runClient --console=plain --args="--quickPlaySingleplayer \"New World\"" > run-log.txt 2>&1
unset JAVA_TOOL_OPTIONS
grep -E "selftest|Exception|ERROR|FAILED" run-log.txt | grep -v Realms | head -40
