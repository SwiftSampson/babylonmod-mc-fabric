/*
Distant Horizons LODs in the shadow map for Complementary v4 - installed by Babylon Mod.

Draws the LODs into the pack's own shadow map, with the pack's own distortion, so
that program/dh.glsl can look sun shadows up for distant terrain.

Two things differ from the pack's shadow program:
  - LODs that sit under vanilla chunks are thrown away. The real blocks already cast
    there, and a LOD is a cruder shape (leaves are solid cubes, slabs are full blocks)
    that would spoil the shadows near the player.
  - The depth is worked out per pixel. The distortion is only applied at the corners
    of a triangle, and a LOD triangle can be hundreds of blocks wide, so the depth
    interpolated between the corners belongs to a different spot on the surface and
    large flat areas would shadow themselves.
*/

//Common//
#include "/lib/common.glsl"

//Varyings//
varying float dhMat;

varying vec3 shadowViewPos;
varying vec3 shadowViewNormal;

//////////Fragment Shader//////////Fragment Shader//////////Fragment Shader//////////
#ifdef FSH

//Uniforms//
uniform mat4 gbufferProjection;
uniform mat4 shadowProjection;
uniform mat4 shadowModelViewInverse;

//Program//
void main() {
	//Water only tints and ripples the light in this pack, and nearby water does that itself
	#ifdef DH_BLOCK_WATER
		if (abs(dhMat - float(DH_BLOCK_WATER)) < 0.5) discard;
	#endif

	//Undo the distortion to find where on the light's plane this pixel really is
	vec2 distorted = gl_FragCoord.xy / float(shadowMapResolution) * 2.0 - 1.0;
	vec2 clipXY = distorted * (1.0 - shadowMapBias) / max(1.0 - shadowMapBias * length(distorted), 0.02);
	vec2 viewXY = clipXY / vec2(shadowProjection[0][0], shadowProjection[1][1]);

	//Follow the light ray through that spot onto the plane of this face
	float viewZ = shadowViewPos.z;
	if (abs(shadowViewNormal.z) > 0.05) {
		float shift = dot(shadowViewNormal.xy, viewXY - shadowViewPos.xy) / shadowViewNormal.z;
		viewZ -= clamp(shift, -256.0, 256.0);
	}

	//The vanilla far plane is 4 times the render distance
	float vanillaDistance = gbufferProjection[3][2] / (gbufferProjection[2][2] + 1.0) * 0.25;
	vec3 playerPos = (shadowModelViewInverse * vec4(viewXY, viewZ, 1.0)).xyz;
	if (length(playerPos.xz) < vanillaDistance - 32.0) discard;

	//Same depth the pack writes (clip z * 0.2). Anything nearer to the sun than the map
	//reaches is flattened onto its near end, where it still shadows everything behind it.
	float clipZ = shadowProjection[2][2] * viewZ + shadowProjection[3][2];
	gl_FragDepth = clamp(clipZ * 0.1 + 0.5, 0.0, 1.0);

	gl_FragData[0] = vec4(0.0, 0.0, 0.0, 1.0);

	#if defined COLORED_SHADOWS && defined OVERWORLD
		gl_FragData[1] = vec4(0.0, 0.0, 0.0, 1.0);
	#endif
}

#endif

//////////Vertex Shader//////////Vertex Shader//////////Vertex Shader//////////
#ifdef VSH

//Program//
void main() {
	//In the shadow pass Iris points the gl_ matrices at the shadow view and projection
	vec4 position = gl_ModelViewMatrix * gl_Vertex;
	gl_Position = gl_ProjectionMatrix * position;

	shadowViewPos = position.xyz;
	shadowViewNormal = normalize(mat3(gl_ModelViewMatrix) * gl_Normal);
	dhMat = float(dhMaterialId);

	float dist = sqrt(gl_Position.x * gl_Position.x + gl_Position.y * gl_Position.y);
	float distortFactor = dist * shadowMapBias + (1.0 - shadowMapBias);

	gl_Position.xy *= 1.0 / distortFactor;
	//Kept inside the clip range so nothing is cut off; the real depth is written per pixel
	gl_Position.z = clamp(gl_Position.z * 0.2, -0.99, 0.99);
}

#endif
