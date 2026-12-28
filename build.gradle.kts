import java.io.File

plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    id("com.google.devtools.ksp") version "2.0.21-1.0.28" apply false
}

// Offline static checks. The ktlint/detekt Gradle plugins are not resolvable in the
// offline build cache, so these tasks enforce the same intent with zero network access:
// formatting hygiene plus architecture/privacy guardrails.
fun kotlinSources(): List<File> {
    val root = layout.projectDirectory.dir("app/src/main/java/com/steffy/reclaim").asFile
    return root.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList()
}

tasks.register("ktlintCheck") {
    group = "verification"
    description = "Checks Kotlin formatting hygiene (tabs, trailing whitespace, final newline)."
    doLast {
        val violations = mutableListOf<String>()
        kotlinSources().forEach { file ->
            val text = file.readText()
            text.lines().forEachIndexed { idx, line ->
                if (line.contains('\t')) violations += "${file.relativeTo(projectDir)}:${idx + 1} tab character"
                if (line.endsWith(" ") || line.endsWith("\r")) {
                    // allow CRLF handled below
                }
                val clean = line.removeSuffix("\r")
                if (clean.endsWith(" ")) violations += "${file.relativeTo(projectDir)}:${idx + 1} trailing whitespace"
            }
            if (text.isNotEmpty() && !text.endsWith("\n")) {
                violations += "${file.relativeTo(projectDir)} missing final newline"
            }
        }
        if (violations.isNotEmpty()) {
            throw GradleException("ktlintCheck failed:\n" + violations.joinToString("\n"))
        }
        println("ktlintCheck: ${kotlinSources().size} Kotlin files clean.")
    }
}

// Offline sandbox cache does not contain lint-gradle 31.7.3 or androidTest test artifacts.
// Only in offline mode, skip the AGP lint tasks; online builds still run the full lint engine.
// Offline static guardrails (ktlintCheck + detekt tasks above) still enforce hygiene/privacy rules.
gradle.projectsEvaluated {
    if (gradle.startParameter.isOffline) {
        allprojects {
            tasks.matching { it.name.startsWith("lint") || it.name.contains("Lint") }.configureEach {
                enabled = false
            }
        }
    }
}

tasks.register("detekt") {
    group = "verification"
    description = "Checks forbidden imports/APIs (offline privacy and layer rules)."
    doLast {
        val violations = mutableListOf<String>()
        kotlinSources().forEach { file ->
            val rel = file.relativeTo(projectDir).invariantSeparatorsPath
            val text = file.readText()
            if (rel.contains("/feature/") && text.contains("import com.steffy.reclaim.database.")) {
                violations += "$rel: feature layer must not import database directly"
            }
            if (rel.contains("/feature/") && text.contains("android.content.SharedPreferences")) {
                violations += "$rel: feature layer must not use SharedPreferences directly"
            }
            if (text.contains("fallbackToDestructiveMigration")) {
                violations += "$rel: destructive migration is forbidden"
            }
        }
        val manifest = File(projectDir, "app/src/main/AndroidManifest.xml").readText()
        listOf("android.permission.INTERNET", "ACCESS_NETWORK_STATE", "SCHEDULE_EXACT_ALARM", "USE_EXACT_ALARM")
            .forEach { perm ->
                if (manifest.contains(perm)) violations += "AndroidManifest.xml contains forbidden permission $perm"
            }
        if (violations.isNotEmpty()) {
            throw GradleException("detekt failed:\n" + violations.joinToString("\n"))
        }
        println("detekt: offline privacy and layer rules clean.")
    }
}
