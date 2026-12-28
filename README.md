# HOP -- Yocto integration

This repository builds a Raspberry Pi 3 Model B+ image for Hands-Off Provisioning (HOP). The
image runs `hopd`, which lets a nearby configurator send Wi-Fi settings over an encrypted
Bluetooth LE channel and joins the network through NetworkManager. The application sources, the
protocol and the configurator live in the [hop](https://github.com/TheRedRover/hop) repository.

The build uses Yocto 5.0 (Scarthgap) and runs inside the kas container, so the host needs no
Yocto packages and no root access beyond Docker.

## Build the image

You need an x86-64 Linux host with Docker (or Podman), a user that may run containers, and about
60 GB of free disk. The first build takes a few hours on an eight-core laptop. Later builds reuse
the shared state cache and take minutes.

1. Get `kas-container` 5.5 into the ignored `.local/bin`:

   ```sh
   mkdir -p .local/bin
   curl -fsSL -o .local/bin/kas-container \
       https://raw.githubusercontent.com/siemens/kas/5.5/kas-container
   echo "7a8186f18d14ec6bec3f8d5188eba7a60f1ef4b5587af15917527588cc7d738a  .local/bin/kas-container" \
       | sha256sum -c
   chmod +x .local/bin/kas-container
   ```

2. Build from the repository root:

   ```sh
   .local/bin/kas-container build kas/hop.yml
   ```

   kas clones the pinned layers next to `meta-hop` and builds in `build/`. The image ends up in
   `build/tmp/deploy/images/raspberrypi3-64/` as `hop-image-raspberrypi3-64.rootfs.wic.bz2`, a
   complete SD card with a boot and a root partition.

For BitBake commands, open a shell in the same environment with
`.local/bin/kas-container shell kas/hop.yml`.

### Development image

The product image has no SSH server and a locked root account. To build a development
image with SSH access, add the debug overlay:

```sh
.local/bin/kas-container build kas/hop.yml:kas/debug.yml
```

Use this image only on an isolated test device. For headless access, flash with
one public key. The script checks the key before erasing the card and installs it
for root and tester on the card. The private key stays on your laptop.

```sh
scripts/flash-sd --ssh-key ~/.ssh/id_ed25519.pub
```

Connect Ethernet to a network with DHCP, boot the board and find its address in the
router's lease list. Run `ssh -i ~/.ssh/id_ed25519 root@<device-ip>` on the laptop.
Dropbear rejects empty passwords. For an unprivileged session use
`ssh -i ~/.ssh/id_ed25519 tester@<device-ip>`. The local root console
has a blank password until you set one with `passwd`.

The debug image keeps the system journal across reboots and enables debug logging for
`hopd`. It also includes Valgrind and debug symbols for `hopd`. To check the daemon on
an unconfigured device, run these commands as root and trigger provisioning from the
configurator while Valgrind is running.

```sh
systemctl stop hopd
valgrind --leak-check=full /usr/bin/hopd
systemctl start hopd
```

Never ship the debug image. Both
images are written to the same file name, so rebuild without the overlay before flashing a card
for real use.

## Flash and provision a card

Every card gets the same image, so the image holds no device ID and no key.
[scripts/flash-sd](scripts/flash-sd) gives each card its own:

```sh
scripts/flash-sd  # For debug images, add --ssh-key as shown above.
```

The script asks which card to write, which inventory file to use and whether the card is for a
new device or for one the inventory already lists. It then writes the image, puts `device-id` and
a random `psk` into `/etc/hop` on the card, and adds the pair to the inventory, a CSV file that
the configurator opens. It runs as the user, asks for sudo only to write the card, and never
prints the key.

Options skip the questions, for example:

```sh
scripts/flash-sd --device /dev/sdb --inventory ~/hop-inventory.csv --id 3F9A12C4
```

The script offers and accepts only whole disks on USB or an SD slot that hold no system mount,
and it asks you to type the device name before writing. See `scripts/flash-sd --help`.

Put the card into the Raspberry Pi and power it on. `hopd` starts advertising, and the
[configurator](#install-the-configurator) can set up Wi-Fi with the inventory file.

## Install the configurator

The configurator runs on the operator's laptop, not on the device, so it is not part of the image
and this repository does not build it. The hop repository builds it as a Debian package for the
Ubuntu or Debian release the laptop runs. Build the package on that release, from the hop
revision that [hopd_git.bb](meta-hop/recipes-connectivity/hop/hopd_git.bb) pins, so that both
sides speak the same protocol. On Ubuntu 24.04, from the root of this repository:

```sh
sudo apt install build-essential cmake pkg-config libsystemd-dev libssl-dev python3-venv \
    qt6-base-dev
rev=$(sed -n 's/^SRCREV = "\(.*\)"$/\1/p' meta-hop/recipes-connectivity/hop/hopd_git.bb)
git clone https://github.com/TheRedRover/hop.git ../hop
cd ../hop
git checkout "$rev"
python3 -m venv .local/cddl
.local/cddl/bin/pip install zcbor==0.9.3
. .local/cddl/bin/activate
cmake -S . -B build-deb -DCMAKE_BUILD_TYPE=Release -DHOP_BUILD_DAEMON=OFF \
    -DHOP_BUILD_LINUX_CONFIGURATOR=ON -DBUILD_TESTING=OFF
cmake --build build-deb
(cd build-deb && cpack -G DEB)
```

This makes `build-deb/hop-configurator_0.1.0_amd64.deb`. Copy it to each operator's laptop that
runs the same release and install it there:

```sh
sudo apt install ./hop-configurator_0.1.0_amd64.deb
```

apt also installs Qt, its SVG plugin and BlueZ. The configurator then appears in the application
menu as **HOP Configurator**. hop's README describes
[how to use it](https://github.com/TheRedRover/hop#the-linux-configurator).

## What the image contains

The image holds the boot essentials, the kernel modules and radio firmware that the machine
configuration lists, and `hopd` with what it needs: BlueZ, NetworkManager with its Wi-Fi plugin,
and wpa_supplicant with WPA3 (SAE). Its root file system takes about 175 MB.

Choices that are not obvious from the recipes:

- **Raspberry Pi kernel 6.12.** The pinned layer defaults to 6.6. The 6.12 recipe includes
  the [brcmfmac fix for WPA3 external SAE](https://github.com/raspberrypi/linux/commit/197d26dc4ddc0756c4b5b5bc10dbea355073db4b).
  The image also provides the signed Wi-Fi regulatory database for `cfg80211`.
- **BlueZ 5.72.** The kernel checks the exact size of the extended advertising data command.
  The [BlueZ backport](https://github.com/bluez/bluez/commit/2a6968b40378dca5650e18e03ad0407738c47be5)
  removes eight extra bytes that would cause the kernel to reject the advertisement.
- **WPA2/WPA3 mode.** The Pi's `brcmfmac` driver can signal SAE support through a separate
  feature flag. The [wpa_supplicant patch](https://lists.infradead.org/pipermail/hostap/2026-July/045329.html)
  reports this capability over D-Bus so NetworkManager can offer SAE alongside WPA-PSK.
- **Explicit distro features.** Poky's defaults would also build sound, NFC, 3G, NFS, zeroconf,
  graphics and package tests. [kas/hop.yml](kas/hop.yml) lists only what a headless Bluetooth
  and Wi-Fi device needs. GObject introspection data stays, because NetworkManager's recipe uses
  it while configuring.
- **NetworkManager only.** systemd-networkd is left out, so no second network manager takes the
  Ethernet port. dnsmasq is not installed: NetworkManager recommends it for sharing a connection,
  but installed it would also start its own DNS server on every interface.
- **Bluetooth start-up order.** The Raspberry Pi's Bluetooth controller sits on a UART, and the
  adapter appears only after `hciuart.service` has loaded its firmware. On this machine `hopd`
  starts after it, through a drop-in that the recipe installs. BlueZ powers the adapter on its
  own.

## Repository layout

| Path | Purpose |
| --- | --- |
| `kas/hop.yml` | Machine, distribution settings and pinned revisions of the upstream layers |
| `kas/debug.yml` | Development overlay with SSH, Valgrind and persistent logs |
| `meta-hop/recipes-core/hop-debug-logging/` | Journal limits and debug logging for `hopd` |
| `meta-hop/recipes-core/images/hop-image.bb` | The image |
| `meta-hop/recipes-connectivity/bluez5/` | Extended advertising fix for BlueZ 5.72 |
| `meta-hop/recipes-connectivity/wpa-supplicant/` | SAE capability reporting for wpa_supplicant 2.10 |
| `meta-hop/recipes-connectivity/hop/hopd_git.bb` | `hopd` from a pinned revision of hop |
| `meta-hop/recipes-devtools/python/python3-zcbor_0.9.3.bb` | The code generator hop uses for its message codec at build time |
| `scripts/flash-sd` | Writes and provisions an SD card |

## In a product

This repository stops short of what a product needs:

- **Provisioning.** A factory station would write the ID and key at the end of the line, record
  them in a fleet backend instead of a CSV file, and print the ID on a label. The configurator
  would fetch the key from that backend for the ID the operator scans.
- **Key storage.** The Raspberry Pi 3 has no secure element, so the key is a root-only file.
  Hardware with a secure element or a TPM would keep the key out of reach even of root.
- **Updates.** An A/B update system such as RAUC would replace the root file system as a whole
  and fall back to the previous one if the new one does not boot. `/etc/hop` would then move to a
  data partition that survives updates.

## License

MIT, see [LICENSE](LICENSE).
