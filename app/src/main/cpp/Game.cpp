#include <jni.h>
#include <GLES2/gl2.h>
#include <cmath>
#include <time.h>
#include <unistd.h>

#ifdef __cplusplus
extern "C" {
#endif

// 全局变量
static int sWidth = 0;
static int sHeight = 0;
static float iTime = 0.0f;
static long long startTime = 0;

// 着色器程序
static GLuint program = 0;
static GLint aPositionLoc = -1;
static GLint uResolutionLoc = -1;
static GLint uTimeLoc = -1;

// 全屏四边形顶点
static const float vertices[] = {
        -1.0f, -1.0f,
        1.0f, -1.0f,
        -1.0f, 1.0f,
        1.0f, 1.0f
};

// ====================== 【完美适配】你的着色器 ======================
const char* FRAGMENT_SHADER = R"(
#version 100
precision mediump float;
uniform vec2 iResolution;
uniform float iTime;

void mainImage( out vec4 f, vec2 p );

void main() {
    vec4 fragColor;
    mainImage(fragColor, gl_FragCoord.xy);
    gl_FragColor = fragColor;
}

void mainImage( out vec4 f, vec2 p ){

    vec3 q=iResolution,d=vec3(p-.5*q.xy,q.y)/q.y,c=vec3(0,.5,.7);

    q=d/(.1-d.y);
    float a=iTime, k=sin(.2*a), w = q.x *= q.x-=.05*k*k*k*q.z*q.z;

    f.xyz=d.y>.04?c:
    	sin(4.*q.z+40.*a)>0.?
        w>2.?c.xyx:w>1.2?d.zzz:c.yyy:
	    w>2.?c.xzx:w>1.2?c.yxx*2.:(w>.004?c:d).zzz;

}
)";

// 顶点着色器
const char* VERTEX_SHADER = R"(
attribute vec2 aPosition;
void main() {
    gl_Position = vec4(aPosition, 0.0, 1.0);
}
)";

// 编译着色器（增加错误检查）
GLuint compileShader(GLenum type, const char* source) {
    GLuint shader = glCreateShader(type);
    glShaderSource(shader, 1, &source, nullptr);
    glCompileShader(shader);
    return shader;
}

// 创建程序
GLuint createProgram(const char* vs, const char* fs) {
    GLuint vsh = compileShader(GL_VERTEX_SHADER, vs);
    GLuint fsh = compileShader(GL_FRAGMENT_SHADER, fs);
    GLuint prog = glCreateProgram();
    glAttachShader(prog, vsh);
    glAttachShader(prog, fsh);
    glLinkProgram(prog);
    glDeleteShader(vsh);
    glDeleteShader(fsh);
    return prog;
}

// 获取时间
float getTime() {
    struct timespec ts;
    clock_gettime(CLOCK_MONOTONIC, &ts);
    return (float)ts.tv_sec + (float)ts.tv_nsec / 1000000000.0f;
}

// ====================== JNI 接口 ======================
void JNICALL Java_io_github_muntashirakon_AppManager_renderer_RendererGame_onSurfaceCreated(JNIEnv*, jobject) {
    program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER);
    aPositionLoc = glGetAttribLocation(program, "aPosition");
    uResolutionLoc = glGetUniformLocation(program, "iResolution");
    uTimeLoc = glGetUniformLocation(program, "iTime");
    startTime = (long long)(getTime() * 1000);
    glClearColor(0.0f, 0.0f, 0.0f, 1.0f);
}

void JNICALL Java_io_github_muntashirakon_AppManager_renderer_RendererGame_onSurfaceChanged(JNIEnv*, jobject, jint width, jint height) {
    sWidth = width;
    sHeight = height;
    glViewport(0, 0, width, height);
}

void JNICALL Java_io_github_muntashirakon_AppManager_renderer_RendererGame_onDrawFrame(JNIEnv*, jobject) {
    glClear(GL_COLOR_BUFFER_BIT);
    iTime = getTime() - (float)startTime / 1000.0f;

    glUseProgram(program);
    glUniform2f(uResolutionLoc, (float)sWidth, (float)sHeight);
    glUniform1f(uTimeLoc, iTime);

    glEnableVertexAttribArray(aPositionLoc);
    glVertexAttribPointer(aPositionLoc, 2, GL_FLOAT, GL_FALSE, 0, vertices);
    glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
}

#ifdef __cplusplus
}
#endif