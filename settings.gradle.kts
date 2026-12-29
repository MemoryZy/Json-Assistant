rootProject.name = "Json Assistant"

// 插件解析仓库：插件门户偶发不可用时，回落到 Maven Central 与国内镜像，
// 避免构建在解析 plugins {} 阶段直接失败（如 kover 0.6.1）。
pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://maven.aliyun.com/repository/gradle-plugin")
        maven("https://maven.aliyun.com/repository/public")
    }
}
