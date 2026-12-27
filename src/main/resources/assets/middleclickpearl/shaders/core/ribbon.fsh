#version 150
in vec2 uv;
in vec4 data;
out vec4 fragColor;
float line(float d,float w){return exp(-abs(d)*w);}
float noise(float x){float i=floor(x);return mix(fract(sin(i*32.2)*873.4),fract(sin((i+1.)*32.2)*873.4),fract(x));}
void main(){
 int id=int(data.g*255.+.5);
 float t=data.r*6.283185,x=uv.x,y=uv.y,phase=x*2.4-t*2.;
 float v=y-.14*sin(phase),a=0.;
 vec3 c;
 if(id==0){
    c=mix(vec3(.12,1.,.83),vec3(.4,.18,1.),.5+.5*sin(phase*.65+y*3.));
    a=.64*line(v,3.)+line(y+.31*cos(x*1.7-t*3.),16.)+.7*line(y-.42*sin(phase),26.);
 }else if(id==1){
    c=vec3(.26,.69,1.);
    vec2 q=vec2(fract(x*.68-t/3.14159)-.5,y*.56);
    a=.65*line(y,8.)+.35*line(y,3.)+2.*exp(-10.*sqrt(abs(q.x*q.y)) -3.*length(q));
 }else if(id==2){
    c=mix(vec3(1.,.12,.015),vec3(1.,.86,.16),line(v,3.));
    a=1.45*line(v,5.)+.58*line(y+.35*sin(phase*2.),7.)+.65*pow(noise(x*9.-t*3.+y*4.),3.)*(1.-abs(y));
 }else if(id==3){
    c=mix(vec3(1.,.08,.38),vec3(1.,.77,.94),.5+.5*sin(x-t));
    vec2 q=vec2(fract(x*.75)-.5,y*.56-.23*sin(floor(x*.75)*16.+t));
    float r=.145+.042*cos(5.*atan(q.y,q.x)+t*3.);
    a=.55*line(v,6.)+1.-smoothstep(r-.03,r+.01,length(q))+.6*line(length(q)-r,32.);
 }else if(id==4){
    c=vec3(.37,.24,1.);
    float u=x*4.+sin(t*6.);
    float bolt=y-.61*(noise(u)-.5)-.26*(noise(u*3.)-.5);
    a=1.6*line(bolt,16.)+.44*line(bolt,3.)+.6*line(v+.2*sin(phase*5.),24.);
 }else if(id==5){
    c=.52+.48*cos(vec3(0.,2.1,4.2)+y*4.+x*.77-t*3.);
    a=1.-smoothstep(.23,.81,abs(y))+.4*line(abs(y)-.49,26.);
 }else if(id==6){
    c=mix(vec3(.8,.1,1.),vec3(.03,.96,.91),.5+.5*sin(phase));
    a=1.2*line(y-.47*sin(phase),9.)+1.2*line(y+.47*sin(phase),9.)+.2*line(y,2.);
 }else{
    c=vec3(.98,.21,.085);
    float f=fract(x*.88-t/3.14159-.22*abs(y));
    a=.45*line(y,5.)+line(f-.55,9.)*1.75+line(abs(y)-.47,19.)*.64;
 }
 a*=1.-smoothstep(.7,1.,abs(y));
 fragColor=vec4(mix(c,vec3(1.),smoothstep(.75,1.75,a)),min(1.,a)*data.a);
}