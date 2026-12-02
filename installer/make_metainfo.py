#!/usr/bin/env python3
"""metainfo2.txt for the MIBDash SD card (REM > Update > SD).

    python3 make_metainfo.py <card dir> <version>

Same format as MIB Cluster Map (GPLv3) and the MQB Coding MIB2 Toolbox (MIT),
which install the same way on a stock unit: the toolbox's signed header,
unchanged, then a [common] section naming our final script. SHA-1 checksums.
"""
import hashlib, os, sys

def sha1(p):
    return hashlib.sha1(open(p, "rb").read()).hexdigest()

card, version = sys.argv[1], sys.argv[2]
here = os.path.dirname(os.path.abspath(__file__))
header = open(os.path.join(here, "sd", "metainfo2_signed_header.bin"), "rb").read()
final_dir = os.path.join(card, "MIBDash", "final")
script = os.path.join(final_dir, "finalScript.sh")
esd = os.path.join(card, "MIBDash", "GEM", "mibdash.esd")
for p in [esd] + [os.path.join(final_dir, n) for n in os.listdir(final_dir)]:
    d = open(p, "rb").read()
    if b"\r" in d or any(c > 127 for c in d):
        sys.exit(f"{p}: must be LF and ASCII")
names = sorted(n for n in os.listdir(final_dir) if n.endswith(".sh"))
hashes = "".join(f'FileName = "{n}"\nFileSize = "{os.path.getsize(os.path.join(final_dir, n))}"\n'
                 f'CheckSum = "{sha1(os.path.join(final_dir, n))}"\n\n' for n in names)
hpath = os.path.join(final_dir, "hashes.txt")
open(hpath, "w", newline="\n").write(hashes)
dir_size = sum(os.path.getsize(os.path.join(final_dir, n)) for n in names) + os.path.getsize(hpath)
numeric = "".join(c for c in version if c.isdigit()) or "1"
body = f'''[common]
skipSaveTrainName = "true"
vendor = "MQB.Coding"
skipCheckSignatureAndVariant = "true"
region = "Europe"
region2 = "RoW"
region3 = "USA"
region4 = "Japan"
region5 = "China"
region6 = "Taiwan"
variant = "FM?-*-*-*-*"
release = "MIBDash {version}"
skipMetaCRC = "true"
skipFileCopyCrc = "true"
skipCheckVariant = "true"
skipCheckRegion = "true"
FinalScript = "./MIBDash/final/finalScript.sh"
FinalScriptChecksum = "{sha1(script)}"
FinalScriptMaxTime = "120"
FinalScriptName = "Final Script"

[MIBDash\\final\\Dir]
FileSize = "{dir_size}"
CheckSum = "{sha1(hpath).upper()}"

[MIBDash]
VendorInfo = "MQB.Coding"
DeviceDescription = "MIBDash"
DownloadGroup = "MIBDash"

[MIBDash\\GEM\\0\\default\\File]
checkUpdate = "true"
CheckSumSize = "524288"
CheckSum = "{sha1(esd)}"
FileSize = "{os.path.getsize(esd)}"
Version = "{numeric}"
Source = "../../mibdash.esd"
Destination = "/net/mmx/mnt/app/eso/hmi/engdefs/mibdash.esd"
DisplayName = "MIBDash"
DeleteDestinationDirBeforeCopy = "false"
UpdateOnlyExisting = "false"
'''
out = header + body.replace("\n", "\r\n").encode("ascii")
open(os.path.join(card, "metainfo2.txt"), "wb").write(out)
print(f"metainfo2.txt: {len(out)} bytes")
