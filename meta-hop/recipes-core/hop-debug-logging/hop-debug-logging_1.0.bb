SUMMARY = "Persistent service logs for headless HOP development boards"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

inherit allarch

SRC_URI = "file://journal.conf file://hopd.conf"

do_install() {
    install -Dm0644 ${WORKDIR}/journal.conf ${D}${systemd_unitdir}/journald.conf.d/80-hop-debug.conf
    install -Dm0644 ${WORKDIR}/hopd.conf ${D}${systemd_system_unitdir}/hopd.service.d/80-debug.conf
}

FILES:${PN} = "${systemd_unitdir}/journald.conf.d/80-hop-debug.conf \
               ${systemd_system_unitdir}/hopd.service.d/80-debug.conf"
