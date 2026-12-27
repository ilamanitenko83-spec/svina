#version 150
uniform sampler2D DepthSampler;
uniform vec3 GlowColor;
uniform vec2 Texel;
uniform float Radius;
uniform float Power;
in vec2 uv;
out vec4 fragColor;

bool hand(vec2 p) { return texture(DepthSampler, p).r < 0.99999; }

void main() {
    bool inside = hand(uv);
    float nearest = Radius + 1.0;
    // ищем ближайшую границу силуэта руки по кольцам
    for (int ring = 1; ring <= 10; ring++) {
        float d = Radius * float(ring) / 10.0;
        for (int i = 0; i < 16; i++) {
            float a = float(i) * 0.3926991;
            if (hand(uv + vec2(cos(a), sin(a)) * d * Texel) != inside) { nearest = d; break; }
        }
        if (nearest <= Radius) break;
    }
    if (nearest > Radius) discard;
    float f = 1.0 - nearest / (Radius + 1.0);
    float line = smoothstep(0.7, 0.95, f);           // яркая неоновая кромка
    float alpha = inside ? line * 0.9 : f * f * 0.85 + line;
    vec3 color = mix(GlowColor, vec3(1.0), line * 0.55);
    fragColor = vec4(color, clamp(alpha * Power, 0.0, 1.0));
}
