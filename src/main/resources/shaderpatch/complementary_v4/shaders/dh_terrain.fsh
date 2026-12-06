#version 130
#extension GL_ARB_shading_language_420pack : enable

// Distant Horizons LOD terrain for Complementary v4 - installed by Babylon Mod.
// Must stay #version 130: Iris only registers its DH patcher for
// compatibility-profile sources and upgrades the program itself.

#define OVERWORLD
#define DH_TERRAIN
#define FSH

#include "/program/dh.glsl"
