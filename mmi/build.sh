#!/bin/sh
# Builds ClusterMapProbe.jar for the unit: javac --release 8, then every class
# rewritten as version 46 without StackMapTable (tools/StripFrames.java).
# Checks the unit's J9 limits: no StringBuilder, no invokedynamic, no boxing.
set -e
cd "$(dirname "$0")"   # mmi/
rm -rf build/classes build/jar && mkdir -p build/classes build/jar
javac -encoding UTF-8 --release 8 -nowarn -d build/classes -sourcepath src:stubs \
    src/de/audi/tghu/development/Activator.java src/local/mibdash/*.java
for f in $(find build/classes -name '*.class'); do
    java --add-exports java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED tools/StripFrames.java "$f"
done
# only our classes go in the jar (stubs are the unit's own)
mkdir -p build/jar/de/audi/tghu/development build/jar/local/mibdash
cp build/classes/de/audi/tghu/development/Activator.class build/jar/de/audi/tghu/development/
cp build/classes/local/mibdash/*.class build/jar/local/mibdash/
bad=0
for f in $(find build/jar -name '*.class'); do
    out=$(javap -c -p -v "$f")
    echo "$out" | grep -q "major version: 46" || { echo "NOT v46: $f"; bad=1; }
    if echo "$out" | grep -E "StringBuilder|invokedynamic|Integer.valueOf|Long.valueOf|Boolean.valueOf|StringConcatFactory|\.class\b.*ldc" >/dev/null; then
        echo "FORBIDDEN in $f:"; echo "$out" | grep -E "StringBuilder|invokedynamic|Integer.valueOf|Long.valueOf|Boolean.valueOf|StringConcatFactory" | head -5; bad=1
    fi
done
[ $bad = 0 ] || { echo "build check FAILED"; exit 1; }
printf 'Manifest-Version: 1.0\nCreated-By: ClusterMap\n' > build/MANIFEST.MF
(cd build/jar && jar cfm ../ClusterMapProbe.jar ../MANIFEST.MF .)
ls -l build/ClusterMapProbe.jar  # = MIBDash.jar on the unit
