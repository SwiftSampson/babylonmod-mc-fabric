/*
Distant Horizons LOD programs for Complementary v4 - installed by Babylon Mod.

Iris gives DH its own depth buffer, so LODs are never depth-tested against
vanilla chunks and the pack's deferred pass treats LOD pixels as sky. That means:
  - lighting and fog have to be finished here, nothing later will add them;
  - LOD water is drawn after vanilla terrain, so it must be thrown away by hand
    wherever vanilla geometry already covers the pixel (depthtex0 < 1.0).
*/

//Common//
#include "/lib/common.glsl"

//Varyings//
varying float dhMat;

varying vec2 lmCoord;

varying vec3 normal;
varying vec3 viewPos;
varying vec3 sunVec, upVec;

varying vec4 color;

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

uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferModelViewInverse;
uniform mat4 shadowProjection;
uniform mat4 shadowModelView;

#ifdef DH_WATER
	uniform sampler2D depthtex0;
#endif

//Common Variables//
float eBS = eyeBrightnessSmooth.y / 240.0;
float sunVisibility = clamp(dot( sunVec,upVec) + 0.0625, 0.0, 0.125) * 8.0;
float vsBrightness = clamp(screenBrightness, 0.0, 1.0);

vec3 lightVec = sunVec * (1.0 - 2.0 * float(timeAngle > 0.5325 && timeAngle < 0.9675));

//Common Functions//
float GetLuminance(vec3 color) {
	return dot(color,vec3(0.299, 0.587, 0.114));
}

bool IsDHMaterial(int id) {
	return abs(dhMat - float(id)) < 0.5;
}

//Includes//
#include "/lib/color/dimensionColor.glsl"
#include "/lib/color/skyColor.glsl"
#include "/lib/color/blocklightColor.glsl"
#include "/lib/color/waterColor.glsl"
#include "/lib/util/spaceConversion.glsl"
#include "/lib/atmospherics/sky.glsl"
#include "/lib/atmospherics/fog.glsl"

//Program//
void main() {
	#ifdef DH_WATER
		vec2 screenCoord = gl_FragCoord.xy / vec2(viewWidth, viewHeight);
		if (texture2D(depthtex0, screenCoord).r < 1.0) discard;
	#endif

	vec4 albedo = vec4(pow(max(color.rgb, vec3(0.0001)), vec3(2.2)), color.a);

	float lViewPos = length(viewPos);
	vec3 nViewPos = viewPos / lViewPos;
	vec3 worldPos = ViewToWorld(viewPos);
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

	//Lighting, following lib/lighting/forwardLighting.glsl without the shadow map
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

	float skyExposure = smoothstep(0.7, 0.95, lightmap.y);
	vec3 sceneLighting = mix(ambientColM, lightingCol, NdotL * shadowMult * skyExposure);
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
			//Distant water is mostly sky reflection, same as the pack's own water at grazing angles
			float fresnel = 1.0 - clamp(dot(normal, -nViewPos), 0.0, 1.0);
			fresnel = pow2(pow2(fresnel)) * fresnel;
			fresnel = 0.04 + 0.96 * fresnel;

			vec3 refDir = reflect(nViewPos, normal);
			vec3 skyReflection = GetSkyColor(lightCol, dot(refDir, upVec), refDir, true);
			if (isEyeInWater == 1) skyReflection = 0.6 * pow(underwaterColor.rgb * (1.0 - blindFactor), vec3(2.0));

			albedo.rgb = mix(albedo.rgb, skyReflection, fresnel * pow(lightmap.y, 2.5));
			albedo.a = mix(max(WATER_OPACITY, 0.6), 1.0, fresnel);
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

	const vec2 sunRotationData = vec2(cos(sunPathRotation * 0.01745329251994), -sin(sunPathRotation * 0.01745329251994));
	float ang = fract(timeAngle - 0.25);
	ang = (ang + (cos(ang * 3.14159265358979) * -0.5 + 0.5 - ang) / 3.0) * 6.28318530717959;
	sunVec = normalize((gbufferModelView * vec4(vec3(-sin(ang), cos(ang) * sunRotationData) * 2000.0, 1.0)).xyz);

	upVec = normalize(gbufferModelView[1].xyz);
}

#endif
