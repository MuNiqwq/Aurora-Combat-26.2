#version 150
uniform sampler2D Sampler0;
in vec2 uv;
in vec4 data;
out vec4 fragColor;
float hash(vec2 p){return fract(sin(dot(p,vec2(17.4,92.7)))*9512.31);}
void main(){
 vec4 skin=texture(Sampler0,uv);
 if(skin.a<.1)discard;
 int i=int(data.b*255.+.5);
 float t=data.r,h=data.g,noise=hash(floor(uv*64.));
 vec3 c=skin.rgb*data.a;
 float burn=smoothstep(.66,.99,t);
 if(i==2){
    float q=smoothstep(.18,.73,t)-h;
    c=mix(c,vec3(.13,.57,.94)+skin.rgb*.63,smoothstep(-.04,.04,q)*.69);
    c+=vec3(.25,.85,1.)*exp(-abs(q)*58.);
 }else if(i==4){
    float q=smoothstep(.27,.94,t)-h+.18*(noise-.5);
    if(q>.084)discard;
    c+=vec3(1.,.26,.012)*exp(-abs(q)*20.)*2.;
 }else if(i==8){
    float q=1.-smoothstep(.26,.89,t)-h;
    if(q<-.05)discard;
    c+=vec3(.1,.87,1.)*exp(-abs(q)*25.);
 }else if(i==0 || i==11){
    c+=vec3(1.,.71,.22)*.5*exp(-abs(t-(i==0?.39:.27))*16.);
 }else if(i==10){
    c+=vec3(1.,.16,.37)*burn;
 }
 if(noise<burn)discard;
 fragColor=vec4(c,skin.a);
}