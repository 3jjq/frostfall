#version 330
#extension GL_ARB_separate_shader_objects : require

// Every Frostfall quad uses the entity vertex layout, with the spare attributes carrying shape data:
// Position.z = free parameter, UV0 = local coordinates, UV1 = half size * 8, UV2 = (radius * 8, kind).
layout(std140) uniform DynamicTransforms { mat4 ModelViewMat; };
layout(std140) uniform Projection { mat4 ProjMat; };

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV1;
layout(location = 4) in ivec2 UV2;
layout(location = 5) in vec3 Normal;

layout(location = 0) out vec4 vColor;
layout(location = 1) out vec2 vLocal;
layout(location = 2) flat out vec4 vShape; // half width, half height, radius, kind
layout(location = 3) flat out vec4 vData;  // parameter, normal xyz

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position.xy, 0.0, 1.0);
    vColor = Color;
    vLocal = UV0;
    vShape = vec4(vec2(UV1) / 8.0, float(UV2.x) / 8.0, float(UV2.y));
    vData = vec4(Position.z, Normal);
}
