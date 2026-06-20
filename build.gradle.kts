// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

val publicationGroup = providers.environmentVariable("GROUP")
    .zip(providers.environmentVariable("ARTIFACT")) { group, artifact -> "$group.$artifact" }
    .orElse("io.senovative.glassview")
val publicationVersion = providers.environmentVariable("VERSION")
    .orElse(libs.versions.version.name)

allprojects {
    group = publicationGroup.get()
    version = publicationVersion.get()
}
