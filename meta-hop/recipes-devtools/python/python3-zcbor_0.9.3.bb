SUMMARY = "Code generator and validator for CBOR data described in CDDL"
DESCRIPTION = "hop generates its message codec with zcbor at build time. hop checks the \
exact version, because each zcbor release generates different code."
HOMEPAGE = "https://github.com/NordicSemiconductor/zcbor"
LICENSE = "Apache-2.0"
LIC_FILES_CHKSUM = "file://LICENSE;md5=3b83ef96387f14655fc854ddc3c6bd57"

SRC_URI[sha256sum] = "455ba9fb4cba5dfd135a029cd4f10b045474e0b5ebfc19fd05d5b5dff887cc6b"

inherit pypi python_setuptools_build_meta

RDEPENDS:${PN} = "python3-cbor2 python3-pyyaml python3-regex"

# Only the build host runs the generator.
BBCLASSEXTEND = "native"
