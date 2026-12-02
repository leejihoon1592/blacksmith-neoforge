#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in vec4 litColor;
in vec4 lightMapColor;
in vec2 texCoord;
flat in vec4 heatColor;

out vec4 fragColor;

void main() {
    vec4 texel = texture(Sampler0, texCoord);
    if (texel.a < 0.1) discard;

    vec4 color = texel * litColor * lightMapColor;
    float detail = dot(texel.rgb, vec3(0.2126, 0.7152, 0.0722));
    vec3 heated = heatColor.rgb * mix(0.68, 1.0, detail);
    color.rgb = mix(color.rgb, heated, heatColor.a);
    fragColor = linear_fog(color * ColorModulator, vertexDistance, FogStart, FogEnd, FogColor);
}
