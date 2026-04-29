#include <jni.h>
#include <android/log.h>
#include <android/bitmap.h>
#include <GLES3/gl3.h>
#include <cstring>
#include <cmath>
#include <sys/time.h>

#define LOG_TAG "ShaderRenderer"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

static int screenWidth = 0;
static int screenHeight = 0;
static int renderWidth = 0;
static int renderHeight = 0;
static float resolutionScale = 1.0f;
static GLuint programHandle = 0;
static GLuint textureHandle = 0;
static GLint timeHandle = -1;
static GLint resolutionHandle = -1;
static GLint mouseHandle = -1;
static GLint textureUniformHandle = -1;
static jlong startTime = 0;

const char* VERTEX_SHADER = R"(
    #version 300 es
    in vec3 aPosition;
    void main() {
        gl_Position = vec4(aPosition, 1.0);
    }
)";

// 片段着色器源码 (你的核心Shader)
const char* FRAGMENT_SHADER = R"(
    #version 300 es
    precision highp float;
    uniform vec3 iResolution;
    uniform float iTime;
    uniform vec4 iMouse;
    uniform sampler2D iChannel0;
    out vec4 fragColor;

    #define MAX_STEPS 100.0
    #define MIN_DIST 0.001
    #define MAX_DIST 75.0
    #define pi 3.14159
    #define oz vec2(0.01,0.0)
    #define rot(a) mat2(cos(a), sin(a), -sin(a), cos(a))
    #define c1 mix(2.0*vec4(0.3, 0.25, 0.2, 0.0), vec4(0.5), 0.75)
    #define c2 mix(2.0*vec4(0.2, 0.25, 0.3, 1.0), vec4(0.5), 0.75)
    #define sat(t) clamp(t, 0.0, 1.0)

    struct RayMarch {
        float dist;
        float steps;
        vec3 pos;
        vec3 normal;
        vec4 col;
    };

    float rand(vec2 p) {
        return fract(sin(dot(p, vec2(12.543,514.123)))*4732.12);
    }

    float box(vec2 p, vec2 r) {
        vec2 d = abs(p) - r;
        return length(max(d, 0.0)) + min(max(d.x, d.y), 0.0);
    }

    float greeble(vec3 p) {
        float r = 0.0;
        for (int i = 0; i < 4; i++) {
            p += 2.0*rand(floor(p.xz));
            r += sign(sin(p.x)*sin(p.y)*sin(p.z));
            p *= 2.0;
        }
        return r;
    }

    float scene(vec3 p) {
        float gr = 0.01*greeble(0.5*p);
        vec3 pc = p;
        pc.z = mod(pc.z,40.0)-20.0;
        p.xy = abs(p.xy);
        p.x = mod(p.x,2.0)-1.0;
        p.z = mod(p.z,2.0)-1.0;
        p.y = mod(p.y,2.0)-0.0;
        float r = 1.0-p.y;
        r = max(r, -box(pc.yz, vec2(2.5,10.0)));
        r = min(r, box(p.xz, vec2(0.1)));
        r = min(r, box(p.xy-vec2(0.0,1.0), vec2(0.1)));
        r = min(r, box(p.zy-vec2(0.0,1.0), vec2(0.1)));
        return 0.9*r+gr;
    }

    vec4 textureColor(vec3 p, vec3 n) {
        int axis = (abs(n.y)>=0.9 ? 0 : (abs(n.z)>=0.9 ? 1 : 2));
        vec2 tc = (axis==0 ? p.xz : (axis==1 ? p.xy : p.yz));
        tc *= 0.5;
        tc += 0.1*p.z;
        tc += 0.25*p.y;
        vec4 col = texture(iChannel0, tc);
        col *= col*col;
        col = vec4(3.0*col.r);
        return sat(col);
    }

    RayMarch march(vec3 cam, vec3 ray) {
        float dist = 0.0;
        float d = 0.0;
        float steps = 0.0;
        vec3 p;
        while (steps < MAX_STEPS) {
            p = cam + ray * dist;
            d = scene(p);
            dist += 0.75*d;
            if (d < MIN_DIST || dist > MAX_DIST) break;
            steps++;
        }
        vec3 n = normalize(d-vec3(scene(p-oz.xyy), scene(p-oz.yxy), scene(p-oz.yyx)));
        vec4 col = textureColor(p,n);
        return RayMarch(dist, steps, p, n, col);
    }

    void main() {
        vec2 uv = gl_FragCoord.xy/iResolution.y;
        uv -= iResolution.xy/iResolution.y/2.0;

        vec3 cam = vec3(0.0);
        cam.z += 0.5*iTime;
        vec3 ray = normalize(vec3(uv.x, uv.y, 0.8));

        float rx = (iMouse.z >= 0.5 ? iMouse.x/iResolution.x*2.0*pi-pi : 0.25*sin(0.2*iTime));
        float ry = (iMouse.z >= 0.5 ? iMouse.y/iResolution.y*pi-pi/2.0 : sin(0.3*iTime)*smoothstep(-1.0, 1.0, sin(0.6*iTime)));

        ray.yz *= rot(ry);
        ray.xz *= rot(rx);
        ray.xy *= rot(pi/2.0);

        RayMarch rm = march(cam, ray);

        float l1 = max(dot(rm.normal, normalize(vec3(1.0, -1.0, 0.0))), 0.0);
        float l2 = max(dot(rm.normal, normalize(vec3(1.0, 1.0, 0.0))), 0.0);
        float l3 = max(dot(rm.normal, normalize(vec3(0.0, 0.0, -1.0))), 0.0);
        float l4 = max(dot(rm.normal, normalize(vec3(-1.0, 0.0, 0.0))), 0.0);
        float l5 = max(dot(rm.normal, normalize(vec3(0.0, 0.0, 1.0))), 0.0);

        vec4 l = rm.col*2.0*c1*((l1+l2)+0.3*(l3+l5)+0.2*l4);
        float drk = sat(rm.pos.x/15.0+1.0);
        drk *= drk*drk;
        float lght = sat(rm.pos.x/20.0-0.1);
        float d = 1.0-rm.dist/MAX_DIST;
        d *= d*d*d;

        fragColor = drk*l*d+2.5*c1*lght;
    }
)";

// 获取当前时间(秒)
static float getCurrentTime() {
    struct timeval tv;
    gettimeofday(&tv, nullptr);
    jlong now = tv.tv_sec * 1000LL + tv.tv_usec / 1000LL;
    return (now - startTime) / 1000.0f;
}

// 编译Shader
static GLuint compileShader(GLenum type, const char* source) {
    GLuint shader = glCreateShader(type);
    glShaderSource(shader, 1, &source, nullptr);
    glCompileShader(shader);

    GLint compiled;
    glGetShaderiv(shader, GL_COMPILE_STATUS, &compiled);
    if (!compiled) {
        GLint len;
        glGetShaderiv(shader, GL_INFO_LOG_LENGTH, &len);
        char* log = new char[len];
        glGetShaderInfoLog(shader, len, &len, log);
        LOGE("Shader编译失败: %s", log);
        delete[] log;
        glDeleteShader(shader);
        return 0;
    }
    return shader;
}

// 加载纹理 (JNI传入Bitmap)
extern "C" JNIEXPORT void JNICALL
Java_io_github_muntashirakon_AppManager_renderer_RendererWorld_loadTexture(JNIEnv* env, jobject thiz, jobject bitmap) {
    AndroidBitmapInfo info;
    AndroidBitmap_getInfo(env, bitmap, &info);
    void* pixels;
    AndroidBitmap_lockPixels(env, bitmap, &pixels);

    // 生成纹理
    glGenTextures(1, &textureHandle);
    glBindTexture(GL_TEXTURE_2D, textureHandle);

    // 纹理参数
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT);
    glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_REPEAT);

    // 上传纹理数据
    glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, info.width, info.height, 0, GL_RGBA, GL_UNSIGNED_BYTE, pixels);

    AndroidBitmap_unlockPixels(env, bitmap);

    // 绑定纹理单元
    textureUniformHandle = glGetUniformLocation(programHandle, "iChannel0");
    glActiveTexture(GL_TEXTURE0);
    glBindTexture(GL_TEXTURE_2D, textureHandle);
    glUniform1i(textureUniformHandle, 0);

    LOGD("纹理加载完成");
}

// Surface创建
extern "C" JNIEXPORT void JNICALL
Java_io_github_muntashirakon_AppManager_renderer_RendererWorld_onSurfaceCreated(JNIEnv* env, jobject thiz) {
    // 初始化时间
    struct timeval tv;
    gettimeofday(&tv, nullptr);
    startTime = tv.tv_sec * 1000LL + tv.tv_usec / 1000LL;

    // 编译着色器
    GLuint vertexShader = compileShader(GL_VERTEX_SHADER, VERTEX_SHADER);
    GLuint fragmentShader = compileShader(GL_FRAGMENT_SHADER, FRAGMENT_SHADER);

    // 创建程序
    programHandle = glCreateProgram();
    glAttachShader(programHandle, vertexShader);
    glAttachShader(programHandle, fragmentShader);
    glLinkProgram(programHandle);

    GLint linked;
    glGetProgramiv(programHandle, GL_LINK_STATUS, &linked);
    if (!linked) {
        GLint len;
        glGetProgramiv(programHandle, GL_INFO_LOG_LENGTH, &len);
        char* log = new char[len];
        glGetProgramInfoLog(programHandle, len, &len, log);
        LOGE("程序链接失败: %s", log);
        delete[] log;
        return;
    }

    // 获取Uniform位置
    timeHandle = glGetUniformLocation(programHandle, "iTime");
    resolutionHandle = glGetUniformLocation(programHandle, "iResolution");
    mouseHandle = glGetUniformLocation(programHandle, "iMouse");

    // 清屏颜色
    glClearColor(0.0f, 0.0f, 0.0f, 1.0f);
    LOGD("渲染器创建完成");
}

// Surface尺寸变化
extern "C" JNIEXPORT void JNICALL
Java_io_github_muntashirakon_AppManager_renderer_RendererWorld_onSurfaceChanged(JNIEnv* env, jobject thiz, jint width, jint height) {
    screenWidth = width;
    screenHeight = height;
    glViewport(0, 0, width, height);
    LOGD("尺寸改变: %d x %d", width, height);
}

// 绘制帧
extern "C" JNIEXPORT void JNICALL
Java_io_github_muntashirakon_AppManager_renderer_RendererWorld_onDrawFrame(JNIEnv* env, jobject thiz) {
    // 清屏
    glClear(GL_COLOR_BUFFER_BIT);
    glUseProgram(programHandle);

    // 设置Uniform
    float time = getCurrentTime();
    glUniform1f(timeHandle, time);
    glUniform3f(resolutionHandle, (float)screenWidth, (float)screenHeight, 1.0f);
    glUniform4f(mouseHandle, 0.0f, 0.0f, 0.0f, 0.0f);

    // 全屏顶点数据
    const float vertices[] = {
            -1.0f, -1.0f, 0.0f,
            1.0f, -1.0f, 0.0f,
            -1.0f, 1.0f, 0.0f,
            1.0f, 1.0f, 0.0f
    };

    // 设置顶点属性
    GLint positionHandle = glGetAttribLocation(programHandle, "aPosition");
    glEnableVertexAttribArray(positionHandle);
    glVertexAttribPointer(positionHandle, 3, GL_FLOAT, GL_FALSE, 0, vertices);

    // 绘制
    glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
    glDisableVertexAttribArray(positionHandle);
}
