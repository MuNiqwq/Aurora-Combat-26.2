#version 150
in vec2 uv;
in vec4 data;
out vec4 fragColor;
float hash(vec2 p) { return fract(sin(dot(p,vec2(41.7,291.3)))*9512.135); }
void main() {
    float p=data.r;
    float scan=1.0-smoothstep(.08,.82,p);
    float grain=hash(floor(uv*vec2(32,54))+floor(data.b*99.0));
    float dissolve=smoothstep(scan-.08,scan+.12,uv.y);
    if (grain<dissolve || p>.97) discard;
    float gridX=pow(1.0-abs(sin(uv.x*60.0)),7.0);
    float gridY=pow(1.0-abs(sin(uv.y*90.0)),7.0);
    float scanLine=exp(-abs(uv.y-scan)*95.0);
    float waves=.5+.5*sin(uv.y*180.0-p*18.0);
    vec3 cyan=vec3(.06,.66,.75), violet=vec3(.47,.16,.81);
    vec3 color=mix(cyan,violet,step(.7,data.b)*.4)*(.3+.5*data.g);
    color+=vec3(.18,.7,.8)*(gridX+gridY)*.45+vec3(.55,.96,1.0)*scanLine*.55;
    float alpha=(.24+.22*gridX+.17*gridY+.25*scanLine+.05*waves)*data.a;
    fragColor=vec4(clamp(color,0.0,1.0),alpha);
}
