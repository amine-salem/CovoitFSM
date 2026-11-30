// Root build script. It declares the plugins the build MAY use, with
// `apply false` so the version is fixed once here and no code is applied
// to the root project itself (the root project produces no artifact).
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.google.services) apply false
}
