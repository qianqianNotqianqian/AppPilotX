#include <jni.h>
#include <android/bitmap.h>
#include <GLES3/gl3.h>
#include <android/log.h>
#include <time.h>
#include <string.h>

#define LOG_TAG "TEST"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR,LOG_TAG,__VA_ARGS__)

static GLuint gProgram;
static GLuint gTex[2] = {0,0};
static int gW = 0, gH = 0;
static float gStartTime = 0;

float getTime() {
    timespec ts{};
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (float)ts.tv_sec + (float)ts.tv_nsec / 1e9f;
}

const char vertexShader[] = R"(
#version 300 es
layout(location=0) in vec2 aPos;
void main() {
    gl_Position = vec4(aPos, 0.0, 1.0);
}
)";

const char fragmentShader[] = R"(
#version 300 es
precision highp float;
out vec4 fragColor;
uniform vec3 iResolution;
uniform float iTime;
uniform sampler2D iChannel0;
uniform sampler2D iChannel1;

float hash(float n) { return fract(sin(n)*4357.5453); }
float noise(float g) {
    float p = floor(g), f = fract(g);
    f = f*f*(3.0-2.0*f);
    return mix(hash(p), hash(p+1.0), f);
}
float noise(vec3 g) {
    vec3 p = floor(g), f = fract(g);
    f = f*f*(3.0-2.0*f);
    float n = p.x + 57.0*p.y + 113.0*p.z;
    return mix(mix(mix(hash(n), hash(n+1.0), f.x),
                   mix(hash(n+57.0), hash(n+58.0), f.x), f.y),
               mix(mix(hash(n+113.0), hash(n+114.0), f.x),
                   mix(hash(n+170.0), hash(n+171.0), f.x), f.y), f.z);
}
const mat3 m3 = mat3(0.0,0.8,0.6,-0.8,0.36,-0.48,-0.6,-0.48,0.64);
float fbm(vec3 p) {
    float f=0.0;
    f+=0.5*noise(p); p*=m3*2.01;
    f+=0.25*noise(p); p*=m3*2.02;
    f+=0.125*noise(p); p*=m3*2.04;
    f+=0.0625*noise(p);
    return f/0.9375;
}
void rotate(inout vec2 p, float a) {
    float c=cos(a),s=sin(a);
    p=mat2(c,s,-s,c)*p;
}
vec2 opU(vec2 a, vec2 b) { return a.x<b.x?a:b; }

vec2 de(vec3 p) {
    vec3 op=p;
    p.x=abs(p.x)-3.3;
    p.z=mod(p.z+2.0,4.0)-2.0;
    vec4 q=vec4(p,1); q.xyz-=1.0;
    for(int i=0;i<6;i++) {
        q.xyz=abs(q.xyz+1.0)-1.0;
        q/=clamp(dot(q.xyz,q.xyz),0.25,1.0);
        q*=1.1; rotate(q.xy,-0.35);
    }
    vec2 f=vec2((length(q.xyz)-1.5)/q.w,1.0);
    f=opU(f,vec2(min(min(p.y+1.7,-p.y+2.0),min(op.x+4.0,-op.x+4.0)),0.0));
    vec3 sp=p;
    sp.xz=abs(sp.xz)-0.07;
    rotate(sp.xz,20.0*sp.y+20.0*iTime+5.0*noise(10.0*(op.z+p.y+5.0*iTime)));
    sp.xz+=0.02;
    float g=smoothstep(-1.1,-1.0,-sp.y)*smoothstep(-1.0,-0.8,sp.y);
    f=opU(f,vec2(length(sp.xz)-0.03*hash(iTime)*g,2.0));
    vec3 gp=p;
    gp.y+=1.6-smoothstep(-1.0,1.0,p.x);
    gp.x+=1.0;
    gp.z+=0.1-0.4*(gp.x*gp.x)*smoothstep(0.0,3.5,-p.x);
    gp.z=abs(gp.z)-0.2;
    gp=abs(abs(gp)-0.02)-0.05;
    f=opU(f,vec2(length(gp.zy)-0.04,3.0));
    op.y+=1.6; op.x=abs(op.x)-0.1;
    op=abs(abs(op)-0.06)-0.06;
    f=opU(f,vec2(length(op.xy)-0.05,3.0));
    return f;
}

vec2 trace(vec3 ro, vec3 rd, float mx) {
    float t=0.0,m=0.0;
    for(int i=0;i<100;i++) {
        vec2 s=de(ro+rd*t);
        if(s.x<0.0001||t>=mx) break;
        t+=s.x*0.75; m=s.y;
    }
    return t<mx?vec2(t,m):vec2(-1.0);
}

vec3 normal(vec3 p) {
    vec2 h=vec2(0.001,0.0);
    vec3 n=vec3(
        de(p+h.xyy).x-de(p-h.xyy).x,
        de(p+h.yxy).x-de(p-h.yxy).x,
        de(p+h.yyx).x-de(p-h.yyx).x
    );
    return normalize(n);
}

vec4 texcube(sampler2D s, vec3 p, vec3 n) {
    vec3 m=pow(abs(n),vec3(10.0));
    vec4 x=texture(s,p.zy);
    vec4 y=texture(s,p.xz);
    vec4 z=texture(s,p.xy);
    return (m.x*x+m.y*y+m.z*z)/(m.x+m.y+m.z);
}

vec3 render(vec3 ro, vec3 rd) {
    vec2 t=trace(ro,rd,20.0);
    if(t.x<0.0) return vec3(0.0);
    vec3 pos=ro+rd*t.x;
    vec3 nor=normal(pos);
    vec3 col=vec3(0.4);
    if(t.y==1.0) col*=texcube(iChannel0,0.5*pos,nor).rgb;
    if(t.y==3.0) col*=texcube(iChannel1,pos+iTime,nor).rgb*vec3(1.0,5.0,10.0);
    if(t.y==2.0) col=vec3(0.5,3.0,50.0)*hash(iTime);
    return col;
}

void main() {
    vec2 uv = (gl_FragCoord.xy-0.5*iResolution.xy)/iResolution.y;
    float time = iTime;
    vec3 ro = vec3(0.0,0.0,time);
    vec3 target = vec3(0.0,0.0,time+1.0);
    vec3 f=normalize(target-ro);
    vec3 r=normalize(cross(vec3(0,1,0),f));
    vec3 u=cross(f,r);
    vec3 rd=normalize(uv.x*r + uv.y*u + 2.0*f);
    vec3 col=render(ro,rd);
    col=1.0-exp(-col*0.5);
    col=pow(col,vec3(0.4545));
    fragColor=vec4(col,1.0);
}
)";

float vertices[] = {-1,1, -1,-1, 1,-1, -1,1, 1,-1, 1,1};

GLuint createShader(const char* src, GLenum type) {
    GLuint s = glCreateShader(type);
    glShaderSource(s,1,&src,0);
    glCompileShader(s);
    GLint ok;
    glGetShaderiv(s,GL_COMPILE_STATUS,&ok);
    if(!ok) { char b[1000]; glGetShaderInfoLog(s,1000,0,b); LOGE("SHADER ERR: %s",b); }
    return s;
}

extern "C" JNIEXPORT void JNICALL
Java_io_github_muntashirakon_AppManager_renderer_RendererElectricHydraulics_onSurfaceCreated(JNIEnv*,jobject) {
    GLuint vs=createShader(vertexShader,GL_VERTEX_SHADER);
    GLuint fs=createShader(fragmentShader,GL_FRAGMENT_SHADER);
    gProgram=glCreateProgram();
    glAttachShader(gProgram,vs);
    glAttachShader(gProgram,fs);
    glLinkProgram(gProgram);
    glDeleteShader(vs);
    glDeleteShader(fs);
    gStartTime = getTime();
}

extern "C" JNIEXPORT void JNICALL
Java_io_github_muntashirakon_AppManager_renderer_RendererElectricHydraulics_onSurfaceChanged(JNIEnv*,jobject,int w,int h) {
    gW=w; gH=h;
}

extern "C" JNIEXPORT void JNICALL
Java_io_github_muntashirakon_AppManager_renderer_RendererElectricHydraulics_loadTextures(JNIEnv* env,jobject,jobject b0,jobject b1) {
    for(int i=0;i<2;i++) {
        jobject b = i==0?b0:b1;
        AndroidBitmapInfo info{};
        void* px;
        AndroidBitmap_getInfo(env,b,&info);
        AndroidBitmap_lockPixels(env,b,&px);
        glGenTextures(1,&gTex[i]);
        glBindTexture(GL_TEXTURE_2D,gTex[i]);
        glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA,info.width,info.height,0,GL_RGBA,GL_UNSIGNED_BYTE,px);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
        AndroidBitmap_unlockPixels(env,b);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_io_github_muntashirakon_AppManager_renderer_RendererElectricHydraulics_onDrawFrame(JNIEnv*,jobject) {
    glClearColor(0,0,0,1);
    glClear(GL_COLOR_BUFFER_BIT);
    glUseProgram(gProgram);

    GLint aPos = glGetAttribLocation(gProgram,"aPos");
    glEnableVertexAttribArray(aPos);
    glVertexAttribPointer(aPos,2,GL_FLOAT,GL_FALSE,0,vertices);

    glUniform1f(glGetUniformLocation(gProgram,"iTime"), getTime()-gStartTime);
    glUniform3f(glGetUniformLocation(gProgram,"iResolution"), (float)gW, (float)gH, 1.0f);

    glActiveTexture(GL_TEXTURE0);
    glBindTexture(GL_TEXTURE_2D,gTex[0]);
    glUniform1i(glGetUniformLocation(gProgram,"iChannel0"),0);

    glActiveTexture(GL_TEXTURE1);
    glBindTexture(GL_TEXTURE_2D,gTex[1]);
    glUniform1i(glGetUniformLocation(gProgram,"iChannel1"),1);

    glDrawArrays(GL_TRIANGLES,0,6);
}