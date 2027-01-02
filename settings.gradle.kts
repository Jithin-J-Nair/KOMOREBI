pluginManagement { repositories { maven { url = uri("/home/hatch/workspace/tools/maven-local") }; google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { maven { url = uri("/home/hatch/workspace/tools/maven-local") }; google(); mavenCentral() } }
rootProject.name = "KOMOREBI"
include(":app")
