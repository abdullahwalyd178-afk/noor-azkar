#!/bin/bash
# Compares offline prayer-time math with aladhan.org (method 5, Cairo 30.0444,31.2357) values captured on 2026-11-30.
set -e
cd "$(dirname "$0")"; mkdir -p /tmp/ptt && cp PrayerTimes_core.java /tmp/ptt/PrayerTimes.java && javac -encoding UTF-8 -d /tmp/ptt /tmp/ptt/PrayerTimes.java
check(){ out=$(java -Dfile.encoding=UTF-8 -cp /tmp/ptt PrayerTimes $1 $2 $3 30.0444 31.2357 $4 | awk '{print $2}' | tr '\n' ' '); python3 - "$out" "$5" <<'PY'
import sys
a=[int(x[:2])*60+int(x[3:]) for x in sys.argv[1].split()]; b=[int(x[:2])*60+int(x[3:]) for x in sys.argv[2].split()]
d=max(abs(x-y) for x,y in zip(a,b)); print('max diff min',d); sys.exit(0 if d<=1 else 1)
PY
}
check 2026 11 30 2 "05:01 06:32 11:44 14:36 16:55 18:17"
check 2026 6 21 3 "04:08 05:54 12:57 16:32 19:59 21:33"
check 2026 1 15 2 "05:21 06:52 12:04 14:57 17:17 18:39"
echo PRAYER OK
