SUMMARY = "Raspberry Pi 3 Model B+ image that offers Wi-Fi setup over Bluetooth LE"
LICENSE = "MIT"

inherit core-image

# The machine lists its kernel modules and radio firmware in MACHINE_EXTRA_RRECOMMENDS.
# packagegroup-base would bring them too, but it also builds a package group for every distro
# feature.
IMAGE_INSTALL = "\
    packagegroup-core-boot \
    ${MACHINE_EXTRA_RRECOMMENDS} \
    wireless-regdb-static \
    hopd \
    ${CORE_IMAGE_EXTRA_INSTALL} \
"

# NetworkManager recommends dnsmasq for sharing a connection. Installed, dnsmasq would also start
# its own DNS and DHCP server on every interface.
BAD_RECOMMENDATIONS += "dnsmasq"
