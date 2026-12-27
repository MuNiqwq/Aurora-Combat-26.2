#version 150
in vec2 uv;
in vec4 data;
out vec4 fragColor;

float cut(vec2 q,float bend,float delay,float lengthScale,float t) {
    float x=q.x/lengthScale;
    float p=clamp((t-delay)*4.6,0.0,1.0);
    float lo=-.79+1.63*smoothstep(.24,1.04,t);
    float hi=mix(-.79,.79,1.-(1.-p)*(1.-p));
    float taper=sqrt(max(0.,1.-x*x*1.6));
    float d=abs(q.y-bend*(.46-x*x));
    float width=.036*taper*(1.-.68*t);
    float mask=smoothstep(lo-.03,lo+.06,x)*(1.-smoothstep(hi-.08,hi+.01,x));
    return mask*(1.-smoothstep(width*.35,width+.005,d)+.66*exp(-38.*d));
}

mat2 rot(float a){return mat2(cos(a),-sin(a),sin(a),cos(a));}
float hash(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}
void main(){
    float t=data.r;
    int style=int(round(data.g*255.));
    int tint=int(round(data.b*255.));
    vec3 ink=tint==0?vec3(1.,.075,.14):tint==1?vec3(.03,.86,1.):tint==2?vec3(.69,.21,1.):vec3(1.,.58,.035);
    vec2 q=mat2(.78,-.626,.626,.78)*uv;
    float intensity=0.;
    if(style==0){
        intensity=cut(q,.17,0.,1.,t);
        intensity+=cut(q+vec2(.04,.145),.14,.035,.86,t);
        intensity+=cut(q-vec2(.055,.145),.19,.07,.76,t);
    }else if(style==1){
        intensity=cut(q,.07,0.,1.07,t)+cut(vec2(-q.y,q.x),-.08,.07,.91,t);
    }else if(style==2){
        float r=length(uv);
        float d=abs(r-(.09+.66*(1.-(1.-t)*(1.-t))));
        intensity=1.55*exp(-d*52.)+.41*exp(-d*17.);
        float rays=pow(max(0.,cos(atan(uv.y,uv.x)*12.+.45)),24.);
        intensity+=rays*smoothstep(.12,.35,r)*(1.-smoothstep(.45,.87,r))*(1.-t)*1.8;
    }else if(style==3){
        vec2 p=uv*rot(1.2*t);
        float r=length(p);
        for(int i=0;i<8;i++){
            vec2 b=rot(float(i)*.785+.13*sin(float(i)*43.))*p;
            float d=abs(b.y-.067*abs(fract(b.x*4.2+float(i)*.35)-.5));
            float limit=.72+.16*sin(float(i)*32.);
            intensity+=exp(-92.*d)*step(0.,b.x)*(1.-smoothstep(limit-.19,limit,b.x));
            intensity+=.8*exp(-124.*abs(b.y+.57*(b.x-.33)))*step(.31,b.x)*step(b.x,.55);
        }
        intensity*=1.-smoothstep(.0,.13,r-.95*smoothstep(0.,.22,t));
        intensity+=.64*exp(-23.*abs(r-.24));
    }else if(style==4){
        for(int i=0;i<4;i++) {
            vec2 b=rot(1.57*float(i)+.36)*uv;
            float n=hash(vec2(floor(b.x*12.),floor(t*18.)));
            float jitter=mix(n,hash(vec2(floor(b.x*12.)+1.,floor(t*18.))),fract(b.x*12.));
            float d=abs(b.y-(jitter-.5)*.24*sin(3.7*b.x));
            intensity+=(1.22*exp(-69.*d)+.34*exp(-15.*d))*step(0.,b.x)*(1.-smoothstep(.29,.89,b.x));
        }
    }else if(style==5){
        vec2 p=abs(rot(t*.7)*uv);
        float r=length(p);
        float star=.85*exp(-25.*min(p.x,p.y))+1.13*exp(-10.*r);
        intensity=star*(1.-smoothstep(.15,.89,r))+.71*exp(-58.*abs(p.x-p.y))*(1.-smoothstep(.09,.56,r));
        intensity+=.83*exp(-78.*abs(p.x+p.y-.77*t));
    }else if(style==6){
        vec2 p=rot(-.72+t*.94)*uv;
        float outer=length(p)-.69;
        float inner=length(p-vec2(.22,.075))-.69;
        float d=max(outer,-inner);
        intensity=(1.-smoothstep(-.02,.012,d))*.74+.84*exp(-64.*abs(d));
        intensity+=.76*exp(-44.*abs(length(p)-.81))*smoothstep(.08,.65,-p.x);
    }else if(style==7){
        vec2 p=abs(uv);
        float r=length(p),aim=.46+.35*exp(-t*12.);
        float frame=max(p.x,p.y);
        intensity=1.4*exp(-80.*abs(frame-aim))*smoothstep(aim-.23,aim-.19,min(p.x,p.y));
        intensity+=.92*exp(-92.*abs(r-.24))+.84*exp(-75.*min(p.x,p.y))*(1.-smoothstep(.06,.15,r));
        intensity+=.88*exp(-75.*abs(uv.y-.9+1.8*t))*step(frame,aim);
    }else{
        vec2 p=rot(t*1.3)*uv;
        float r=length(p);
        for(int i=0;i<5;i++){
            vec2 b=rot(float(i)*1.256637)*p;
            b.y-=.14*t;
            float d=length(vec2(b.x*1.45,b.y-.32))-.29+.10*exp(-28.*abs(b.x))*step(.43,b.y);
            intensity+=.48*(1.-smoothstep(-.02,.012,d))+.69*exp(-61.*abs(d));
            intensity+=1.45*exp(-58.*length(b-vec2(.0,.78*t)));
        }
        intensity+=exp(-64.*abs(r-.12));
    }

    float alpha=clamp(intensity*1.5,0.,1.)*(1.-smoothstep(.48,1.,t));
    vec3 color=mix(ink,vec3(1.),smoothstep(.76,1.75,intensity)*.88);
    fragColor=vec4(color,alpha);
}
