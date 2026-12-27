#version 150
in vec2 uv;
in vec4 data;
out vec4 fragColor;
const float PI=3.14159265;
const vec3 gold=vec3(1.,.56,.095), ice=vec3(.18,.89,1.), rose=vec3(1.,.085,.36), violet=vec3(.54,.2,1.);
vec4 col=vec4(0.);
float t;
float hash(float x){return fract(sin(x*41.79)*14731.45);}
float sat(float x){return clamp(x,0.,1.);}
float mask(float d){return 1.-smoothstep(-.004,.004,d);}
mat2 rot(float a){return mat2(cos(a),sin(a),-sin(a),cos(a));}
float line(vec2 p,vec2 a,vec2 b){
 vec2 v=b-a;return length(p-a-v*sat(dot(p-a,v)/dot(v,v)));
}
void paint(vec3 c,float a){a=sat(a);col=vec4(mix(col.rgb,c,a),mix(col.a,1.,a));}
void light(vec3 c,float a){
 col.rgb+=c*a;col.a=max(col.a,sat(a));
}
void edge(vec3 c,float d,float k){
 float q=abs(d)*k;
 light(c,.46*exp(-q*.19)+.84*exp(-q));
 light(vec3(1.),.87*exp(-q*2.));
}
void spark(vec2 p,vec3 c,float s){
 vec2 d=abs(p)/s;
 light(c,exp(-length(d)*3.)+.92*exp(-min(d.x,d.y)*28.-length(d)));
 light(vec3(1.),exp(-length(d)*12.));
}
void dust(vec2 p,vec3 c){
 vec2 a=p*6.;a.y-=t*3.;
 float h=hash(dot(floor(a),vec2(23.,7.)));
 if(h>.65)spark(fract(a)-.5,c,.12+.17*sin(t*7.+h*150.)*.5);
}
void iris(vec2 p){
 float r=length(p),a=atan(p.y,p.x);
 float open=smoothstep(.02,.26,t)*(1.-smoothstep(.72,.94,t));
 vec2 v=abs(p);
 float d=v.y-.33*open*(1.-pow(v.x/.81,1.7));
 float ray=abs(fract(a*12./PI+t*.37)-.5);
 edge(gold,r-.557,286.);
 light(gold,mask(ray-.028)*mask(abs(r-.615)-.047)*1.3);
 edge(gold,abs(v.x)+abs(v.y)-.7,212.);
 paint(vec3(.045,.017,.07),mask(d));
 vec2 q=p-vec2(.09*sin(t*8.),0.);
 float b=atan(q.y,q.x),l=length(q);
 if(d<0. && l<.294){
   float k=.51+.19*sin(71.*b+l*16.-t*5.)+.21*sin(127.*b);
   paint(mix(rose,gold,k)*(.65+k*.6),1.);
   edge(gold,l-.245,144.);
   float slit=length(q*vec2(3.4,1.))-.196;
   paint(vec3(.012,.004,.025),mask(slit));
   edge(gold,slit,155.);
   spark(q-vec2(.052,.11),vec3(1.),.093);
 }
 edge(gold,d,174.);
 edge(gold,v.y-.33*open*(1.-pow(v.x/.81,1.7))-.07,290.);
 spark(vec2(v.x-.812,p.y),gold,.12);
}
void city(vec2 p){
 float r=length((p-vec2(0.,.14))*vec2(1.,1.05));
 vec3 sun=mix(rose,gold,sat(p.y+.16));
 light(rose,.45*exp(-5.*abs(r-.51)));
 paint(sun,mask(r-.5)*step(.14,fract((p.y+t*.09)*18.)));
 for(int i=0;i<3;i++){
    float f=float(i);
    vec2 q=p*vec2(8.-1.5*f,1.);
    q.x+=f*3.33;
    float h=hash(floor(q.x)+41.*f+3.);
    float peak=(.25+.68*h-.19*f+.19*(1.-abs(p.x)))*smoothstep(.0,.32,t-h*.08);
    float u=abs(fract(q.x)-.5);
    float base=p.y+.57;
    float d=max(max((u-.44)*.15,base-peak),-base);
    vec3 c=mix(violet,ice,h);
    paint(vec3(.014,.018,.105)+c*.12,mask(d));
    if(d<0.)light(c,step(.48,hash(floor(q.x*6.)+floor(base*24.)*87.+f))*step(.42,fract(q.x*6.))*step(.48,fract(base*24.))*.64);
    edge(c,d,303.);
    if(h>.73)spark(vec2(u*.15,base-peak),rose,.047);
 }
 edge(ice,abs(p.y+.57)+max(0.,abs(p.x)-.84),130.);
 spark(vec2(p.x-1.6*t+.78,p.y+.57),ice,.18);
}
void slash(vec2 p){
 for(int i=0;i<3;i++){
    float f=float(i),k=smoothstep(.08*f,.08*f+.14,t);
    vec2 q=rot(f==0.?.81:f==1.?-.68:.13)*p;
    q.y+=.09*(f-1.)+.095*q.x*q.x;
    q.x+=.06*sign(q.y)*t;
    float w=(.027+.062*t)*(1.-abs(q.x));
    float d=max(abs(q.y)-w,max(q.x+.89-1.78*k,-.89-q.x));
    paint(vec3(.057,.003,.048),mask(d));
    edge(vec3(1.,.022,.085),d,162.);
    if(k<1.)spark(q-vec2(1.78*k-.89,0.),rose,.17);
 }
}
void wave(vec2 p){
 vec2 q=p*vec2(17.,1.);
 float i=floor(q.x+.5);
 float b=.09+.61*(1.-abs(i)/15.)*(.56+.44*sin(hash(i+71.)*6.+t*27.));
 vec3 c=mix(ice,rose,.5+.5*sin(p.x*4.-t*8.));
 float d=max(abs(fract(q.x+.5)-.5)-.326,abs(p.y)-b);
 paint(c,mask(d)*step(.16,fract(p.y*28.)));
 light(c,.41*exp(-abs(d)*11.));
 edge(c,p.y-.16*sin(11.*p.x+t*14.)*cos(p.x*1.8),159.);
}
void stars(vec2 p){
 vec2 pts[7]=vec2[7](vec2(-.79,.36),vec2(-.52,.29),vec2(-.35,.08),vec2(-.06,.045),vec2(.16,-.35),vec2(.62,-.27),vec2(.76,.19));
 for(int i=0;i<7;i++){
    vec2 a=pts[i],b=pts[i==6?3:i+1];
    float f=smoothstep(.036*float(i),.036*float(i)+.1,t);
    if(f>.001) {
        edge(violet,line(p,a,mix(a,b,f)),108.);
        spark(p-a,vec3(.52,.83,1.),(.22+.046*sin(t*17.+float(i)))*f);
    }
 }
 dust(p,ice);
}
void main(){
 t=data.r;
 int id=int(data.g*255.+.5);
 float grow=.6+.4*smoothstep(0.,.18,t);
 vec2 p=uv/grow;
 if(id==1)iris(p);
 else if(id==2)city(p);
 else if(id==3)slash(p);
 else if(id==4)wave(p);
 else stars(p);
 float fade=smoothstep(.0,.095,t)*(1.-smoothstep(.78,.994,max(abs(p.x),abs(p.y))));
 fragColor=vec4(col.rgb/max(col.a,.001),col.a*fade*data.a);
}