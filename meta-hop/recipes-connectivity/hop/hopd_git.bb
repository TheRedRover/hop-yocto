SUMMARY = "Wi-Fi setup over Bluetooth LE"
DESCRIPTION = "hopd lets a nearby configurator send Wi-Fi settings over an encrypted BLE \
channel and joins the network through NetworkManager."
HOMEPAGE = "https://github.com/TheRedRover/hop"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://LICENSE;md5=46318291f2f526e154b4d8d29fd7ff3e"

SRC_URI = "git://github.com/TheRedRover/hop.git;protocol=https;branch=main"
SRCREV = "5eeb4946076756417482e4c5a079d077241c12c3"
PV = "0.1+git"

S = "${WORKDIR}/git"

inherit cmake pkgconfig systemd

# zcbor generates the message codec at build time. hopd needs only the D-Bus constants header
# from NetworkManager, not libnm itself.
DEPENDS = "python3-zcbor-native openssl systemd networkmanager"

# Without the configurator option, only the library and hopd are built.
EXTRA_OECMAKE = "-DBUILD_TESTING=OFF"

SYSTEMD_SERVICE:${PN} = "hopd.service"

# hopd talks to both over D-Bus and exits if either is missing.
RDEPENDS:${PN} = "bluez5 networkmanager"
