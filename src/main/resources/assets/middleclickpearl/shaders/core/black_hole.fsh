#version 150
in vec2 uv;
in vec4 data;
out vec4 fragColor;
float hash(vec2 p) { return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453); }
float noise(vec2 p) {
    vec2 i=floor(p), f=fract(p); f=f*f*(3.0-2.0*f);
    return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+vec2(1,1)),f.x),f.y);
}
void main() {
    float t=data.r*8.0;
    vec2 p=uv;
    float r=length(p), angle=atan(p.y,p.x);
    float core=1.0-smoothstep(.365,.397,r);
    float rim=exp(-abs(r-.413)*60.0);
    vec2 disk=vec2(p.x,p.y*3.8+p.x*.32);
    float dr=length(disk), da=atan(disk.y,disk.x);
    float bands=noise(vec2(da*5.0-t*3.0,dr*22.0-t*2.0));
    float streak=pow(.5+.5*sin(da*11.0+dr*28.0-t*9.0+bands*4.0),4.0);
    float accretion=smoothstep(.38,.49,dr)*(1.0-smoothstep(.65,1.43,dr))*(.18+.48*bands+.34*streak);
    float lens=exp(-abs(r-.49)*24.0)*(.6+.4*sin(angle*3.0+t));
    float halo=exp(-r*r*2.8)*.06;
    vec3 ringColor=mix(vec3(.22,.075,.56),vec3(1.0,.46,.16),smoothstep(-.4,.8,p.x));
    vec3 color=ringColor*accretion+vec3(.63,.34,1.0)*rim*.8+vec3(.2,.2,.72)*lens*.24+vec3(.3,.1,.5)*halo;
    float alpha=max(core,max(accretion*.93,max(rim*.9,lens*.3)))*data.a;
    // Dark event horizon stays opaque; no full-screen sampling, bloom or flash.
    color=mix(color,vec3(.003,.002,.009),core);
    alpha=max(alpha,core*min(1.0,data.a*1.5));
    if (alpha<.008) discard;
    fragColor=vec4(clamp(color,0.0,1.0),alpha);
}
