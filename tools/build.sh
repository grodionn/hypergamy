#!/bin/bash
# tools/build.sh PORT...: builds the named ports one after another and copies each jar to dist/.
cd "$(dirname "$0")/.."; mkdir -p dist build-logs; bad=0
for p in "$@"; do
  case $p in *-26.*) g=gradle9; export JAVA_HOME="C:/Program Files/BellSoft/LibericaJDK-25-Full";; *) g=gradle8; export JAVA_HOME="C:/Program Files/BellSoft/LibericaJDK-21-Full";; esac
  if ./$g/gradlew -p ports/$p build --console=plain --max-workers=4 > build-logs/$p.log 2>&1; then
    rm -f dist/hypergamy-${p%%-*}-mc${p#*-}-*.jar; cp ports/$p/build/libs/hypergamy-${p%%-*}-mc${p#*-}-*[0-9].jar dist/ && echo "OK   $p"
  else echo "FAIL $p"; bad=1; grep -E "error:|warning: \[removal|What went wrong|^> |^   > " -A2 build-logs/$p.log | head -${LINES_MAX:-60}; fi
done; exit $bad
