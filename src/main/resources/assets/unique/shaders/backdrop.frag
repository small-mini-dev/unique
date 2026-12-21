#version 330 core
uniform sampler2D source;
uniform vec2 stepUv;
in vec2 uv;
out vec4 color;

void main() {
    if (stepUv == vec2(0.0)) {
        color = vec4(texture(source, uv).rgb, 1.0);
        return;
    }
    // One axis of a normalized nine-sample kernel. A half-resolution target
    // and bilinear sampling keep the capture and repeated passes inexpensive.
    vec3 sum = texture(source, uv).rgb * 0.2270270270;
    sum += (texture(source, uv + stepUv).rgb + texture(source, uv - stepUv).rgb) * 0.1945945946;
    sum += (texture(source, uv + stepUv * 2.0).rgb + texture(source, uv - stepUv * 2.0).rgb) * 0.1216216216;
    sum += (texture(source, uv + stepUv * 3.0).rgb + texture(source, uv - stepUv * 3.0).rgb) * 0.0540540541;
    sum += (texture(source, uv + stepUv * 4.0).rgb + texture(source, uv - stepUv * 4.0).rgb) * 0.0162162162;
    color = vec4(sum, 1.0);
}
