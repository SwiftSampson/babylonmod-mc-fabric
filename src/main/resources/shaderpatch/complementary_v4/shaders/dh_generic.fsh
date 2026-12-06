#version 130
#extension GL_ARB_shading_language_420pack : enable

// Distant Horizons generic objects (beacon beams, DH clouds) for Complementary v4 - installed
// by Babylon Mod. Without this file Iris builds the program from dh_terrain, whose vertex
// attributes these objects do not have.
// Must stay #version 130: Iris only registers its DH patcher for
// compatibility-profile sources and upgrades the program itself.

#define OVERWORLD
#define DH_TERRAIN
#define DH_GENERIC
#define FSH

#include "/program/dh.glsl"
