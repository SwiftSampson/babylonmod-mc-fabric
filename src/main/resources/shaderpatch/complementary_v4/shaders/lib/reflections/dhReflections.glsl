/*
Screen space reflections that can see Distant Horizons LODs - installed by Babylon Mod.

The pack's own raytracer only reads depthtex1, where every LOD pixel is "sky", so
water never reflected distant terrain. This one reads the vanilla depth first and
falls back to DH's depth buffer, and reads the colour from the same reflection
image the pack uses (gaux2), which already contains the LODs.

Needs from the including program: depthtex1, gaux2, gbufferProjection,
gbufferProjectionInverse.
*/

uniform sampler2D dhDepthTex1;

uniform mat4 dhProjectionInverse;

const float dhSkyDistance = 1000000.0;

// View space position of whatever is on screen at coord: vanilla terrain, else LOD, else sky
vec3 DHSceneViewPos(vec2 coord, out bool sky) {
	sky = false;

	float z = texture2D(depthtex1, coord).r;
	if (z < 1.0) {
		vec4 pos = gbufferProjectionInverse * vec4(vec3(coord, z) * 2.0 - 1.0, 1.0);
		return pos.xyz / pos.w;
	}

	float dhZ = texture2D(dhDepthTex1, coord).r;
	if (dhZ < 1.0) {
		vec4 pos = dhProjectionInverse * vec4(vec3(coord, dhZ) * 2.0 - 1.0, 1.0);
		return pos.xyz / pos.w;
	}

	sky = true;
	vec4 pos = gbufferProjectionInverse * vec4(coord * 2.0 - 1.0, 1.0, 1.0);
	return normalize(pos.xyz / pos.w) * dhSkyDistance;
}

// xy: screen position the reflected ray ends on, z: 1.0 when it ended on terrain
vec3 DHRaytrace(vec3 viewPos, vec3 normal, float dither) {
	vec2 coord = vec2(0.0);
	bool sky = true;
	bool above = false;
	int refinements = 0;

	vec3 start = viewPos;
	normal = normalize(normal);
	// The pack's raytracer starts with half block steps, far too fine for water a kilometre away
	vec3 vector = 0.5 * max(length(viewPos) / 48.0, 1.0) * reflect(normalize(viewPos), normal);
	viewPos += vector;
	vec3 tvector = vector;

	for (int i = 0; i < 30; i++) {
		if (viewPos.z > -0.05) return vec3(0.0);

		// x and y are the same in the vanilla and the DH projection, only depth differs
		vec4 clip = gbufferProjection * vec4(viewPos, 1.0);
		coord = clip.xy / clip.w * 0.5 + 0.5;
		if (coord.x < -0.05 || coord.x > 1.05 || coord.y < -0.05 || coord.y > 1.05) break;

		vec3 scenePos = DHSceneViewPos(coord, sky);

		// Nothing below the surface can be reflected in it. Without this the ray stops on
		// the sea bed that is on screen right behind the water it started from.
		above = dot(scenePos - start, normal) > 0.1;

		float err = length(viewPos - scenePos);
		float lVector = length(vector) * (1.0 + clamp(0.25 * sqrt(length(start - scenePos)), 0.3, 0.8));
		if (err < lVector && above) {
			refinements++;
			if (refinements >= 6) break;
			tvector -= vector;
			vector *= 0.1;
		}
		vector *= 2.0;
		tvector += vector * (dither * 0.02 + 0.765);
		viewPos = start + tvector;
	}

	return vec3(coord, float(refinements > 0 && above && !sky));
}

// rgb: reflected colour, a: how much of the reflection is terrain (the rest is for the sky)
vec4 DHReflection(vec3 viewPos, vec3 normal, float dither) {
	vec3 hit = DHRaytrace(viewPos, normal, dither);
	if (hit.z < 0.5) return vec4(0.0);

	vec2 coord = clamp(hit.xy, 0.0, 1.0);
	float edge = max(abs(hit.x - 0.5) * 1.82, abs(hit.y - 0.5) * 2.0);
	float border = clamp(1.0 - pow(edge, 50.0), 0.0, 1.0);

	// gaux2 holds the scene as pow(colour, 1/8) / 2
	vec3 reflection = pow(texture2D(gaux2, coord).rgb * 2.0, vec3(8.0));

	return vec4(reflection, border);
}
