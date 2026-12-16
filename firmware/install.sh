#!/system/bin/sh
SYS_BIN="/system/bin"
SYS_APP="/system/app"
SYS_XBIN="/system/xbin"
TMP="/tmp"
DATA_TMP="/data/local/tmp"
TMP_PACK="$DATA_TMP/package"
BUSYBOX="$SYS_BIN/busybox"
CP="$BUSYBOX cp"
RM="$BUSYBOX rm"
SED="$BUSYBOX sed"
CHMOD="$BUSYBOX chmod"
CHOWN="$BUSYBOX chown"
SLEEP="$BUSYBOX sleep"
P7Z="$TMP/7z"

FILE_PACKAGE="$TMP/package.7z"
FILE_YANTU="$SYS_BIN/yantu.sh"
FILE_FIREWALL="$SYS_BIN/fire_wall_control.sh"

TMP_SU="$TMP_PACK/system/xbin/su"
FILE_SU="$SYS_XBIN/su"
FILE_DAEMONSU="$SYS_XBIN/daemonsu"

TMP_LICENSE="$TMP_PACK/system/license.bin"
FILE_LICENSE="/system/license.bin"

TMP_LAUNCHER="$TMP_PACK/system/app/Launcher.apk"
FILE_LAUNCHER="$SYS_APP/Launcher.apk"
FILE_LAUNCHER_ODEX="$SYS_APP/Launcher.odex"

TMP_CARLIFE="$TMP_PACK/system/app/CarLife.apk"
FILE_CARLIFE="$SYS_APP/CarLife.apk"

TMP_CARLIFE_SERVICE="$TMP_PACK/system/app/CarlifeService.apk"
FILE_CARLIFE_SERVICE="$SYS_APP/CarlifeService.apk"

$P7Z x -o$DATA_TMP $FILE_PACKAGE

$SLEEP 5

if [ -f "$FILE_FIREWALL" ]; then
    $RM "$FILE_FIREWALL"
fi
if [ -f "$FILE_LAUNCHER" ]; then
    $RM "$FILE_LAUNCHER"
fi
if [ -f "$FILE_LAUNCHER_ODEX" ]; then
    $RM "$FILE_LAUNCHER_ODEX"
fi
$CP $TMP_LAUNCHER $FILE_LAUNCHER
$CHOWN 0:0 $FILE_LAUNCHER
$CHMOD 0644 $FILE_LAUNCHER

if [ -f "$FILE_CARLIFE" ]; then
    $RM "$FILE_CARLIFE"
fi
$CP $TMP_CARLIFE $FILE_CARLIFE
$CHOWN 0:0 $FILE_CARLIFE
$CHMOD 0644 $FILE_CARLIFE

if [ -f "$FILE_CARLIFE_SERVICE" ]; then
    $RM "$FILE_CARLIFE_SERVICE"
fi
$CP $TMP_CARLIFE_SERVICE $FILE_CARLIFE_SERVICE
$CHOWN 0:0 $FILE_CARLIFE_SERVICE
$CHMOD 0644 $FILE_CARLIFE_SERVICE

if [ -f "$FILE_SU" ]; then
    $RM "$FILE_SU"
fi
if [ -f "$FILE_DAEMONSU" ]; then
    $RM "$FILE_DAEMONSU"
fi
$CP $TMP_SU $FILE_SU
$CP $TMP_SU $FILE_DAEMONSU
$CHOWN 0:0 $FILE_SU
$CHOWN 0:0 $FILE_DAEMONSU
$CHMOD 6755 $FILE_SU
$CHMOD 6755 $FILE_DAEMONSU

if [ -f "$FILE_LICENSE" ]; then
    $RM "$FILE_LICENSE"
fi
$CP $TMP_LICENSE $FILE_LICENSE
$CHOWN 0:0 $FILE_LICENSE
$CHMOD 0644 $FILE_LICENSE

$SED -i '/^# touka su script begin/,/^# touka su script end$/d' $FILE_YANTU

echo "# touka su script begin" >> $FILE_YANTU
echo "$FILE_DAEMONSU --auto-daemon &" >> $FILE_YANTU
echo "stop firewallcontrol" >> $FILE_YANTU
echo "touch /data/appdebug" >> $FILE_YANTU
echo "touch /sdcard/hbdisable" >> $FILE_YANTU
echo "# touka su script end" >> $FILE_YANTU

$RM -rf $TMP_PACK

echo "success"
