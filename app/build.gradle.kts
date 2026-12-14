import java.io.ByteArrayOutputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val zomb1Version = rootProject.extra["zomb1Version"] as String
// 1.2.3 -> 10203
val zomb1VersionCode = zomb1Version.split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
    .let { (it.getOrElse(0) { 0 } * 10000) + (it.getOrElse(1) { 0 } * 100) + it.getOrElse(2) { 0 } }

// ---------------------------------------------------------------------------
// Winlator (submódulo engine/winlator, intocado): Wine + Box64 + servidor X11,
// compilado como parte deste app. Só uma troca de texto no código Java:
// a autoridade do FileProvider, para o Zomb1 conviver com o Winlator instalado.
// ---------------------------------------------------------------------------
val winlatorMain = rootProject.file("engine/winlator/app/src/main")

val winlatorJava = tasks.register<Sync>("winlatorJava") {
    from(winlatorMain.resolve("java"))
    into(layout.buildDirectory.dir("generated/winlatorJava"))
    filesMatching("com/winlator/core/FileUtils.java") {
        filter { line -> line.replace("\"com.winlator.FileProvider\"", "activity.getPackageName()+\".FileProvider\"") }
    }
    // O rootfs traz /data/data/com.winlator gravado nos binários: antes de cada execução do
    // box64, o Zomb1 troca esse caminho pelo do próprio pacote (game/Relocator.kt).
    filesMatching("com/winlator/xenvironment/components/GuestProgramLauncherComponent.java") {
        filter { line ->
            if (line.trim() == "String command = rootDir+\"/usr/local/bin/box64 \"+guestExecutable;")
                "        io.github.ald3b4r4n.zomb1.game.Relocator.ensure(environment.getContext());\n$line"
            else line
        }
    }
    // Toque no HUD do jogo (Unity lê o mouse uma vez por quadro, e o jogo roda a poucos quadros):
    // - no toque direto, o cursor vai ao dedo já ao encostar, antes do clique;
    // - o botão fica pressionado 120 ms em vez de 30, para o quadro seguinte ainda vê-lo;
    // - o toque acompanha a imagem quando ela é esticada (tela cheia do Winlator).
    filesMatching("com/winlator/widget/TouchpadView.java") {
        filter { line ->
            when {
                line.trim() == "private boolean moveCursorToTouchpoint = false;" ->
                    "$line\n    private boolean zomb1Fullscreen = false;"
                line.trim() == "public boolean onTouchEvent(MotionEvent event) {" ->
                    "$line\n        if (zomb1Fullscreen != xServer.getRenderer().isFullscreen()) { zomb1Fullscreen = !zomb1Fullscreen; updateXform(getWidth(), getHeight(), xServer.screenInfo.width, xServer.screenInfo.height); }"
                line.trim() == "fingers[pointerId] = new Finger(event.getX(actionIndex), event.getY(actionIndex));" ->
                    "$line\n                if (moveCursorToTouchpoint && numFingers == 0 && isEnabled()) xServer.injectPointerMove(fingers[pointerId].x, fingers[pointerId].y);"
                line.trim() == "}, 30);" -> line.replace("30", "120")
                else -> line
            }
        }
    }
    doLast {
        val f = destinationDir.resolve("com/winlator/xenvironment/components/GuestProgramLauncherComponent.java")
        if (!f.readText().contains("Relocator.ensure")) throw GradleException("Gancho do Relocator não aplicado em ${f.name}")
        val t = destinationDir.resolve("com/winlator/widget/TouchpadView.java").readText()
        if (!t.contains("zomb1Fullscreen != ") || !t.contains("numFingers == 0 && isEnabled()") || t.contains("}, 30);"))
            throw GradleException("Ajustes de toque não aplicados em TouchpadView.java")
    }
}

// O Winlator usa R.id em switch/case, que exige constantes; no AGP 9 os ids do R não são
// mais finais. Depois do aapt2, os rótulos "case R.x.y:" viram os números finais do R.txt.
val winlatorJavaConst = tasks.register("winlatorJavaConst") {
    dependsOn(winlatorJava, "processReleaseResources")
    val src = layout.buildDirectory.dir("generated/winlatorJava")
    val rTxt = layout.buildDirectory.file("intermediates/runtime_symbol_list/release/processReleaseResources/R.txt")
    val out = layout.buildDirectory.dir("generated/winlatorJavaConst")
    inputs.dir(src)
    inputs.file(rTxt)
    outputs.dir(out)
    doLast {
        val ids = HashMap<String, String>()
        rTxt.get().asFile.forEachLine { line ->
            val p = line.split(' ')
            if (p.size == 4 && p[0] == "int") ids["${p[1]}.${p[2]}"] = p[3]
        }
        val caseRef = Regex("""case\s+R\.(\w+)\.(\w+)\s*:""")
        val root = src.get().asFile
        val dest = out.get().asFile.apply { deleteRecursively(); mkdirs() }
        root.walkTopDown().filter { it.isFile }.forEach { f ->
            val target = File(dest, f.relativeTo(root).path).apply { parentFile.mkdirs() }
            if (f.extension != "java") { f.copyTo(target, true); return@forEach }
            val text = f.readText()
            target.writeText(caseRef.replace(text) { m ->
                val key = "${m.groupValues[1]}.${m.groupValues[2]}"
                val value = ids[key] ?: throw GradleException("R.$key não encontrado no R.txt (${f.name})")
                "case $value /* R.$key */:"
            })
        }
    }
}

// Recursos do Winlator sem o ícone e o nome (o Zomb1 tem os seus em src/main/res).
val winlatorRes = tasks.register<Sync>("winlatorRes") {
    from(winlatorMain.resolve("res")) {
        exclude("**/ic_launcher*", "drawable/icon_notification.png")
    }
    into(layout.buildDirectory.dir("generated/winlatorRes"))
    filesMatching("values*/strings.xml") {
        filter { line -> if (line.contains("name=\"app_name\"")) "" else line }
    }
}

// ---------------------------------------------------------------------------
// Loader e DLL de cheats (Windows x64), compilados com o MSVC do Visual Studio
// Build Tools e empacotados nos assets. Rodam dentro do Wine, no processo do jogo.
// ---------------------------------------------------------------------------
fun findMsvc(): Pair<File, File> {
    val vswhere = File(System.getenv("ProgramFiles(x86)") ?: "C:/Program Files (x86)", "Microsoft Visual Studio/Installer/vswhere.exe")
    if (!vswhere.isFile) throw GradleException("Visual Studio Build Tools (C++ x64) não encontrado: necessário para a DLL de cheats.")
    val out = ByteArrayOutputStream()
    val p = ProcessBuilder(vswhere.path, "-latest", "-products", "*", "-requires", "Microsoft.VisualStudio.Component.VC.Tools.x86.x64", "-property", "installationPath")
        .redirectErrorStream(true).start()
    p.inputStream.copyTo(out)
    p.waitFor()
    val vs = File(out.toString().trim().lines().first())
    val msvc = vs.resolve("VC/Tools/MSVC").listFiles()?.filter { it.isDirectory }?.maxByOrNull { it.name }
        ?: throw GradleException("MSVC não encontrado em $vs")
    val kits = File(System.getenv("ProgramFiles(x86)") ?: "C:/Program Files (x86)", "Windows Kits/10")
    val sdk = kits.resolve("Include").listFiles()?.filter { it.resolve("um/windows.h").isFile }?.maxByOrNull { it.name }
        ?: throw GradleException("Windows SDK não encontrado em $kits")
    return msvc to sdk // sdk = Windows Kits/10/Include/<versão>
}

val cheatsOut = layout.buildDirectory.dir("generated/zomb1Assets")
val buildWindowsCheats = tasks.register("buildWindowsCheats") {
    val src = rootProject.file("cheats")
    inputs.dir(src)
    outputs.dir(cheatsOut)
    doLast {
        val (msvc, sdkInclude) = findMsvc()
        val kits = sdkInclude.parentFile.parentFile
        val v = sdkInclude.name
        val cl = msvc.resolve("bin/Hostx64/x64/cl.exe")
        val out = cheatsOut.get().asFile.resolve("zomb1").apply { deleteRecursively(); mkdirs() }
        val obj = temporaryDir.apply { deleteRecursively(); mkdirs() }
        val env = mapOf(
            "INCLUDE" to listOf(msvc.resolve("include"), kits.resolve("Include/$v/um"), kits.resolve("Include/$v/shared"), kits.resolve("Include/$v/ucrt")).joinToString(";"),
            "LIB" to listOf(msvc.resolve("lib/x64"), kits.resolve("Lib/$v/um/x64")).joinToString(";"),
        )
        fun compile(vararg args: String) {
            val pb = ProcessBuilder(listOf(cl.path, "/nologo", "/O1", "/GS-", "/W3", "/utf-8") + args).directory(obj).redirectErrorStream(true)
            pb.environment().putAll(env)
            val p = pb.start()
            val log = p.inputStream.bufferedReader().readText()
            if (p.waitFor() != 0) throw GradleException("Falha ao compilar ${args.first()}:\n$log")
        }
        compile(src.resolve("loader.c").path, "/Fe:${out.resolve("zomb1.exe").path}",
            "/link", "/NODEFAULTLIB", "/ENTRY:start", "/SUBSYSTEM:WINDOWS", "kernel32.lib")
        compile(src.resolve("cheats.c").path, "/LD", "/Fe:${out.resolve("zomb1_cheats.dll").path}",
            "/link", "/NODEFAULTLIB", "/ENTRY:DllMain", "/DLL", "kernel32.lib", "user32.lib")
        out.listFiles()?.filter { it.extension !in setOf("exe", "dll") }?.forEach { it.delete() }
    }
}

// Assinatura: keystore.properties na raiz (fora do Git) ou variáveis de ambiente.
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.isFile) keystorePropsFile.inputStream().use { load(it) }
}
val envKeystore = System.getenv("ZOMB1_KEYSTORE_PATH")

android {
    // O código do Winlator importa com.winlator.R: o namespace dos recursos é o dele.
    namespace = "com.winlator"
    compileSdk {
        version = release(37)
    }
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "io.github.ald3b4r4n.zomb1"
        minSdk = 26
        // O Wine e o Box64 são executados a partir dos arquivos do app: no Android 10+
        // isso só é permitido para apps com targetSdk 28 (como o próprio Winlator).
        @Suppress("ExpiredTargetSdkVersion")
        targetSdk = 28
        versionCode = zomb1VersionCode
        versionName = zomb1Version
        ndk { abiFilters += listOf("arm64-v8a") }
        externalNativeBuild {
            cmake {
                // O C do Winlator foi escrito para o NDK 24; o clang do NDK 28 é mais rígido.
                cFlags += listOf("-Wno-error=implicit-function-declaration", "-Wno-error=int-conversion", "-Wno-error=incompatible-function-pointer-types")
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = winlatorMain.resolve("cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    androidResources {
        localeFilters += listOf("pt-rBR", "pt", "en")
        // Os assets do Winlator têm nomes que o padrão ignoraria.
        ignoreAssetsPattern = "!.svn:!.git:!.ds_store:!*.scc:!CVS:!thumbs.db:!picasa.ini:!*~"
        noCompress += listOf("tzst", "sf2", "dll", "exe")
    }

    sourceSets {
        getByName("main") {
            java.directories.add(layout.buildDirectory.dir("generated/winlatorJavaConst").get().asFile.path)
            res.directories.add(winlatorRes.get().destinationDir.path)
            assets.directories.add(winlatorMain.resolve("assets").path)
            assets.directories.add(cheatsOut.get().asFile.path)
            jniLibs.directories.add(winlatorMain.resolve("jniLibs").path)
        }
    }

    signingConfigs {
        if (keystorePropsFile.isFile) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        } else if (!envKeystore.isNullOrBlank()) {
            create("release") {
                storeFile = file(envKeystore)
                storePassword = System.getenv("ZOMB1_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ZOMB1_KEY_ALIAS")
                keyPassword = System.getenv("ZOMB1_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            // O código nativo do Winlator chama métodos Java por JNI: nada é removido ou renomeado.
            isMinifyEnabled = false
            isShrinkResources = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        jniLibs { useLegacyPackaging = true }
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

base {
    archivesName.set("Zomb1-$zomb1Version")
}

tasks.matching { it.name.contains("Release") || it.name.contains("Debug") }.configureEach {
    dependsOn(winlatorJava, winlatorRes, buildWindowsCheats)
    if (name.startsWith("compile") && (name.endsWith("Kotlin") || name.endsWith("JavaWithJavac"))) {
        dependsOn(winlatorJavaConst)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.core)
    implementation(libs.kotlinx.coroutines.android)
    // Dependências do Winlator
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.preference)
    implementation(libs.material)
    implementation("${libs.zstd.jni.get()}@aar")
    implementation(libs.xz)
    implementation(libs.commons.compress)
    testImplementation(libs.junit)
}
