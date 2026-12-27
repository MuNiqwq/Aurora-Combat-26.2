# Bundled resource-loading modules

Aurora Combat bundles these Fabric API modules as nested, unmodified JAR files:

- `fabric-api-base` 1.0.5+4ebb5c083e
- `fabric-resource-loader-v1` 1.0.10+78c8b4663e

Copyright FabricMC contributors. Both modules use the Apache License 2.0. Their
original metadata, licenses, and notices remain within the nested module JARs.
Source: https://github.com/FabricMC/fabric-api

The 10 effect recordings under `assets/middleclickpearl/sounds/impacts` are by
Kenney, from Impact Sounds and Sci-fi Sounds, released under CC0 1.0:
https://kenney.nl/assets/impact-sounds
https://kenney.nl/assets/sci-fi-sounds
https://creativecommons.org/publicdomain/zero/1.0/

The original recordings were obtained from the public mirror
https://github.com/GeorgeQLe/assets-sfx-combat and are trimmed, faded and
loudness-normalized for this mod. The exact source URLs and SHA-256 hashes are
recorded in `assets/middleclickpearl/impact-audio-sources.json`.
The 14 original procedural sound files used in earlier releases are no longer
bundled or referenced. The encoder and source downloads are build tools, not
part of the mod.

The 35 announcement recordings under `assets/middleclickpearl/sounds/announcements`
were supplied by the workspace owner in the `音效` directory for this custom build.
They are converted to OGG and loudness-normalized, with source filenames recorded
in `assets/middleclickpearl/announcements.json`. These recordings are not original
project compositions and are not relicensed under the project's MIT code license.
Their game names and recording rights remain with their respective owners.

## External blade packs
The two Delta packages in aurora-packs are unmodified archives supplied by the user. Their original credits and licenses remain inside the archives.

The Valorant Knife Pack and Apex Duet (Apex：英雄与传家宝 2.21.0+26.3)
archives were supplied by the user. The first-person animation tracks,
FoxBlade keyframes, hand pose math and Octane joint sampling were adapted
from Apex Duet. These third-party materials remain the property of their
respective owners and are excluded from this project's MIT license.
