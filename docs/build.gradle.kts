import com.android.build.gradle.internal.tasks.factory.dependsOn
import org.codehaus.groovy.runtime.ResourceGroovyMethods.deleteDir
import java.util.Locale

plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = BuildConfig.APPLICATION_DOC_ID
    buildToolsVersion = BuildConfig.BUILD_TOOLS_VERSION

    defaultConfig {
        compileSdk = BuildConfig.COMPILE_SDK
        minSdk = BuildConfig.MIN_SDK
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        encoding = "UTF-8"
    }
    abstract class InjectedExecOps @Inject constructor(val execOps: ExecOperations)
    // 构建文档任务
    val buildDocs by tasks.registering {
        val injected = project.objects.newInstance(InjectedExecOps::class.java)
        doLast {
            println("=== docs: start ===")
            val scriptPath = "${rootProject.projectDir.absolutePath}/scripts/make_docs.sh"
            val rootDir = rootProject.projectDir

            injected.execOps.exec {
                workingDir = rootDir
                executable = "D:/Git/bin/bash.exe"
                args(scriptPath)
            }
            println("=== docs: finish ===")
        }
    }

    val cleanupDocs by tasks.registering {
        doLast {
            val file = File("${rootProject.projectDir.absolutePath}/docs/src/main/res")
            if (file.exists()) {
                deleteDir(file)
            }
        }
    }

    fun deleteDir(dir: File?): Boolean {
        if (dir == null) return false
        if (dir.isDirectory) {
            val children = dir.list() ?: return false
            for (child in children) {
                val success = deleteDir(File(dir, child))
                if (!success) return false
            }
        }
        return dir.delete()
    }
    tasks.preBuild.dependsOn(buildDocs)
    tasks.clean.dependsOn(cleanupDocs)
}
