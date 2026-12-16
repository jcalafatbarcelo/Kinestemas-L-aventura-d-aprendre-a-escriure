// TEMP diagnostic: surface the Gradle failure as a workflow annotation.
gradle.buildFinished {
    failure?.let {
        var chain = it.toString()
        var c = it.cause
        while (c != null) { chain += " | cause: " + c.toString(); c = c.cause }
        val msg = chain.replace("%", "%25").replace("\n", "%0A").replace("\r", "%0D")
        println("::error title=Gradle failure::$msg")
    }
}

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "Kinestemas"
include(":app")
