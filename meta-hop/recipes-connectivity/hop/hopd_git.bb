SUMMARY = "Wi-Fi setup over Bluetooth LE"
DESCRIPTION = "hopd lets a nearby configurator send Wi-Fi settings over an encrypted BLE \
channel and joins the network through NetworkManager."
HOMEPAGE = "https://github.com/TheRedRover/hop"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://LICENSE;md5=46318291f2f526e154b4d8d29fd7ff3e"

SRC_URI = "git://github.com/TheRedRover/hop.git;protocol=https;branch=main"
SRCREV = "f8df3df3116498c2d2831f489f27083f04b50d15"
PV = "0.1+git"

S = "${WORKDIR}/git"

inherit cmake pkgconfig systemd

# zcbor generates the message codec at build time. hopd needs only the D-Bus constants header
# from NetworkManager, not libnm itself.
DEPENDS = "python3-zcbor-native openssl systemd networkmanager"

# Without the configurator option, only the library and hopd are built.
EXTRA_OECMAKE = "-DBUILD_TESTING=OFF"

SYSTEMD_SERVICE:${PN} = "hopd.service"

# hopd talks to both over D-Bus and exits if either is missing. The networkmanager package
# itself is empty and only recommends its plugins, so name the daemon and the Wi-Fi plugin.
RDEPENDS:${PN} = "bluez5 networkmanager-daemon networkmanager-wifi"

SRC_URI:append:rpi = " file://hciuart.conf"

do_install:append:rpi() {
    install -d ${D}${systemd_system_unitdir}/hopd.service.d
    install -m 0644 ${WORKDIR}/hciuart.conf ${D}${systemd_system_unitdir}/hopd.service.d/
}

FILES:${PN}:append:rpi = " ${systemd_system_unitdir}/hopd.service.d"
