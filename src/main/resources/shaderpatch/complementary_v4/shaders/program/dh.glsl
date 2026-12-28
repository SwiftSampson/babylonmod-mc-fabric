/*
Distant Horizons LOD programs for Complementary v4 - installed by Babylon Mod.

Iris gives DH its own depth buffer, so LODs are never depth-tested against
vanilla chunks and the pack's deferred pass treats LOD pixels as sky. That means:
  - lighting, shadows and fog have to be finished here, nothing later will add them;
  - LOD water is drawn after vanilla terrain, so it must be thrown away by hand
    wherever vanilla geometry already covers the pixel (depthtex0 < 1.0).
*/

//Common//
#include "/lib/common.glsl"

//How much of the render distance, measured from the player, has its LODs removed. Inside the
//render distance normal chunks are drawn over the LODs, but a LOD is always a full cube, so it
//shows through the open parts of a merlon or an arch. Removing LODs there hides that, at the
//price of showing normal chunks loading in when the player moves fast. 0 keeps every LOD.
#define DH_NEAR_CUT 0.5 //[0.0 0.25 0.5 0.75 1.0]

//Varyings//
varying float dhMat;

varying vec2 lmCoord;

varying vec3 normal;
varying vec3 viewPos;
varying vec3 sunVec, upVec;

varying vec4 color;

//Distant Horizons 3.4+ block textures: position on the block grid, face (0 down, 1 up,
//2 north, 3 south, 4 west, 5 east) and tile number in DH's texture atlas, 0 for no texture.
//Plain varyings are fine for face and tile, every corner of a quad carries the same value.
varying vec3 dhBlockPos;
varying float dhFace, dhTile;

//////////Fragment Shader//////////Fragment Shader//////////Fragment Shader//////////
#ifdef FSH

//Uniforms//
uniform int isEyeInWater;

uniform float isEyeInCave;
uniform float blindFactor, nightVision;
uniform float far, near;
uniform float rainStrengthS;
uniform float screenBrightness;
uniform float viewWidth, viewHeight;
uniform float eyeAltitude;

uniform ivec2 eyeBrightnessSmooth;

uniform vec3 skyColor;
uniform vec3 fogColor;

uniform mat4 gbufferProjection;
uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferModelViewInverse;
uniform mat4 shadowProjection;
uniform mat4 shadowModelView;

#ifdef DH_WATER
	uniform sampler2D depthtex0;

	#ifdef REFLECTION
		uniform sampler2D depthtex1;
		uniform sampler2D gaux2;
	#endif

	#ifdef WATER_WAVES
		uniform int worldDay;

		uniform float frameTimeCounter;

		uniform vec3 cameraPosition;

		uniform mat4 gbufferModelView;

		uniform sampler2D noisetex;
	#endif
#endif

//DH binds its block texture atlas to texture unit 1 before drawing LODs. Iris keeps that unit
//free in world programs but has no sampler name for it, hence the explicit binding.
layout(binding = 1) uniform sampler2D dhBlockAtlas;

//Common Variables//
float eBS = eyeBrightnessSmooth.y / 240.0;
float sunVisibility = clamp(dot( sunVec,upVec) + 0.0625, 0.0, 0.125) * 8.0;
float vsBrightness = clamp(screenBrightness, 0.0, 1.0);

vec3 lightVec = sunVec * (1.0 - 2.0 * float(timeAngle > 0.5325 && timeAngle < 0.9675));

//Common Functions//
float GetLuminance(vec3 color) {
	return dot(color,vec3(0.299, 0.587, 0.114));
}

//Same mapping DH bakes its tiles with, see its terrain frag.frag
vec2 GetDHBlockFaceUV() {
	int face = int(dhFace + 0.5);
	vec3 pos = dhBlockPos;
	if (face == 0) return vec2(pos.x, 1.0 - pos.z);
	if (face == 1) return vec2(pos.x, pos.z);
	if (face == 2) return vec2(1.0 - pos.x, 1.0 - pos.y);
	if (face == 3) return vec2(pos.x, 1.0 - pos.y);
	if (face == 4) return vec2(pos.z, 1.0 - pos.y);
	return vec2(1.0 - pos.z, 1.0 - pos.y);
}

//Nearby LODs carry a tile from DH's atlas. A tile stores each texel as a ratio of the
//LOD's flat colour (0.5 = unchanged), so tint and biome colour survive.
vec3 ApplyDHBlockTexture(vec3 baseColor) {
	float tile = floor(dhTile + 0.5);
	if (tile < 0.5) return baseColor;

	vec2 atlasSize = vec2(textureSize(dhBlockAtlas, 0));
	//Nothing bound: textured LODs turned off in DH, or a DH older than 3.4
	if (atlasSize.x < 16.0 || atlasSize.y < 16.0) return baseColor;

	//256 tiles per row, 16 texels per tile
	vec2 tileOrigin = vec2(mod(tile, 256.0), floor(tile / 256.0)) * 16.0;
	vec2 faceUv = GetDHBlockFaceUV();
	vec2 tileScale = 16.0 / atlasSize;
	vec2 uv = tileOrigin / atlasSize + fract(faceUv) * tileScale;
	//Gradients from the unwrapped coordinate keep mip selection steady across block edges
	vec4 texel = textureGrad(dhBlockAtlas, uv, dFdx(faceUv) * tileScale, dFdy(faceUv) * tileScale);

	return mix(baseColor, clamp(baseColor * texel.rgb * 2.0, 0.0, 1.0), texel.a);
}

bool IsDHMaterial(int id) {
	return abs(dhMat - float(id)) < 0.5;
}

#if defined DH_WATER && defined WATER_WAVES
	//The pack's own waves from gbuffers_water, so the surface carries on unbroken where LOD water takes over
	#if WORLD_TIME_ANIMATION == 2
		float waveTime = (worldTime + int(mod(worldDay, 100.0) + 5.0) * 24000) * 0.05 * ANIMATION_SPEED;
	#else
		float waveTime = frameTimeCounter * ANIMATION_SPEED;
	#endif

	float GetWaterHeightMap(vec3 waterPos) {
		vec2 wind = vec2(waveTime) * 0.0015 * WATER_SPEED - waterPos.y * 0.005;

		vec4 noiseS = vec4(0.5);
		noiseS.r = texture2D(noisetex, waterPos.xz / (1.0 * WATER_SIZE) - wind).g;
		noiseS.g = texture2D(noisetex, waterPos.xz / (0.6 * WATER_SIZE) + wind).g;
		noiseS.b = texture2D(noisetex, waterPos.xz / (0.35 * WATER_SIZE) + wind).g;
		noiseS.a = texture2D(noisetex, waterPos.xz / (0.3 * WATER_SIZE) - wind).g;
		noiseS *= - noiseS;
		float noise = noiseS.r * WATER_NOISE_1
					- noiseS.r * noiseS.g * WATER_NOISE_2
					+ noiseS.g * WATER_NOISE_3
					+ (noiseS.b - noiseS.a) * WATER_NOISE_4;

		return noise * WATER_BUMP * (lmCoord.y * 0.9 + 0.1) * 0.42;
	}

	//View space normal of the waves on a water surface that faces up
	vec3 GetWaterNormal(vec3 worldPos, float lViewPos) {
		vec3 waterPos = worldPos + cameraPosition;

		//Sampling wider with distance keeps far waves from turning into noise
		float normalOffset = WATER_SHARPNESS * max(lViewPos / 96.0, 1.0);

		float h1 = GetWaterHeightMap(waterPos + vec3( normalOffset, 0.0, 0.0));
		float h2 = GetWaterHeightMap(waterPos + vec3(-normalOffset, 0.0, 0.0));
		float h3 = GetWaterHeightMap(waterPos + vec3(0.0, 0.0,  normalOffset));
		float h4 = GetWaterHeightMap(waterPos + vec3(0.0, 0.0, -normalOffset));

		float xDelta = (h1 - h2) / normalOffset;
		float yDelta = (h3 - h4) / normalOffset;
		float aDelta = xDelta * xDelta + yDelta * yDelta;

		vec3 normalMap = vec3(xDelta, yDelta, 1.0 - aDelta);
		normalMap = clamp(normalMap, vec3(-1.75, -1.75, -0.75), vec3(1.75, 1.75, 2.75));
		normalMap = normalMap * 0.03 + vec3(0.0, 0.0, 0.75);

		//Tangent along world x, binormal along world z, normal up
		return normalize(mat3(gbufferModelView) * normalMap.xzy);
	}
#endif

//Includes//
#include "/lib/color/dimensionColor.glsl"
#include "/lib/color/skyColor.glsl"
#include "/lib/color/blocklightColor.glsl"
#include "/lib/color/waterColor.glsl"
#include "/lib/util/spaceConversion.glsl"
#include "/lib/atmospherics/sky.glsl"
#include "/lib/atmospherics/fog.glsl"

#if defined DH_WATER && defined REFLECTION
	#include "/lib/util/dither.glsl"
	#include "/lib/reflections/dhReflections.glsl"
#endif

#ifdef SHADOWS
	uniform sampler2DShadow shadowtex0;

	//Sun shadow on a LOD, read from the pack's shadow map, which program/dh_shadow.glsl draws
	//the LODs into. 1.0 is fully lit. Past the reach of the map everything counts as lit.
	float GetDHShadow(vec3 worldPos, float NdotL) {
		float coverage = clamp((shadowDistance * 0.9166667 - length(worldPos)) / (shadowDistance * 0.125), 0.0, 1.0);
		if (coverage <= 0.0 || NdotL <= 0.0) return 1.0;

		vec3 shadowPos = WorldToShadow(worldPos);
		float distortFactor = length(shadowPos.xy) * shadowMapBias + (1.0 - shadowMapBias);

		//Blocks covered by one texel here. The distortion spends most of the map near the player.
		float texelBlocks = 2.0 * shadowDistance / float(shadowMapResolution)
						  * distortFactor * distortFactor / (1.0 - shadowMapBias);

		float NdotLm = NdotL * 0.99 + 0.01;
		float slope = min(sqrt(1.0 - NdotLm * NdotLm) / NdotLm, 6.0);
		float biasBlocks = 0.5 + 1.5 * texelBlocks * slope;

		//The pack stores clip z * 0.2, which makes one block this much depth
		float depthPerBlock = abs(shadowProjection[2][2]) * 0.1;

		shadowPos.xy = shadowPos.xy / distortFactor * 0.5 + 0.5;
		shadowPos.z = shadowPos.z * 0.1 + 0.5 - biasBlocks * depthPerBlock;

		//Nothing is known about a spot further from the sun than the map reaches
		coverage *= clamp((1.0 - shadowPos.z) / (64.0 * depthPerBlock), 0.0, 1.0);

		float offset = 1.0 / float(shadowMapResolution);
		float shadow = shadow2D(shadowtex0, shadowPos).x * 2.0;
		shadow += shadow2D(shadowtex0, vec3(shadowPos.xy + vec2( offset,  offset), shadowPos.z)).x;
		shadow += shadow2D(shadowtex0, vec3(shadowPos.xy + vec2(-offset,  offset), shadowPos.z)).x;
		shadow += shadow2D(shadowtex0, vec3(shadowPos.xy + vec2( offset, -offset), shadowPos.z)).x;
		shadow += shadow2D(shadowtex0, vec3(shadowPos.xy + vec2(-offset, -offset), shadowPos.z)).x;

		return mix(1.0, shadow / 6.0, coverage);
	}
#endif

//Program//
void main() {
	#ifdef DH_WATER
		vec2 screenCoord = gl_FragCoord.xy / vec2(viewWidth, viewHeight);
		if (texture2D(depthtex0, screenCoord).r < 1.0) discard;
	#endif

	vec4 albedo = vec4(pow(max(ApplyDHBlockTexture(color.rgb), vec3(0.0001)), vec3(2.2)), color.a);

	float lViewPos = length(viewPos);
	vec3 nViewPos = viewPos / lViewPos;
	vec3 worldPos = ViewToWorld(viewPos);

	#ifndef DH_GENERIC
		//Normal chunks are only certain to be there up to two chunks short of the render distance,
		//so the cut never goes further out than that. The vanilla far plane is 4 times the render distance.
		float vanillaDistance = gbufferProjection[3][2] / (gbufferProjection[2][2] + 1.0) * 0.25;
		if (length(worldPos.xz) < min(vanillaDistance * DH_NEAR_CUT, vanillaDistance - 32.0)) discard;
	#endif
	float NdotU = dot(nViewPos, upVec);

	bool water = false;
	bool illuminated = false;
	#ifdef DH_BLOCK_WATER
		water = IsDHMaterial(DH_BLOCK_WATER);
		illuminated = IsDHMaterial(DH_BLOCK_ILLUMINATED);
	#endif

	#if defined DH_WATER && WATER_TYPE == 0
		if (water) albedo.rgb = waterColor.rgb * waterColor.rgb * 3.0 * waterColor.a;
	#endif

	//Lighting, following lib/lighting/forwardLighting.glsl
	vec2 lightmap = clamp((lmCoord - 0.03125) * 1.06667, 0.0, 1.0);
	if (illuminated) lightmap.x = 1.0;

	float NdotL = clamp(dot(normal, lightVec) * 1.01 - 0.01, 0.0, 1.0);
	float quarterNdotUp = clamp(0.25 * dot(normal, upVec) + 0.75, 0.5, 1.0);
	float quarterNdotU = quarterNdotUp * quarterNdotUp;

	float shadowTime = abs(sunVisibility - 0.5) * 2.0;
	shadowTime *= shadowTime;
	float shadowMult = (1.0 - 0.95 * rainStrengthS) * shadowTime * shadowTime;

	vec3 lightingCol = pow(lightCol, vec3(1.0 + sunVisibility * 1.5 - 0.5 * timeBrightness)) * LIGHT_GROUND;
	vec3 ambientColM = ambientCol * AMBIENT_GROUND;

	//Sky light stands in for shadows under overhangs, the shadow map adds the ones cast by terrain
	float shadow = smoothstep(0.7, 0.95, lightmap.y);
	#ifdef SHADOWS
		shadow *= GetDHShadow(worldPos, NdotL);
	#endif
	vec3 sceneLighting = mix(ambientColM, lightingCol, NdotL * shadowMult * shadow);
	if (isEyeInWater == 0) sceneLighting *= pow(lightmap.y, 2.5);

	float lightmapX2 = lightmap.x * lightmap.x;
	float lightmapXM1 = pow2(pow2(lightmapX2)) * lightmapX2;
	float lightmapXM2 = max((lightmap.x - 0.05) * 0.925, 0.0);
	float newLightmap = mix(lightmapXM1 * 5.0 + lightmapXM2, lightmapXM1 * 4.0 + lightmapXM2 * 1.5, vsBrightness);
	vec3 blockLighting = blocklightCol * newLightmap * newLightmap;

	vec3 minLighting = vec3(MIN_LIGHT * 0.0035 * (vsBrightness * 0.0775 + 0.0125)) * (1.0 - eBS);

	albedo.rgb *= sceneLighting + blockLighting + nightVision * 0.25 + minLighting;
	albedo.rgb *= pow(quarterNdotU, SHADING_STRENGTH);

	#ifdef DH_WATER
		if (water) {
			//Same surface as the pack's own water: waves, fresnel, reflection, opacity
			vec3 newNormal = normal;
			#ifdef WATER_WAVES
				if (dot(normal, upVec) > 0.9) newNormal = GetWaterNormal(worldPos, lViewPos);
			#endif

			float fresnel = clamp(1.0 + dot(newNormal, nViewPos), 0.0, 1.0);
			float fresnel4 = pow2(pow2(fresnel));
			fresnel = fresnel4 * 0.95 + 0.05;
			if (isEyeInWater == 1) fresnel *= 0.5;

			vec3 refDir = reflect(nViewPos, newNormal);
			vec3 skyReflection = GetSkyColor(lightCol, dot(refDir, upVec), refDir, true);
			if (isEyeInWater == 1) skyReflection = 0.6 * pow(underwaterColor.rgb * (1.0 - blindFactor), vec3(2.0));
			skyReflection *= pow(lightmap.y, 2.5);

			#ifdef REFLECTION
				//Terrain and LODs where the reflected ray finds any, sky everywhere else
				vec3 refNormal = mix(newNormal, normal, pow2(pow2(fresnel4)));
				vec4 reflection = DHReflection(viewPos, refNormal, Bayer64(gl_FragCoord.xy));
				skyReflection = mix(skyReflection, reflection.rgb, reflection.a);
			#endif

			albedo.rgb = mix(albedo.rgb, skyReflection, fresnel);

			//The pack makes its water nearly opaque past 144 blocks, and LOD water is always further
			albedo.a = mix(0.97, 0.9, 1.0 - fresnel);
			if (isEyeInWater == 1) albedo.a = max(WATER_OPACITY, 0.6);
		}
	#else
		albedo.a = 1.0;
	#endif

	albedo.rgb = startFog(albedo.rgb, nViewPos, lViewPos, worldPos, vec3(0.0), NdotU);

	/* DRAWBUFFERS:0 */
	gl_FragData[0] = albedo;
}

#endif

//////////Vertex Shader//////////Vertex Shader//////////Vertex Shader//////////
#ifdef VSH

//Uniforms//
uniform mat4 gbufferModelView;

//Program//
void main() {
	//Iris rewrites gl_Vertex, gl_Color, gl_Normal, gl_MultiTexCoord1 and the gl_ matrices for DH
	vec4 position = gl_ModelViewMatrix * gl_Vertex;
	gl_Position = gl_ProjectionMatrix * position;

	viewPos = position.xyz;
	color = gl_Color;
	lmCoord = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
	normal = normalize(mat3(gl_ModelViewMatrix) * gl_Normal);
	dhMat = float(dhMaterialId);

	//Iris declares DH's raw vertex attributes as vPosition and irisExtra. Since DH 3.4 the last
	//two bytes of irisExtra hold the atlas tile (low byte first); older versions leave them 0.
	//DH's generic objects (beacon beams, its clouds) have neither attribute.
	#ifdef DH_GENERIC
		dhBlockPos = vec3(0.0);
		dhFace = 0.0;
		dhTile = 0.0;
	#else
		dhBlockPos = vec3(vPosition.xyz);
		dhFace = float(irisExtra.y);
		dhTile = float(irisExtra.z) + float(irisExtra.w) * 256.0;
	#endif

	const vec2 sunRotationData = vec2(cos(sunPathRotation * 0.01745329251994), -sin(sunPathRotation * 0.01745329251994));
	float ang = fract(timeAngle - 0.25);
	ang = (ang + (cos(ang * 3.14159265358979) * -0.5 + 0.5 - ang) / 3.0) * 6.28318530717959;
	sunVec = normalize((gbufferModelView * vec4(vec3(-sin(ang), cos(ang) * sunRotationData) * 2000.0, 1.0)).xyz);

	upVec = normalize(gbufferModelView[1].xyz);
}

#endif
