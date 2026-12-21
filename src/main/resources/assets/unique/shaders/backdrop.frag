#version 330 core
uniform sampler2D source;
uniform vec2 stepUv;
uniform vec2 taps[32];
uniform int pairCount;
uniform float centerWeight;
in vec2 uv;
out vec4 color;

void main() {
    if (stepUv == vec2(0.0)) {
        color = vec4(texture(source, uv).rgb, 1.0);
        return;
    }
    vec3 sum = texture(source, uv).rgb * centerWeight;
    for (int i=0; i<32; i++) {
        if (i>=pairCount) break;
        vec2 offset=stepUv*taps[i].x;
        sum += (texture(source,uv+offset).rgb + texture(source,uv-offset).rgb)*taps[i].y;
    }
    color = vec4(sum, 1.0);
}
