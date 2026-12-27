#version 150
in vec2 uv;
in vec4 data;
out vec4 fragColor;
const vec3 gold=vec3(1.,.61,.12),ice=vec3(.12,.74,1.),rose=vec3(1.,.09,.33),violet=vec3(.46,.12,1.);
float shine(float d,float w){return exp(-abs(d)*w);}
float hash(float i){return fract(sin(i*82.11)*13514.26);}
float ramp(float a,float b,float x){return smoothstep(a,b,x);}
void main(){
 int id=int(data.g*255.+.5);
 float t=data.r;
 vec2 p=uv; float x=abs(p.x),y=p.y;
 float a=0.;vec3 c=gold;
 if(data.b>.5){
    if(id!=0 && id!=3 && id!=5 && id!=7 && id!=9 && id!=11)discard;
    float start=id==3?.665:id==5?.68:id==7?.55:id==11?.22:.445;
    float f=(t-start)*3.7;
    if(id==11 && t>.61)f=(t-.76)*4.;
    if(id==9)f=t;
    if(f<0. || f>1.)discard;
    float r=length(p);
    a=(shine(r-.15-.78*sqrt(f),82.)+.38*shine(r-.17-.75*sqrt(f),22.))*(1.-f);
    if(id==11||id==9||id==5)c=ice;
    if(id==7)c=rose;
 }else if(id==0 || id==11){
    float k=id==11?(t<.39?t*1.48:t<.62?.577-(t-.39)*1.75:.175+(t-.62)*1.82):t;
    if(id==11)c=ice;
    float h=1.-smoothstep(.17,.445,k);
    float shaft=1.-smoothstep(.41,.72,k);
    float w=.068+.12*smoothstep(.25,.46,k);
    float j=sin(p.x*73.+k*8.);
    a=(.46*shine(x,5.)+.92*shine(x-w,89.)+.31*shine(x-.055,126.)+.22*max(0.,j)*shine(x,6.))*shaft*smoothstep(h-.06,h+.06,y);
    float rim=length(vec2(x,(y-h)*3.));
    a+=shine(rim-.245,81.)*shaft;
    a+=shine(x,120.)*shaft*smoothstep(h-.02,h+.065,y);
    if(id==0){
        float strike=shine(k-.445,14.);
        float rays=pow(.5+.5*cos(p.x*129.+sin(p.x*57.)*4.),5.);
        a+=rays*shine(x,4.6)*shaft*.98*smoothstep(h-.045,h+.09,y);
        a+=strike*shine(y-.025,14.)*shine(x,2.65)*1.8;
        float u=clamp((k-.44)*4.3,0.,1.);
        if(u>0. && u<1.){
            vec2 q=vec2(x,y-.04);
            float angle=atan(q.y,q.x);
            float j=hash(floor(angle*16.));
            float r=u*(.31+.42*j);
            a+=shine(length(q)-r,77.)*pow(abs(sin(angle*52.)),12.)*(1.-u)*1.9;
        }
    }
    if(id==11){
        vec2 q=vec2(x,y-.38);
        a+=shine(length(q)-.34,121.)*(.42+.64*step(.88,cos(atan(q.y,q.x)*36.)));
    }
 }else if(id==1){
    c=violet;
    float r=length(vec2(x,y-.405)*vec2(1.6,1.));
    float w=.36*sin(t*3.14159);
    a=shine(r-w,84.)+shine(r-w*.9,39.)*.59;
    a+=step(r,w)*(.6+.32*sin(atan(y-.405,p.x)*8.+r*54.+t*17.));
    if(r<w)c*=smoothstep(0.,w,r);
 }else if(id==2){
    c=ice;
    for(int i=0;i<7;i++){
        float j=float(i),h=smoothstep(.13+j*.036,.49+j*.034,t)*(.28+.45*hash(j));
        float u=abs(p.x-(j-3.)*.085*(1.+y*.72));
        if(y<h)a+=shine(u-.043*min(1.,(h-y)*8.),115.)*.67+step(u,.04)*.125;
    }
 }else if(id==3){
    float f=smoothstep(.04,.32,t);
    a=shine(x-.19-.075*sin(y*7.+t*11.),77.)*step(y,.79*f)*(1.-smoothstep(.33,.7,t));
    a+=shine(length(vec2(x,(y-.75*f)*2.))-.24,68.)*(1.-smoothstep(.3,.64,t));
 }else if(id==5){
    c=ice;
    float lift=.17*smoothstep(.04,.28,t);
    float bottom=.3+lift+.62*smoothstep(.46,.58,t);
    a=shine(x-.12-(y-.4)*.28,170.)*smoothstep(bottom,bottom+.018,y);
    a+=shine(x-.037,189.)*smoothstep(bottom+.12,bottom+.14,y)*.62;
 }else if(id==6){
    c=vec3(.17,1.,.74);
    float v=y*23.+t*16.;
    a=shine(p.x-(.08+.32*y)*sin(v),76.)*(.64+.36*cos(v));
    a+=shine(p.x-(.06+.36*y)*sin(v+2.),89.)*.67;
 }else if(id==7){
    c=rose;
    float b=.89*(1.-smoothstep(.02,.25,t));
    a=(shine(p.x-y*.54,122.)+shine(p.x-y*.54-.04,62.)*.29)*step(b,y)*(1.-smoothstep(.37,.69,t));
 }else if(id==8){
    c=ice;
    float h=.52*(1.-smoothstep(.22,.92,t));
    a=shine(y-h,185.)*shine(x,4.)*2.+.34*shine(x-.21,120.)*step(y,.59);
 }else if(id==9){
    c=ice;
    a=shine(y-.057-.022*sin(16.*x+t*8.),124.);
 }else if(id==10){
    c=rose;
    a=shine(y-.32-p.x*.25,137.)*shine(t-.285,11.)*2.;
 }else c=vec3(1.,.24,.015);
 if(data.b<.5 && (id==4 || id==10 || id==9 || id==0)){
    vec2 q=vec2(p.x*11.,y*15.-t*(id==10?-8.:13.));
    float n=hash(dot(floor(q),vec2(7.,37.)));
    vec2 z=fract(q)-.5;
    if(n>.56){
        float d=length(z*vec2(1.5,1.));
        float spark=id==9?shine(d-.135,43.):shine(d,id==10?9.:15.);
        a+=spark*shine(x,3.)*1.85;
    }
 }
 float fade=smoothstep(0.,.1,t)*(1.-smoothstep(.77,1.,t))*(1.-smoothstep(.68,1.,x))*(1.-smoothstep(.89,1.,y));
 fragColor=vec4(mix(c,vec3(1.),smoothstep(.73,1.65,a)),min(1.,a)*fade*data.a);
}