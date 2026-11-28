# Quarantined legacy assets

These files are retained for future parity work but are intentionally outside
`src/main/resources`. Their original names contain uppercase characters,
spaces, or parentheses which are illegal in Minecraft resource locations.

- `su47-source/` contains the unnormalized source export duplicated by the
  active, normalized SU-47 model and textures.
- `unused-gui/` contains legacy GUI images with no active 1.20.1 code path.
- `prototype-source/Prototype.png` is a duplicate of the active
  `textures/block/bomb/prototype.png`.
- `placeholders/` contains files that had a `.png` extension but were plain
  text, and therefore failed texture-atlas loading.

Move an asset back into the resource pack only after giving it a lowercase,
resource-location-safe name and adding a verified runtime reference.
