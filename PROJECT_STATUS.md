# Khoa-Animator status (updated 2026-11-17)
Plan: ../animator-prototype/PLAN_Khoa-Animator.md. Build: `gradlew.bat build`. Self-test: `./run-test.sh` (loads run/saves/New World, builds a scene in code, screenshot run/animator-selftest.png, exports frames + mp4, exits).

DONE and checked by self-test/screenshots (not by hand):
- Project from template, wand item, /animator, resizable editor (draggable dividers, scroll panel), tabs.
- Viewport = real world behind the GUI; editor camera (WASD/Q/E, RMB look, Shift fast) via Camera mixin.
- core: Ease(14), Track, Project, History (undo/redo snapshots, Ctrl+Z/Y), ProjectIO (JSON, schema 1, atomic save), autosave.
- Timeline: tree collapsed by default, ^ toggle, indented parts, key drag/select/delete/K, Space plays all.
- NPC: client-only RemotePlayer, Steve/Alex, per-part pos/rot/scale via model mixin, Root tilt/scale, equipment slots (cycle list), presets baked to keys (Idle, Walking, Running, Jumping, Falling, Attacking, Took damage, Die + smoke).
- World: time-of-day override (clock mixin). Camera: TP cam here (pos+rotation), FOV key, view-through-camera.
- Export: PNG frames (window res, 10 fps) + ffmpeg -> combined.mp4 in khoa-animator/exports/<date_time>_<name>/.

NOT DONE: 3D gizmo, ease menu (right-click only cycles), copy/paste, creative-menu GUI, item crossfade (equipment swap is instant), per-part opacity, skin keyframes/import/nametag/effects, Particle tab, Block objects, Model tab, 3-pass export (characters/grounds/sky), PNG alpha, other world props (sky/fog/light rotation/ground tint), multiple cameras, Sodium/Iris checks, first-open camera placement from wand.
