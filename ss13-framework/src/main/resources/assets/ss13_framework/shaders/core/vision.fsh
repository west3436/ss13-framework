#version 150

// Fades out between FadeStart and FadeEnd, in blocks from the player's eyes.

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FadeStart;
uniform float FadeEnd;

in vec2 texCoord0;
in vec4 vertexColor;
in vec3 fromEye;

out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
    if (color.a < 0.1) {
        discard;
    }
    color.a *= 1.0 - smoothstep(FadeStart, FadeEnd, length(fromEye));
    if (color.a < 0.004) {
        discard;
    }
    fragColor = color;
}
