#version 130

// Distant Horizons LODs in the shadow map for Complementary v4 - installed by Babylon Mod.
// Must stay #version 130: Iris only registers its DH patcher for
// compatibility-profile sources and upgrades the program itself.

#define OVERWORLD
#define DH_SHADOW
#define FSH

#include "/program/dh_shadow.glsl"
