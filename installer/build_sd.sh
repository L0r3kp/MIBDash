#!/bin/sh
# Builds the MIBDash SD card:  sh installer/build_sd.sh <version>  ->  out/MIBDash_<version>/karta_SD
#
# Needs (not in git):
#   mmi/build/ClusterMapProbe.jar       sh mmi/build.sh
#   assets/skin0..2.yuv.gz, font.bin    python3 mmi/gen/gen_p4.py (Inter fonts, OFL, see THIRD_PARTY.md)
#   assets/stream-player                MIB Cluster Map v1.2.4 release, unmodified
#   assets/libdmdt_flush.so             built from MIB Cluster Map's dmdt_flush/dmdt_flush.c
#   assets/esp/firmware.bin             optional: the ESP32 program (version in assets/esp/version.txt)
set -e
cd "$(dirname "$0")/.."
V=$1
[ -n "$V" ] || { echo "version?"; exit 1; }
A=assets
OUT=out/MIBDash_$V
CARD=$OUT/karta_SD
rm -rf "$OUT"; mkdir -p "$CARD/MIBDash/final" "$CARD/MIBDash/GEM" "$CARD/MIBDash/files"
F=$CARD/MIBDash/files
cp mmi/build/ClusterMapProbe.jar $F/MIBDash.jar
sed "s/@VERSION@/$V/g" installer/mibdash.sh > $F/mibdash.sh
cp installer/menu.sh installer/need.txt mmi/res/dtc.txt installer/player/gal_dualscreen.conf installer/player/stream-player.NOTICE.txt $F/
cp LICENSE $F/stream-player.LICENSE.txt
for f in skin0.yuv.gz skin1.yuv.gz skin2.yuv.gz font.bin stream-player libdmdt_flush.so; do cp $A/$f $F/; done
cp installer/sd/mibdash.esd installer/sd/mibdash_en.esd $F/ ; cp installer/sd/mibdash.esd $CARD/MIBDash/GEM/
cp installer/sd/finalScript.sh installer/sd/update_run.sh $CARD/MIBDash/final/
cp installer/sd/mib2-toolbox.LICENSE.txt $CARD/MIBDash/
sed "s/@VERSION@/$V/g" installer/sd/CZYTAJ.txt > $CARD/MIBDash/CZYTAJ.txt
sed "s/@VERSION@/$V/g" installer/sd/README.txt > $CARD/MIBDash/README.txt
if [ -f $A/esp/firmware.bin ]; then
    mkdir -p $F/esp
    cp $A/esp/firmware.bin $A/esp/version.txt $F/esp/
    md5sum $F/esp/firmware.bin | cut -c1-32 > $F/esp/firmware.md5
fi
(cd $F && find . -type f ! -name files.txt | sed 's|^\./||' | sort | while read f; do echo "$f $(wc -c < "$f" | tr -d ' ')"; done > files.txt)
python3 installer/make_metainfo.py $CARD $V
echo "$CARD"
