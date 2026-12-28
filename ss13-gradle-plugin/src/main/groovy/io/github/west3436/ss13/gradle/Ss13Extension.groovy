package io.github.west3436.ss13.gradle

import javax.inject.Inject
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.provider.Property
import org.gradle.api.tasks.SourceSet
import org.gradle.api.tasks.SourceSetContainer

/**
 * The {@code ss13} block, which each of the plugins adds to a project:
 *
 * <pre>
 * ss13 {
 *     githubRepo = 'west3436/expedition'                 // POM links, the API baseline's releases
 *     apiPackage = 'io.github.west3436.expedition.api'   // io.github.west3436.ss13.api only
 * }
 * ss13.giveTestKitTo(neoForge.runs.client)               // a dev run that loads GameTests
 * </pre>
 */
abstract class Ss13Extension {
    private final Project project
    /** What {@link #giveTestKitTo} points runs at, made by its first call. */
    private SourceSet devRun

    @Inject
    Ss13Extension(Project project) {
        this.project = project
        testKit.convention(project.provider { project.findProperty('framework_version') }
                .map { "io.github.west3436:ss13-framework-testkit:${it}" })
    }

    /** The project's GitHub repository, as owner/name: the POM's links, and where its releases are. */
    abstract Property<String> getGithubRepo()

    /**
     * The API's package. The API jar holds nothing outside it, and it is the jar's
     * Automatic-Module-Name.
     */
    abstract Property<String> getApiPackage()

    /**
     * The test kit {@link #giveTestKitTo} adds, as any dependency notation. By default the published
     * one at {@code framework_version} in gradle.properties, the SS13 Framework the mod builds with;
     * the framework's own build names its project instead.
     */
    abstract Property<Object> getTestKit()

    /** The project's {@code ss13} block, added if it has none yet. */
    static Ss13Extension of(Project project) {
        def found = project.extensions.findByType(Ss13Extension)
        found ?: project.extensions.create('ss13', Ss13Extension, project)
    }

    /**
     * Gives a ModDevGradle dev run of the main source set, such as {@code neoForge.runs.client}, the
     * test kit, never in a jar or a POM.
     *
     * <p>In a dev environment NeoForge registers GameTests on any server, a dev client's included, so a
     * run whose mods have a gametest source set loads those tests' classes as its world starts. Without
     * the kit, a test with one of its types in a field or a signature then crashes the run with a
     * NoClassDefFoundError. A GameTest server has the kit from its own source set.
     *
     * <p>The run takes the {@code devRun} source set, which has no code: its classpath is main's and the
     * kit. Not ModDevGradle's additionalRuntimeClasspath, which loads a jar in the boot layer, where the
     * kit can't see NeoForge: like the GameTest servers, the run has to find it on its classpath to load
     * it as the GAMELIBRARY it is.
     */
    void giveTestKitTo(Object run) {
        def project = this.project // the closures below can't see a private field
        def sourceSets = project.extensions.getByType(SourceSetContainer)
        def main = sourceSets.getByName(SourceSet.MAIN_SOURCE_SET_NAME)
        def current = run.sourceSet.get()
        if (current != main && current != devRun) {
            throw new GradleException("${project.path}: ss13.giveTestKitTo is for runs of the main source set, but " +
                    "the ${run.name} run is of ${current.name}. Add the test kit to that source set instead.")
        }
        if (devRun == null) {
            devRun = sourceSets.create('devRun')
            devRun.runtimeClasspath += main.runtimeClasspath
            def kit = testKit.orElse(project.provider {
                throw new GradleException("${project.path}: ss13.giveTestKitTo needs framework_version in " +
                        'gradle.properties, or ss13.testKit.')
            })
            project.configurations.getByName(devRun.runtimeOnlyConfigurationName).dependencies
                    .addLater(kit.map { project.dependencies.create(it) })
        }
        run.sourceSet.set(devRun)
    }

    /**
     * The versions a nested copy of a jar at this version accepts: from this one up to the next
     * version that may break it. That is the next minor while it is 0.x, and the next major from 1.0.
     */
    String versionRange(String version) {
        versionRange(version, false)
    }

    /**
     * As {@link #versionRange(String)}. A snapshot's floor is the snapshot itself, since
     * 0.1.0-SNAPSHOT sorts below 0.1.0 and FML would otherwise refuse the copy that is nested.
     */
    String versionRange(String version, boolean snapshot) {
        def m = version =~ /^(\d+)\.(\d+)\.\d+/
        if (!m.find()) {
            throw new GradleException("ss13.versionRange: not a semver version: ${version}")
        }
        int major = m.group(1) as int
        int minor = m.group(2) as int
        def floor = snapshot ? "${version}-SNAPSHOT" : version
        major == 0 ? "[${floor},0.${minor + 1}.0)" : "[${floor},${major + 1}.0)"
    }
}
