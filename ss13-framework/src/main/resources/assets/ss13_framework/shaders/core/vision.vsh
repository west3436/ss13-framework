#version 150

// What a vision mode shows. Positions are in the chunk section, and ChunkOffset is where the section
// is from the camera. Eye is where the player's eyes are from the camera, which differ in third person.
//
// Line is half the width of an outline's lines: in blocks, and at least this share of the distance, so
// that a far line never gets thinner than a pixel and breaks up. The colour of a line's corner says
// which way it lies from the line's end, 0 or 1 for each axis. Line is 0 for models.

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 ChunkOffset;
uniform vec3 Eye;
uniform vec2 Line;

out vec2 texCoord0;
out vec4 vertexColor;
out vec3 fromEye;

void main() {
    vec3 pos = Position + ChunkOffset;
    vertexColor = Color;
    if (Line.x > 0.0) {
        pos += (Color.rgb * 2.0 - 1.0) * max(Line.x, Line.y * length(pos));
        vertexColor = vec4(1.0);
    }
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);
    texCoord0 = UV0;
    fromEye = pos - Eye;
}
