# HOP -- Yocto integration

This repository will build a Raspberry Pi 3 Model B+ image for
Hands-Off Provisioning (HOP). The companion `hop` repository owns the
application sources and the standalone Ubuntu demonstration.

**Status** -- The [meta-hop layer](meta-hop/conf/layer.conf) targets Yocto 5.0
(Scarthgap). It contains only the layer configuration. Recipes, the image
and the kas configuration are still planned.

## Repository layout

| Path | Purpose |
| --- | --- |
| `meta-hop/conf/layer.conf` | Register the local layer with BitBake |
| `kas/` | Planned machine configuration and pinned revisions of upstream layers |
| `meta-hop/recipes-core/images/hop-image.bb` | Planned target image |
| `meta-hop/recipes-connectivity/hop/hopd_git.bb` | Planned recipe for the device components from a pinned revision of `hop` |

Keep the layer and kas configuration together so changes to the image and
its dependencies can be reviewed and reproduced from one commit. Fetch
upstream layers through kas and keep build output outside the source tree.

The target image should include BlueZ, NetworkManager, the board firmware
and the `hopd` systemd service. Build only the daemon and its library for
the device. Provision unique device secrets separately from the common image.
