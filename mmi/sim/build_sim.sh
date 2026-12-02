#!/bin/sh
# MIBDash PC simulator: the real MIBDash classes + desktop stand-ins + Sim.
# Output: sim/out/MIBDash_Symulator/ (jar, dane/, Symulator.bat, CZYTAJ.txt) and a zip.
set -e
cd "$(dirname "$0")/.."   # = mmi/
P6=${P6:?ustaw P6 = folder z skin0..2.yuv.gz i font.bin}
rm -rf sim/build sim/out
mkdir -p sim/build/classes sim/out/MIBDash_Symulator/dane/mnt/persist/mibdash sim/out/MIBDash_Symulator/dane/tmp
find src sim/src -name '*.java' > sim/build/files.txt
javac -encoding UTF-8 --release 8 -nowarn -d sim/build/classes \
  -sourcepath sim/stubs:src:stubs @sim/build/files.txt $(find sim/stubs -name '*.java')
printf 'Main-Class: local.mibdash.Sim\n' > sim/build/manifest.txt
(cd sim/build/classes && jar cfm ../../out/MIBDash_Symulator/MIBDash_Symulator.jar ../manifest.txt .)
for f in skin0.yuv.gz skin1.yuv.gz skin2.yuv.gz font.bin; do cp "$P6/$f" sim/out/MIBDash_Symulator/dane/mnt/persist/mibdash/; done
cp res/dtc.txt sim/out/MIBDash_Symulator/dane/mnt/persist/mibdash/
cp sim/Symulator.bat sim/CZYTAJ.txt sim/out/MIBDash_Symulator/
(cd sim/out && zip -qr MIBDash_Symulator.zip MIBDash_Symulator)
echo "sim/out/MIBDash_Symulator.zip"
