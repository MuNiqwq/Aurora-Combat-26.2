#version 330

uniform sampler2D Sampler0;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;

vec3 frost(vec2 uv, vec2 stepUV) {
    vec3 sum = texture(Sampler0, uv).rgb * 2.;
    vec2 v = vec2(.2, 0.);
    for (int i = 0; i < 16; ++i) {
        v = mat2(-.73737, .67549, -.67549, -.73737) * v;
        sum += texture(Sampler0, uv + v * stepUV * sqrt(float(i + 1))).rgb;
    }
    return sum / 18.;
}

void main() {
    vec2 uv = texCoord0;
    vec2 pixel = 1. / vec2(textureSize(Sampler0, 0));
    vec2 size = 1. / fwidth(uv);
    vec2 screen = gl_FragCoord.xy * pixel;
    vec2 p = (uv - .5) * size;
    // The two largest alpha values carry pointer and time in RGB. Controls use a literal tint.
    bool panel = vertexColor.a > .998;
    bool banner = !panel && vertexColor.a > .994;
    float radius = min(min(size.y, size.x) * .5, panel ? 35. : banner ? 26. : 17.);
    vec2 q = abs(p) - .5 * size + radius;
    float d = length(max(q, 0.)) + min(max(q.x,q.y),0.) - radius;
    float mask = 1. - smoothstep(-1.3, .15, d);
    if (mask <= 0.) discard;
    vec2 normal = sign(p) * normalize(max(q, 0.) + vec2(.0001));
    float thickness = exp(min(0.,d) * (panel ? .085 : .20));
    float rim = exp(-abs(d + 1.) * .87);
    float spec = pow(abs(dot(normal, normalize(vec2(-.68,-.74)))), 4.);
    vec3 color;
    float alpha;
    if (panel || banner) {
        vec2 mouse = vec2(vertexColor.r, 1. - vertexColor.g);
        vec2 bend = normal * thickness * vec2(-1.,1.) * 23.;
        vec3 scene = frost(screen + pixel * bend, pixel * (19. - thickness * 15.));
        float focus = exp(-7. * length(screen - mouse));
        color = scene * vec3(.29,.32,.38) + vec3(.022,.049,.105);
        color += vec3(.055,.125,.174) * pow(1.-uv.x,3.) * (1.-uv.y);
        color += vec3(.109,.068,.193) * pow(uv.x,3.) * uv.y;
        color += vec3(.065,.09,.115) * focus;
        color += vec3(.13,.18,.21) * thickness * (.4 + spec);
        color += vec3(.73,.93,1.) * rim * (.19 + .58 * spec + .55 * focus);
        if (banner) {
            float t = vertexColor.b * 6.2831853;
            float u = uv.x;
            vec2 a = uv + .044 * vec2(sin(t), cos(t));
            float wave = a.y - .53 - .34 * sin(a.x * 8.6 + .38 * sin(t));
            float fold = a.y - .55 + .42 * cos(a.x * 6.2 + .32 * cos(t));
            vec3 silk = vec3(.08,.27,.48) + vec3(.38,.16,.51) * smoothstep(.57,.94,u);
            silk += vec3(.06,.56,.44) * exp(-abs(wave)*4.);
            silk += vec3(.33,.45,.62) * exp(-abs(fold)*7.);
            silk += vec3(.44,.62,.57) * exp(-abs(wave)*70.);
            silk += vec3(.42,.45,.61) * exp(-abs(fold)*54.);
            color = mix(color, silk, smoothstep(.12,.68,u)*.86);
            color += rim * .31;
        }
        alpha = .975;
    } else {
        color = vertexColor.rgb + vec3(.07,.084,.1) * (1.-uv.y);
        color += thickness * .088 + rim * (.12 + .42 * spec);
        alpha = min(1., vertexColor.a + rim * .29);
    }
    fragColor = vec4(color, alpha * mask);
}
