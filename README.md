# PIG//PILOT

A small first-person pig-flight adventure written with the Java standard library
only. It uses Swing and a lightweight software 3D renderer; no game engine,
assets, or third-party libraries are required.

## Run

```sh
javac PigFirstPersonDemo.java
java PigFirstPersonDemo
```

JDK 8 or newer is required. The game opens in a desktop window.

## Controls

| Key | Action |
| --- | --- |
| WASD | Move |
| Space | Fly while possessing the pig |
| E | Possess/release the pig |
| C | Switch first-/third-person view |
| [ / ] | Decrease/increase field of view |
| Mouse | Look around (enabled by default) |
| M | Toggle mouse look |
| Arrow keys | Look around when mouse look is off |
| U | Buy flight equipment at the workshop near spawn |

Collect gold coins for money, upgrade the pig's flight rig, and manage its heat.
Reach 180 m to win; after the win, keep flying and exploring.
