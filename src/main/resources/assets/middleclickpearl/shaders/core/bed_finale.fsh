#version 150
in vec2 uv;
in vec4 data;
out vec4 fragColor;
const float PI=3.14159265;
float t;
vec3 ink,hot;
vec4 col;
float sat(float f){return clamp(f,0.,1.);}
float hash(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}
float noise(vec2 x){
    vec2 i=floor(x),f=fract(x); f=f*f*(3.-2.*f);
    return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+1.),f.x),f.y);
}
float mist(vec2 p){return .56*noise(p)+.28*noise(p*2.05+3.1)+.16*noise(p*4.2);}
float edge(float d,float w){return 1.-smoothstep(w,w+.006,abs(d));}
float fill(float d){return 1.-smoothstep(-.003,.003,d);}
float glow(float d,float s){return exp(-abs(d)*s);}
float rect(vec2 p,vec2 size){vec2 b=abs(p)-size;return max(b.x,b.y);}
void over(vec3 rgb,float a){
    a=sat(a);col=vec4(mix(col.rgb,rgb,a),col.a+(1.-col.a)*a);
}
void shine(float intensity){
    col.rgb+=mix(ink,hot,sat(intensity*.75))*intensity;
    col.a=max(col.a,sat(intensity*1.6));
}
mat2 rot(float x){return mat2(cos(x),-sin(x),sin(x),cos(x));}
void eclipse(vec2 p){
    p=rot(-.19)*p;
    float implode=smoothstep(.72,.95,t);
    p/=1.-.96*implode;
    float r=length(p),a=atan(p.y,p.x);
    float n=mist(vec2(a*3.+t*9.,r*8.-t*5.));
    float dust=mist(p*5.+t*2.);
    over(vec3(.018,.005,.08)+ink*.24*dust,(1.-smoothstep(.38,.99,r))*(dust+.4));
    float bend=sqrt(max(0.,.34-p.x*p.x));
    float arc=p.y-.88*bend;
    float stripe=sin(arc*185.+n*6.+5.*t);
    shine((.42+.35*stripe)*glow(arc,13.)*(1.-smoothstep(.44,1.18,abs(p.x))));
    float halo=r-.465;
    shine(glow(halo,8.)*(.44+n)+glow(halo,80.)*1.3);
    over(vec3(.012,.006,.032),fill(halo+.009));
    shine(edge(halo,.006)+glow(halo,98.)*.53);
    vec2 disk=vec2(p.x,p.y*6.);
    float dr=length(disk);
    float grain=mist(vec2(dr*19.-t*6.,atan(disk.y,disk.x)*3.+t*12.));
    float band=smoothstep(.44,.51,dr)*(1.-smoothstep(.65,1.47,dr));
    shine(band*(.6+.75*sin(120.*dr+grain*8.))*grain+band*.6);
    shine(glow(p.y+.015,80.)*(1.-smoothstep(.52,1.54,abs(p.x)))*1.25);
}
void wings(vec2 p){
    float spread=smoothstep(.04,.31,t)*(1.-smoothstep(.74,1.,t));
    float r=length(p),a=atan(p.y,p.x);
    over(vec3(.19,.065,.012),.44*glow(r-.48,3.7));
    float ticks=pow(max(0.,cos(48.*a+t*4.)),10.)*edge(r-.525,.04);
    shine(glow(r-.58,115.)+edge(r-.615,.002)*.63+ticks*.87+glow(r-.58,12.)*.3);
    p.x=abs(p.x);
    vec2 q=p-vec2(.065,-.14);
    q.x/=.22+.78*spread;
    float feather=0.,rim=0.;
    for(int i=0;i<15;i++){
        float f=float(i)/14.;
        vec2 b=rot(.71-f*1.19+.06*sin(t*7.+f*4.))*q;
        float l=1.58-.79*f;
        float u=b.x/l;
        float curve=.18*sin(PI*sat(u))-.18*pow(sat(u),2.);
        float w=(.022+.05*sin(PI*sat(u)))*(1.-smoothstep(.65,1.,u));
        float d=max(abs(b.y+curve)-w,max(-b.x,b.x-l));
        feather=max(feather,fill(d)*(.25+.64*sat(u)+.11*sin(f*24.)));
        rim=max(rim,glow(d,130.)*smoothstep(.05,.28,u));
    }
    over(mix(vec3(.8,.27,.025),vec3(1.,.97,.74),feather),feather*spread);
    shine((rim*.83+feather*.42)*spread);
    float drop=1.5*(1.-smoothstep(.05,.26,t));
    p.y-=drop;
    float blade=max(p.x-.048,min(abs(p.y+.16)-.54,abs(p.y-.05)-.16));
    blade=max(blade,p.x-(p.y+.91)*.18);
    float guard=max(abs(p.y-.35+.25*p.x)-.027,p.x-.28);
    float grip=rect(p-vec2(0,.51),vec2(.024,.17));
    float jewel=length(p-vec2(0,.71))-.061;
    float d=min(min(guard,blade),min(grip,jewel));
    over(vec3(.39,.13,.01),fill(d-.022));
    over(vec3(1.,.96,.77),fill(d));
    shine(glow(d,95.)+.56*glow(d,17.)+.66*glow(p.x,95.)*fill(blade));
}
void aurora(vec2 p){
    float m=mist(vec2(p.x*2.+t*2.4,t*3.));
    float curtain=.27+.21*sin(p.x*2.7+t*5.)+.42*m;
    float rays=noise(vec2(p.x*86.,t*2.))*.67+.33;
    vec3 shade=mix(vec3(.13,.34,1.),vec3(.1,1.,.77),sat(m+p.x*.3));
    over(shade,(.45+.55*rays)*glow(p.y-curtain,3.2)*(1.-smoothstep(.82,1.,p.y)));
    shine(.57*glow(p.y-curtain,30.)+.17*rays*glow(p.y,1.3));
    float f=abs(fract(atan(p.y,p.x)/1.0472+.5)-.5);
    shine((edge(length(p)-.64,.008)+edge(f,.012)*.66)*smoothstep(.1,.3,t)*(1.-smoothstep(.6,.7,length(p))));
}
void moon(vec2 p){
    vec2 q=p-vec2(.12,.21);
    float r=length(q);
    float fog=mist(p*4.+vec2(t*2.,0.));
    over(vec3(.14,.002,.041),sat(1.14-r)*(.5+fog*.6));
    shine(.56*glow(r-.6,5.));
    over(mix(vec3(1.,.085,.13),vec3(1.,.68,.34),sat(.44+p.y*.55+.25*fog)),fill(r-.6));
    shine(edge(r-.615,.004)+.35*edge(r-.65,.002));
    for(int i=0;i<4;i++){
        float k=float(i);
        vec2 cloud=vec2(p.x+sin(k*8.)*.53+t*.22,p.y-.51+k*.3);
        float band=length(cloud*vec2(1.,13.));
        over(vec3(.27,.014,.05),fill(band-.71)*.84);
        shine(.32*edge(band-.76,.014));
    }
}
void gate(vec2 p,int k){
    p.y=p.y*.5+.5;
    p.x=abs(p.x);
    float x=p.x-.58+.105*p.y;
    float post=rect(vec2(x,p.y-.41),vec2(.045,.415));
    float roof=rect(vec2(p.x,p.y-.84-.104*p.x*p.x),vec2(.92,.043));
    float beam=rect(vec2(p.x,p.y-.64),vec2(.71,.021));
    float plaque=rect(vec2(p.x,p.y-.737),vec2(.075,.085));
    float d=min(min(post,roof),min(beam,plaque));
    vec3 red=mix(vec3(.18,.002,.012),vec3(.92,.045,.012),sat(.5+x*12.+p.y*.4));
    if(roof<.0 || p.y<.133 || plaque<0.)red=vec3(.053,.009,.024);
    over(red,fill(d)*(.98-.19*float(k)));
    shine((.8*edge(d,.004)+.62*edge(p.y-.81-.104*p.x*p.x,.007)*step(p.x,.85))*(1.-.23*float(k)));
    float lamp=length((p-vec2(.68,.68))*vec2(1.,.72));
    shine(glow(lamp,20.)*2.8+fill(lamp-.031));
    shine(edge(p.x,.007)*fill(plaque));
}
void main(){
    int s=int(round(data.g*255.)),k=int(round(data.b*255.));
    t=data.r;col=vec4(0.);
    ink=s==0?vec3(.5,.12,1.):s==1?vec3(1.,.52,.06):s==2?vec3(.03,.75,1.):vec3(1.,.06,.15);
    hot=s==0?vec3(1.,.72,.97):s==1?vec3(1.,.97,.69):s==2?vec3(.76,1.,1.):vec3(1.,.64,.35);
    if(k==0){
        vec2 p=uv*vec2(1.6,1.);
        if(s==0)eclipse(p);else if(s==1)wings(p);else if(s==2)aurora(p);else moon(p);
        col.a*=1.-smoothstep(.86,1.,max(abs(uv.x),abs(uv.y)));
    }else if(k==1){
        float r=length(uv),a=atan(uv.y,uv.x);
        float expanding=.37+.55*fract(t*2.);
        float trace=pow(max(cos(32.*a),0.),12.)*edge(r-.66,.046);
        shine(.55*glow(r-.67,95.)+trace+.34*edge(r-.725,.006)+glow(r-expanding,48.)*(1.-fract(t*2.)));
    }else if(k==2){
        float beam=glow(t-.18,14.)+glow(t-.75,20.);
        shine((glow(uv.x,30.)+1.4*glow(uv.x,140.))*beam+.21*glow(uv.x,5.)*noise(vec2(uv.x*32.,t)));
        col.a*=1.-smoothstep(.35,1.,uv.y);
    }else if(k>=10){
        float h=uv.y;
        float rim=min(min(uv.x,1.-uv.x),abs(h-.72));
        if(h>.72)rim=min(rim,abs(.5-abs(uv.x-.5)-(h-.72)*1.7857));
        float face=fract(float(k)*.618);
        vec3 ice=mix(vec3(.018,.035,.36),vec3(.04,.99,1.),sat(.65*h+face*.46+.09*sin(uv.x*8.+h*9.)));
        over(ice,.87);shine(.85*glow(rim,47.)+.55*glow(h-fract(t*1.6),27.)+.17*face);
    }else if(k>=6){
        gate(uv,k-6);
    }else{
        vec2 p=rot(t*7.+float(k))*uv;
        if(k==3)shine(1.8*exp(-7.*length(p))+.94*exp(-14.*min(abs(p.x),abs(p.y)))*(1.-smoothstep(.1,.95,length(p))));
        if(k==4)shine(fill(abs(p.x)*2.7+abs(p.y)-.84));
        if(k==5){
            float d=length(p)-(.48+.19*cos(5.*atan(p.y,p.x)));
            over(mix(ink,hot,sat(.5+p.y)),fill(d));
            shine(.36*edge(d,.022));
        }
    }
    fragColor=vec4(col.rgb/max(.001,col.a),col.a*data.a);
}
