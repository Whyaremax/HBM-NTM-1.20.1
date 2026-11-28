import org.gradle.kotlin.dsl.runtimeOnly
import org.gradle.api.tasks.Copy
import org.gradle.api.tasks.Delete
import org.gradle.api.tasks.Exec
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.testing.Test
import org.gradle.language.jvm.tasks.ProcessResources
import org.gradle.jvm.toolchain.JavaLanguageVersion
import java.nio.file.Files
import java.util.zip.GZIPInputStream

plugins {
	id("mod-platform")
	id("net.neoforged.moddev.legacyforge")
}

val withProjectERuntime = providers.gradleProperty("hbm.projecteRuntime").orNull?.toBoolean() == true
val withMekanismRuntime = providers.gradleProperty("hbm.mekanismRuntime").orNull?.toBoolean() == true
val withJeiRuntime = providers.gradleProperty("hbm.jeiRuntime").orNull?.toBoolean() == true
val rbmkPolishOnly = providers.gradleProperty("hbm.rbmkPolishOnly").orNull?.toBoolean() == true
val rbmkCraneOnly = providers.gradleProperty("hbm.rbmkCraneOnly").orNull?.toBoolean() == true
val extendedSiloOnly = providers.gradleProperty("hbm.extendedSiloOnly").orNull?.toBoolean() == true
val leviathanOnly = providers.gradleProperty("hbm.leviathanOnly").orNull?.toBoolean() == true
val taczTestJar = providers.gradleProperty("hbm.taczTestJar").orNull?.let { file(it) }
val taczTestPack = providers.gradleProperty("hbm.taczTestPack").orNull?.let { file(it) }
check(taczTestPack == null || taczTestJar != null) { "A TaCZ gun pack fixture requires hbm.taczTestJar" }
val templateFolderJeiOnly = providers.gradleProperty("hbm.templateFolderJeiOnly").orNull?.toBoolean() == true
check(!templateFolderJeiOnly || withJeiRuntime) { "Template Folder smoke requires -Phbm.jeiRuntime=true" }
val fluidAppearanceOnly = providers.gradleProperty("hbm.fluidAppearanceOnly").orNull?.toBoolean() == true
val turbineRenderOnly = providers.gradleProperty("hbm.turbineRenderOnly").orNull?.toBoolean() == true
val facilityRenderOnly = providers.gradleProperty("hbm.facilityRenderOnly").orNull?.toBoolean() == true
val turbineOculusJar = providers.gradleProperty("hbm.turbineOculusJar").orNull?.let { file(it) }
val turbineShaderPack = providers.gradleProperty("hbm.turbineShaderPack").orNull?.let { file(it) }
check((turbineOculusJar == null && turbineShaderPack == null) ||
	((turbineRenderOnly || facilityRenderOnly) && turbineOculusJar?.isFile == true && turbineShaderPack?.isFile == true)) {
	"Supply both existing Oculus and shader pack files for the turbine shader smoke"
}
check(!turbineRenderOnly || !facilityRenderOnly) { "Select the turbine farm or the mixed facility render smoke, not both" }
val fluidAppearanceTestMods = providers.gradleProperty("hbm.fluidAppearanceTestMods").orNull?.let { file(it) }
val fluidAppearanceJeiJar = providers.gradleProperty("hbm.fluidAppearanceJeiJar").orNull?.let { file(it) }
val fluidAppearanceStellarityJar = providers.gradleProperty("hbm.fluidAppearanceStellarityJar").orNull?.let { file(it) }
check(!fluidAppearanceOnly || withJeiRuntime) { "Fluid appearance smoke requires -Phbm.jeiRuntime=true" }
check(fluidAppearanceTestMods == null || fluidAppearanceOnly) { "Tea mod fixtures are only for fluid appearance smoke" }
check(fluidAppearanceJeiJar == null || fluidAppearanceOnly && fluidAppearanceJeiJar.isFile) { "Select a valid JEI fixture JAR for the fluid smoke" }
check(fluidAppearanceStellarityJar == null || fluidAppearanceOnly && fluidAppearanceStellarityJar.isFile) { "Select a valid Stellarity fixture JAR for the fluid smoke" }
val fusionConversionJeiOnly = providers.gradleProperty("hbm.fusionConversionJeiOnly").orNull?.toBoolean() == true
check(!fusionConversionJeiOnly || withJeiRuntime) { "Fusion conversion JEI-only debug mode requires -Phbm.jeiRuntime=true" }
val plasmaForgeJeiOnly = providers.gradleProperty("hbm.plasmaForgeJeiOnly").orNull?.toBoolean() == true
val plasmaForgeOnly = providers.gradleProperty("hbm.plasmaForgeOnly").orNull?.toBoolean() == true
val darkFusionOnly = providers.gradleProperty("hbm.darkFusionOnly").orNull?.toBoolean() == true
val icfOnly = providers.gradleProperty("hbm.icfOnly").orNull?.toBoolean() == true
val icfJeiOnly = providers.gradleProperty("hbm.icfJeiOnly").orNull?.toBoolean() == true
val ashFacilityOnly = providers.gradleProperty("hbm.ashFacilityOnly").orNull?.toBoolean() == true
val solidifierCompletionOnly = providers.gradleProperty("hbm.solidifierCompletionOnly").orNull?.toBoolean() == true
val crackingTowerOnly = providers.gradleProperty("hbm.crackingTowerOnly").orNull?.toBoolean() == true
val catalyticReformerOnly = providers.gradleProperty("hbm.catalyticReformerOnly").orNull?.toBoolean() == true
val cokerOnly = providers.gradleProperty("hbm.cokerOnly").orNull?.toBoolean() == true
val pressureOilOnly = providers.gradleProperty("hbm.pressureOilOnly").orNull?.toBoolean() == true
val cokeOnly = providers.gradleProperty("hbm.cokeOnly").orNull?.toBoolean() == true
val selectorIntentOnly = providers.gradleProperty("hbm.selectorIntentOnly").orNull?.toBoolean() == true
val combinationFacilityOnly = providers.gradleProperty("hbm.combinationFacilityOnly").orNull?.toBoolean() == true
val electricHeaterOnly = providers.gradleProperty("hbm.electricHeaterOnly").orNull?.toBoolean() == true
val solidFuelHeaterOnly = providers.gradleProperty("hbm.solidFuelHeaterOnly").orNull?.toBoolean() == true
val rbmkCoolerOnly = providers.gradleProperty("hbm.rbmkCoolerOnly").orNull?.toBoolean() == true
val reactorPowerOnly = providers.gradleProperty("hbm.reactorPowerOnly").orNull?.toBoolean() == true
val bombMenusOnly = providers.gradleProperty("hbm.bombMenusOnly").orNull?.toBoolean() == true
val respiratorOnly = providers.gradleProperty("hbm.respiratorOnly").orNull?.toBoolean() == true
val ppeCraftingOnly = providers.gradleProperty("hbm.ppeCraftingOnly").orNull?.toBoolean() == true
val ppeTransplantOnly = providers.gradleProperty("hbm.ppeTransplantOnly").orNull?.toBoolean() == true
val ppeTransplantCaptures = listOf("hbm-fabulous-hat.png", "hbm-scrap-dineutronium.png",
	"hbm-wings-limp.png", "hbm-wings-murky.png", "hbm-modular-jetpack.png")
check(!ppeTransplantOnly || !(respiratorOnly || ppeCraftingOnly || turbineRenderOnly || facilityRenderOnly)) {
	"Run the PPE transplant smoke on its own"
}
check(!ppeCraftingOnly || withJeiRuntime) { "PPE crafting smoke requires -Phbm.jeiRuntime=true" }
check(!icfJeiOnly || withJeiRuntime) { "ICF JEI-only debug requires -Phbm.jeiRuntime=true" }
check(!plasmaForgeJeiOnly || withJeiRuntime) { "Plasma Forge JEI-only debug mode requires -Phbm.jeiRuntime=true" }
check(listOf(rbmkPolishOnly, templateFolderJeiOnly, fluidAppearanceOnly, fusionConversionJeiOnly, plasmaForgeJeiOnly, plasmaForgeOnly, darkFusionOnly, icfOnly, icfJeiOnly, ashFacilityOnly, solidifierCompletionOnly, crackingTowerOnly, catalyticReformerOnly, cokerOnly, pressureOilOnly, cokeOnly, selectorIntentOnly, combinationFacilityOnly, electricHeaterOnly, solidFuelHeaterOnly, rbmkCoolerOnly, reactorPowerOnly, bombMenusOnly, respiratorOnly, ppeCraftingOnly).count { it } <= 1) { "Select only one focused client debug mode" }
val withFirstAidRuntime = providers.gradleProperty("hbm.firstAidRuntime").orNull?.toBoolean() == true
val tinkersTestMods = providers.gradleProperty("hbm.tinkersTestMods").orNull?.let { file(it) }
val withDevClientMods = providers.gradleProperty("hbm.devClientMods").orNull?.toBoolean() == true
// Optional local, version-matched Ad Astra test fixture. Do not redistribute
// another mod's JAR or load an entire user modpack into the smoke-test server.
val adAstraTestMods = providers.gradleProperty("hbm.adAstraTestMods").orNull?.let { file(it) }
val withVenusTagFix = providers.gradleProperty("hbm.venusTagFix").orNull?.toBoolean() != false
val gameTestProfile = (when {
	withProjectERuntime && withMekanismRuntime -> "projecte-mekanism"
	withProjectERuntime -> "projecte"
	withMekanismRuntime -> "mekanism"
	else -> "clean"
}) + (if (adAstraTestMods != null) {
	if (withVenusTagFix) "-ad-astra" else "-ad-astra-unpatched"
} else "") + (if (withFirstAidRuntime) "-firstaid" else "") + (if (tinkersTestMods != null) "-tinkers" else "") + (if (taczTestJar != null) "-tacz" else "")
val gameTestLabel = providers.gradleProperty("hbm.gameTestLabel").orNull
require(gameTestLabel == null || gameTestLabel.matches(Regex("[a-z0-9]+(-[a-z0-9]+)*"))) {
	"hbm.gameTestLabel must be a lowercase, hyphen-separated directory label"
}
val gameTestDirectory = rootProject.file("run-gametest-$gameTestProfile" + (gameTestLabel?.let { "-$it" } ?: ""))
val prepareTaczPack by tasks.registering(Copy::class) {
	onlyIf { taczTestPack != null }
	from(taczTestPack)
	into(gameTestDirectory.resolve("tacz"))
}

if (adAstraTestMods != null) {
	repositories.flatDir {
		dirs(adAstraTestMods)
		content { includeGroup("hbm.compat.fixture") }
	}
}

if (tinkersTestMods != null) {
	repositories.flatDir {
		dirs(tinkersTestMods)
		content { includeGroup("hbm.tinkers.fixture") }
	}
}

val prepareGameTestStructures by tasks.registering(Copy::class) {
	from(rootProject.file("src/gametest/resources/gameteststructures"))
	into(gameTestDirectory.resolve("gameteststructures"))
}

val packageAdAstraMekanismTagFix by tasks.registering(Zip::class) {
	group = "distribution"
	description = "Packages the optional Ad Astra/Mekanism Venus sandstone tag repair"
	from(rootProject.file("compat/datapacks/ad_astra_mekanism_tag_fix"))
	archiveFileName.set("ad_astra_mekanism_tag_fix-1.20.1.zip")
	destinationDirectory.set(rootProject.layout.buildDirectory.dir("compat"))
}

val prepareAdAstraTagFix by tasks.registering(Copy::class) {
	onlyIf { adAstraTestMods != null && withVenusTagFix }
	dependsOn(packageAdAstraMekanismTagFix)
	from(packageAdAstraMekanismTagFix)
	into(gameTestDirectory.resolve("world/datapacks"))
}

val gameTestLog = gameTestDirectory.resolve("logs/latest.log")
val clientSmokeDirectory = rootProject.file(when {
	extendedSiloOnly -> "run-client-smoke-extended-silo"
	rbmkCraneOnly -> "run-client-smoke-rbmk-crane"
	leviathanOnly -> "run-client-smoke-leviathan"
	ppeTransplantOnly -> "run-client-smoke-ppe-transplant"
	darkFusionOnly -> "run-client-smoke-dark-fusion"
	respiratorOnly -> "run-client-smoke-respirator"
	ppeCraftingOnly -> "run-client-smoke-ppe-crafting"
	rbmkPolishOnly -> "run-client-smoke-rbmk-polish"
	templateFolderJeiOnly -> "run-client-smoke-template-folder"
	fluidAppearanceOnly -> "run-client-smoke-fluid-appearance"
	turbineRenderOnly && withMekanismRuntime -> if (turbineShaderPack == null) "run-client-smoke-turbine-pipe" else "run-client-smoke-turbine-pipe-shader"
	turbineRenderOnly -> if (turbineShaderPack == null) "run-client-smoke-turbines" else "run-client-smoke-turbines-shader"
	facilityRenderOnly -> if (turbineShaderPack == null) "run-client-smoke-facility-meshes" else "run-client-smoke-facility-meshes-shader"
	else -> "run-client-smoke"
})
val clientSmokeLog = clientSmokeDirectory.resolve("logs/latest.log")
// Explicit read-only revalidation of an already completed run, e.g. after a
// verifier-only correction. Never silently disable screenshot freshness when
// runClientSmoke is excluded. A real run always establishes its own timestamp.
val retainedClientSmokeSince = providers.gradleProperty("hbm.clientSmokeEvidenceSince").orNull?.toLong()?.also {
	check(it > 0L && it <= System.currentTimeMillis()) { "Saved client evidence needs a valid original run timestamp in milliseconds" }
}
var clientSmokeRunStartedAt = retainedClientSmokeSince ?: Long.MAX_VALUE
val clientSmokeScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-client-smoke-gallery.png")
val clientSmokeBombGuiScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-client-smoke-bomb-gui.png")
val clientSmokeTsarGuiScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-client-smoke-tsar-gui.png")
val clientSmokeSoyuzGuiScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-client-smoke-soyuz-gui.png")
val clientSmokeNuclearFlashScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-client-smoke-nuclear-flash.png")
val reactorChemicalSmokeScreenshots = listOf(
	"hbm-zirnox-cold-gui.png", "hbm-zirnox-running-gui.png", "hbm-zirnox-turbine-gui.png", "hbm-zirnox-power-world.png",
	"hbm-rbmk-heater-gui.png", "hbm-rbmk-heater-paused.png", "hbm-rbmk-heater-world.png",
	"hbm-rbmk-cooler-gui.png", "hbm-rbmk-cooler-blocked.png",
	"hbm-rbmk-auto-control.png", "hbm-chemical-plant-gui.png", "hbm-chemical-plant-selector.png",
	"hbm-chemical-factory-gui.png", "hbm-chemical-factory.png",
	"hbm-pwr-gui.png", "hbm-heatex-gui.png", "hbm-industrial-boiler-gui.png", "hbm-pwr-facility.png", "hbm-gas-centrifuge-gui.png",
	"hbm-purex-gui.png", "hbm-purex-selector.png", "hbm-purex-world.png",
	"hbm-fraction-tower-gui.png", "hbm-fraction-tower-selector.png", "hbm-fraction-tower-world.png",
	"hbm-fel-gui.png", "hbm-silex-gui.png", "hbm-silex-fel-world.png", "hbm-silex-persisted.png",
	"hbm-intake-inventory.png", "hbm-intake-world.png",
	"hbm-storage-drum-gui.png", "hbm-storage-drum-world.png",
	"hbm-small-turbine-gui.png", "hbm-regular-turbine-gui.png", "hbm-steam-facility-world.png", "hbm-steam-facility-hud.png",
	"hbm-large-turbine-gui.png", "hbm-large-turbine-world.png", "hbm-solar-large-world.png", "hbm-solar-large-hud.png",
	"hbm-watz-preview.png", "hbm-watz-pellets.png", "hbm-watz-bottom-gui.png", "hbm-watz-top-gui.png", "hbm-watz-world.png",
	"hbm-rotary-gui.png", "hbm-rotary-world.png",
	"hbm-ore-slopper-gui.png", "hbm-ore-slopper-world.png", "hbm-ore-slopper-outputs.png",
	"hbm-compressor-gui.png", "hbm-compressor-world.png", "hbm-compressor-pressure.png",
	"hbm-fusion-preview.png", "hbm-fusion-selector.png", "hbm-fusion-klystron-gui.png", "hbm-fusion-torus-gui.png", "hbm-fusion-world.png", "hbm-fusion-hud.png",
	"hbm-fusion-mhdt-world.png", "hbm-fusion-mhdt-hud.png", "hbm-fusion-breeder-gui.png", "hbm-fusion-breeder-world.png",
	"hbm-plasma-forge-selector.png", "hbm-plasma-forge-gui.png", "hbm-plasma-forge-world.png", "hbm-solderer-quantum-gui.png",
	"hbm-icf-preview.png", "hbm-icf-press-gui.png", "hbm-icf-world.png", "hbm-icf-gui.png", "hbm-icf-laser-hud.png",
	"hbm-pyrooven-world.png", "hbm-pyrooven-gui.png", "hbm-mixer-gui.png",
	"hbm-industrial-chimney-world.png", "hbm-ashpit-gui.png", "hbm-ashpit-drawer.png",
	"hbm-solidifier-world.png", "hbm-solidifier-gui.png",
	"hbm-solidifier-restored-gui.png", "hbm-solidifier-tar-mixer.png",
	"hbm-solidifier-normal-furnace.png", "hbm-solidifier-balefire-furnace.png", "hbm-solidifier-restored-world.png",
	"hbm-catalytic-cracker-selector.png", "hbm-catalytic-cracker-gui.png", "hbm-catalytic-cracker-tar.png",
	"hbm-catalytic-cracker-world.png", "hbm-catalytic-cracker-hud.png",
	"hbm-catalytic-reformer-selector.png", "hbm-catalytic-reformer-gui.png", "hbm-catalytic-reformer-containers.png",
	"hbm-catalytic-reformer-world.png", "hbm-catalytic-reformer-hud.png",
	"hbm-coker-selector.png", "hbm-coker-world.png", "hbm-coker-gui.png", "hbm-coker-output.png",
	"hbm-coker-reformer.png", "hbm-coker-hud.png",
	"hbm-hydrotreater-selector.png", "hbm-hydrotreater-gui.png", "hbm-hydrotreater-output.png",
	"hbm-hydrotreater-world.png", "hbm-hydrotreater-hud.png",
	"hbm-vacuum-distill-selector.png", "hbm-vacuum-distill-gui.png", "hbm-vacuum-distill-output.png",
	"hbm-vacuum-distill-world.png", "hbm-vacuum-distill-hud.png", "hbm-oil-processing-fraction.png",
	"hbm-coke-0-gui.png", "hbm-coke-1-gui.png", "hbm-coke-2-gui.png", "hbm-coke-3-gui.png",
	"hbm-coke-coal-output.png", "hbm-coke-lignite-output.png", "hbm-coke-world.png",
	"hbm-coke-coker-selector.png", "hbm-coke-coker-output.png"
).map { clientSmokeDirectory.resolve("screenshots/$it") }
val chemicalJeiSmokeScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-chemical-plant-jei.png")
val purexJeiSmokeScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-purex-jei.png")
val fractionJeiSmokeScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-fraction-tower-jei.png")
val silexJeiSmokeScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-silex-jei.png")
val fuelCycleJeiSmokeScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-rbmk-fuel-cycle-jei.png")
val storageDrumJeiSmokeScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-storage-drum-jei.png")
val steamFacilityJeiSmokeScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-steam-facility-jei.png")
val solarLargeJeiSmokeScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-solar-large-jei.png")
val watzJeiSmokeScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-watz-jei.png")
val rotaryJeiSmokeScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-rotary-jei.png")
val rotaryCastingJeiSmokeScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-rotary-casting-jei.png")
val oreSlopperJeiSmokeScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-ore-slopper-jei.png")
val bedrockSmeltingJeiSmokeScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-bedrock-fragment-smelting-jei.png")
val compressorJeiSmokeScreenshots = listOf("hbm-compressor-jei.png", "hbm-compressor-cooling-jei.png").map { clientSmokeDirectory.resolve("screenshots/$it") }
val fusionJeiSmokeScreenshots = listOf("hbm-fusion-jei.png", "hbm-fusion-boiler-jei.png", "hbm-fusion-bscco-jei.png", "hbm-fusion-calcium-jei.png").map { clientSmokeDirectory.resolve("screenshots/$it") }
val fusionConversionJeiSmokeScreenshots = listOf("hbm-fusion-mhdt-jei.png", "hbm-fusion-breeder-jei.png", "hbm-fusion-breeder-solid-jei.png").map { clientSmokeDirectory.resolve("screenshots/$it") }
val plasmaForgeJeiSmokeScreenshots = listOf("hbm-plasma-forge-jei.png", "hbm-plasma-forge-fluid-jei.png", "hbm-solderer-quantum-jei.png").map { clientSmokeDirectory.resolve("screenshots/$it") }
val icfJeiSmokeScreenshots = listOf("hbm-icf-press-jei.png", "hbm-icf-reactor-jei.png", "hbm-pyrooven-jei.png", "hbm-mixer-fullerene-jei.png").map { clientSmokeDirectory.resolve("screenshots/$it") }
val solidifierCompletionJeiSmokeScreenshots = listOf("mercury", "slop", "oil", "crackoil", "woodoil", "lubricant", "kerosene", "balefire").map { clientSmokeDirectory.resolve("screenshots/hbm-solidifier-$it-jei.png") }
val crackerJeiSmokeScreenshots = listOf(0,11).map { clientSmokeDirectory.resolve("screenshots/hbm-catalytic-cracker-$it-jei.png") }
val reformerJeiSmokeScreenshots = listOf(0,8).map { clientSmokeDirectory.resolve("screenshots/hbm-catalytic-reformer-$it-jei.png") }
val cokerJeiSmokeScreenshots = listOf(0,32).map { clientSmokeDirectory.resolve("screenshots/hbm-coker-$it-jei.png") }
val cokerMixerJeiSmokeScreenshots = listOf("egg","fish","sunflower").map { clientSmokeDirectory.resolve("screenshots/hbm-coker-mixer-$it-jei.png") }
val oilProcessingJeiSmokeScreenshots = (0..7).map { clientSmokeDirectory.resolve("screenshots/hbm-oil-processing-$it-jei.png") }
val oilMixerJeiSmokeScreenshots = listOf("diesel","cracked-diesel","lye").map { clientSmokeDirectory.resolve("screenshots/hbm-oil-mixer-$it-jei.png") }
val cokeJeiSmokeScreenshots = (0..3).map { clientSmokeDirectory.resolve("screenshots/hbm-coke-$it-jei.png") }
val selectorIntentSmokeScreenshots = listOf("chemical", "advanced_assembler", "factory").map { clientSmokeDirectory.resolve("screenshots/hbm-selector-intent-$it.png") }
val combinationSourceJeiScreenshots = (0..52).map { clientSmokeDirectory.resolve("screenshots/hbm-combination-source-$it-jei.png") }
val combinationFacilityScreenshots = listOf("gui", "active", "container", "tar", "sodium", "idle").map { clientSmokeDirectory.resolve("screenshots/hbm-combination-facility-$it.png") }
val electricHeaterScreenshots = (listOf("active-hud", "idle-hud", "off-hud", "legacy-hud") + if (withJeiRuntime) listOf("anvil-jei") else emptyList()).map { clientSmokeDirectory.resolve("screenshots/hbm-electric-heater-$it.png") }
val solidHeaterScreenshots = listOf("firebox", "oven").flatMap { variant -> listOf("gui", "world", "ash", "legacy").map { clientSmokeDirectory.resolve("screenshots/hbm-solid-heater-$variant-$it.png") } }
val solidHeaterProfileScreenshots = listOf("before-gui", "overcap-gui").map { clientSmokeDirectory.resolve("screenshots/hbm-solid-heater-profile-$it.png") }
val solidHeaterProfileJeiScreenshots = (0..5).map { clientSmokeDirectory.resolve("screenshots/hbm-solid-heater-profile-$it-jei.png") }
val solidHeaterJeiScreenshots = (0..35).map { clientSmokeDirectory.resolve("screenshots/hbm-solid-heater-fuel-$it-jei.png") }
val dfcRestartOnly = providers.gradleProperty("hbm.dfcRestartOnly").orNull?.toBoolean() == true
val restartSmokeDirectory = rootProject.file(if (dfcRestartOnly) "run-restart-smoke-dfc" else "run-restart-smoke")
val restartSmokeLog = restartSmokeDirectory.resolve("logs/latest.log")
val releaseJarSmokeDirectory = rootProject.file("run-release-jar-smoke")
val releaseJarSmokeLog = releaseJarSmokeDirectory.resolve("logs/latest.log")
val forgeServerInstaller by configurations.creating {
	isCanBeConsumed = false
	isCanBeResolved = true
}
val releaseJarSmokeJava = javaToolchains.launcherFor {
	languageVersion.set(JavaLanguageVersion.of(17))
}

val prepareRestartSmokeDirectory by tasks.registering(Sync::class) {
	from(rootProject.file("src/restartsmoke/resources"))
	into(restartSmokeDirectory)
	// Both server phases deliberately mutate the destination. Gradle cannot
	// infer that external Java process output, so never reuse a previous run's
	// world when phase one is requested again after a failed smoke test.
	outputs.upToDateWhen { false }
}

val prepareClientSmokeWorld by tasks.registering(Sync::class) {
	dependsOn(if (extendedSiloOnly || rbmkPolishOnly || rbmkCraneOnly || leviathanOnly || darkFusionOnly || respiratorOnly || ppeCraftingOnly || ppeTransplantOnly || turbineRenderOnly || facilityRenderOnly) "runGameTestServer" else "verifyGameTestServer")
	// Minecraft mutates this destination after Sync finishes. Each client run
	// must begin from the verified server snapshot, never a failed prior scene.
	outputs.upToDateWhen { false }
	doFirst {
		if (darkFusionOnly) {
			val log = gameTestLog.readText()
			check("Running test batch 'dark_fusion_" in log && Regex("All \\d+ required tests passed").containsMatchIn(log)) {
				"Focused DFC GameTests did not create a verified client snapshot: $gameTestLog"
			}
		}
		if (leviathanOnly) {
			val log = gameTestLog.readText()
			check("Running test batch 'chungus_steam_safety:" in log && Regex("All \\d+ required tests passed").containsMatchIn(log)) {
				"Run the hbm_m_extended GameTests for the Leviathan client fixture: $gameTestLog"
			}
		}
		if (rbmkCraneOnly) {
			val log = gameTestLog.readText()
			check("Running test batch 'rbmk_crane:" in log && Regex("All \\d+ required tests passed").containsMatchIn(log)) {
				"Run the hbm_m_extended GameTests for the crane client fixture: $gameTestLog"
			}
		}
		if (extendedSiloOnly) {
			val log = gameTestLog.readText()
			check("Running test batch 'extended_silo:" in log && Regex("All \\d+ required tests passed").containsMatchIn(log)) {
				"Run the hbm_m_extended GameTests for the silo client fixture: $gameTestLog"
			}
		}
	}
	from(gameTestDirectory.resolve("world"))
	into(clientSmokeDirectory.resolve("saves/world"))
}

val verifyGeneratedResources by tasks.registering(Exec::class) {
	group = "verification"
	description = "Runs datagen and validates its complete resource output"
	dependsOn("runData")
	workingDir(rootProject.projectDir)
	commandLine(
		"python3",
		rootProject.file("tools/validate_generated_resources.py").absolutePath,
		"--root",
		rootProject.file("src/generated/resources").absolutePath
	)
}

val verifyParityLedger by tasks.registering(Exec::class) {
	group = "verification"
	description = "Validates the checked-in legacy parity ledger and reviewed overrides"
	workingDir(rootProject.projectDir)
	commandLine("python3", rootProject.file("tools/validate_parity_ledger.py").absolutePath)
}

val verifyReleaseJar by tasks.registering(Exec::class) {
	group = "verification"
	description = "Builds and validates the exact reobfuscated Forge release JAR"
	dependsOn("reobfJar")
	workingDir(rootProject.projectDir)
	commandLine(
		"python3",
		rootProject.file("tools/validate_release_jar.py").absolutePath,
		"--directory",
		layout.buildDirectory.dir("libs").get().asFile.absolutePath
	)
}

val cleanReleaseJarSmoke by tasks.registering(Delete::class) {
	delete(releaseJarSmokeDirectory)
}

val installReleaseJarSmokeServer by tasks.registering(Exec::class) {
	group = "verification"
	description = "Installs a disposable production Forge 47.4.20 server"
	dependsOn(cleanReleaseJarSmoke)
	doFirst {
		releaseJarSmokeDirectory.mkdirs()
		commandLine(
			releaseJarSmokeJava.get().executablePath.asFile.absolutePath,
			"-jar",
			forgeServerInstaller.singleFile.absolutePath,
			"--installServer",
			releaseJarSmokeDirectory.absolutePath
		)
	}
}

val prepareReleaseJarSmoke by tasks.registering(Copy::class) {
	dependsOn(installReleaseJarSmokeServer, verifyReleaseJar)
	from(rootProject.file("src/restartsmoke/resources"))
	from(layout.buildDirectory.dir("libs")) {
		include("*.jar")
		exclude("*-sources.jar", "*-javadoc.jar", "*-dev-shadow.jar")
		into("mods")
	}
	into(releaseJarSmokeDirectory)
}

val runReleaseJarSmoke by tasks.registering(Exec::class) {
	group = "verification"
	description = "Boots the exact reobfuscated HBM JAR in a production Forge server"
	dependsOn(prepareReleaseJarSmoke)
	workingDir(releaseJarSmokeDirectory)
	doFirst {
		releaseJarSmokeLog.delete()
		val forgeVersion = "${prop("deps.minecraft")}-${prop("deps.forge")}"
		val unixArgs = releaseJarSmokeDirectory.resolve(
			"libraries/net/minecraftforge/forge/$forgeVersion/unix_args.txt"
		)
		check(unixArgs.isFile) {
			"Forge server installer did not create ${unixArgs.absolutePath}"
		}
		commandLine(
			releaseJarSmokeJava.get().executablePath.asFile.absolutePath,
			"-Xmx4G",
			"-Xms1G",
			"-Dhbm_m.restartSmokePhase=prepare",
			"-Dhbm_m.disableNetwork=true",
			"@${unixArgs.absolutePath}",
			"nogui"
		)
	}
}

val verifyReleaseJarRuntime by tasks.registering {
	group = "verification"
	description = "Verifies the shipped JAR boots and executes HBM code on Forge 47.4.20"
	dependsOn(runReleaseJarSmoke)
	doLast {
		check(releaseJarSmokeLog.isFile) {
			"Release-JAR server did not create ${releaseJarSmokeLog.absolutePath}"
		}
		val logText = releaseJarSmokeLog.readText()
		check(logText.contains("Forge mod loading, version ${prop("deps.forge")}, for MC ${prop("deps.minecraft")}")) {
			"Release-JAR server did not run the requested Minecraft/Forge version"
		}
		check(logText.contains("HBM_RESTART_SMOKE_PHASE1_READY")) {
			"The packaged mod did not execute its bomb, missile, orbital, Soyuz, and explosion persistence harness"
		}
		check(logText.contains("HBM_RELEASE_LINKAGE_READY")) {
			"The packaged mod did not execute its late-bound mob-mixin and shutdown class links"
		}
		check(!logText.contains("Mod Loading has failed", ignoreCase = true)) {
			"Forge rejected the packaged mod during release-JAR smoke testing"
		}
		check(!logText.contains("Minecraft server has crashed", ignoreCase = true)) {
			"The production Forge server crashed during release-JAR smoke testing"
		}
		check(!Regex("(?:NoClassDefFoundError|ClassNotFoundException): com[./]hbm_m").containsMatchIn(logText)) {
			"The production Forge server could not link an internal HBM class"
		}

		val sourceJars = layout.buildDirectory.dir("libs").get().asFile.listFiles()
			.orEmpty()
			.filter { file ->
				file.extension == "jar" && listOf("sources", "javadoc", "dev-shadow").none(file.name::contains)
			}
		val installedJars = releaseJarSmokeDirectory.resolve("mods").listFiles()
			.orEmpty()
			.filter { it.extension == "jar" }
		check(sourceJars.size == 1 && installedJars.size == 1) {
			"Expected one release JAR and one installed mod JAR; found ${sourceJars.map { it.name }} and ${installedJars.map { it.name }}"
		}
		check(sourceJars.single().readBytes().contentEquals(installedJars.single().readBytes())) {
			"The server did not boot a byte-identical copy of the validated release JAR"
		}
	}
}

tasks.register("verifyModernization") {
	group = "verification"
	description = "Runs the permanent headless Forge 1.20.1 modernization quality gate"
	dependsOn(
		"test",
		verifyGeneratedResources,
		verifyParityLedger,
		"verifyGameTestServer",
		verifyReleaseJar,
		verifyReleaseJarRuntime
	)
}

val verifyLegacyObjModels by tasks.registering(Exec::class) {
	group = "verification"
	description = "Rejects mixed absent OBJ indices that Forge cannot bake"
	workingDir(rootProject.projectDir)
	commandLine("python3", rootProject.file("tools/normalize_missing_obj_uv.py").absolutePath, "--check")
}
val verifyPythonContracts by tasks.registering(Exec::class) {
	group = "verification"
	workingDir(rootProject.projectDir)
	commandLine("python3", "-m", "unittest", "discover", "-s", "tools", "-p", "test_*.py")
}
tasks.named("verifyModernization") { dependsOn(verifyLegacyObjModels, verifyPythonContracts) }

val syncGeneratedResourcesToBuild by tasks.registering(Copy::class) {
	dependsOn(verifyGeneratedResources, "processResources")
	val generated = rootProject.file("src/generated/resources")
	val authored = rootProject.file("src/main/resources")
	from(rootProject.file("src/generated/resources"))
	// processResources can run before datagen deletes a retired flat item
	// model. Reapply the authored model in this same build when the generated
	// counterpart no longer exists. Leave generated models authoritative.
	from(authored) {
		include("assets/**/models/**/*.json")
		eachFile { if (generated.resolve(path).isFile) exclude() }
	}
	into(layout.buildDirectory.dir("resources/main"))
	// processResources also writes this destination. A cached Copy result must
	// never leave an older raw recipe/tag behind after that writer runs again.
	outputs.upToDateWhen { false }
	doLast {
		val target = layout.buildDirectory.dir("resources/main").get().asFile
		// Copy overlays replacements but cannot remove a recipe datagen retired
		// after processResources scanned its inputs. Only prune HBM recipes in
		// Gradle's output, and only when neither source pack still owns them.
		target.resolve("data/hbm_m/recipes").walkTopDown()
			.onEnter { !Files.isSymbolicLink(it.toPath()) }
			.filter { it.isFile && it.extension == "json" }.forEach { recipe ->
			val relative = recipe.relativeTo(target)
			if (!generated.resolve(relative).isFile && !authored.resolve(relative).isFile) {
				check(recipe.delete()) { "Unable to remove retired build recipe: $relative" }
			}
		}
		generated.walkTopDown().filter { it.isFile }.forEach { source ->
			val copied = target.resolve(source.relativeTo(generated))
			check(copied.isFile && source.readBytes().contentEquals(copied.readBytes())) {
				"Runtime resource differs from generated authority: ${source.relativeTo(generated)}"
			}
		}
	}
}

tasks.named<ProcessResources>("processResources") {
	from(rootProject.files("ATTRIBUTION.md", "LICENSE", "LICENSE.LESSER")) { into("META-INF") }
	// The generated pack deliberately replaces legacy raw placeholders at the
	// same path. Exclude the raw duplicate before EXCLUDE chooses its first file,
	// including ordinary client runs that do not execute the datagen overlay.
	eachFile {
		val authority = rootProject.file("src/generated/resources").resolve(path)
		if (!isDirectory && authority.isFile && file.canonicalFile != authority.canonicalFile) exclude()
	}
}

platform {
	loader = "forge"
	dependencies {
		required("minecraft") {
			forgeVersionRange = "[${prop("deps.minecraft")}]"
		}
		required("forge") {
			// Keep publication metadata aligned with the range embedded in mods.toml.
			forgeVersionRange = prop("deps.forge_dependency_range")
		}
		optional("architectury") {
			slug("architectury-api")
			forgeVersionRange = "[${prop("deps.architectury")},)"
		}
		optional("projecte") {
			forgeVersionRange = "[1.0.1,)"
		}
		optional("mekanism") {
			forgeVersionRange = "[10.4.16,)"
		}
	}
}

legacyForge {
	version = "${property("deps.minecraft")}-${property("deps.forge")}"
	// ModDevGradle only wires Minecraft/Forge into main by default. Unit tests
	// exercise capability adapters directly, so give the test source set the
	// same remapped modding dependencies as production code.
	addModdingDependenciesTo(sourceSets["test"])
	if (hasProperty("deps.parchment")) parchment {
		val parchmentProp = property("deps.parchment") as String
		val parts = parchmentProp.split(":")
		mappingsVersion = parts[1]
		minecraftVersion = parts[0]
	}
	validateAccessTransformers = true
	accessTransformers.from(rootProject.file("src/main/resources/aw/${stonecutter.current.version}.cfg"))

	runs {
		register("client") {
			client()
			gameDirectory = file("run/")
			ideName = "Forge Client (${stonecutter.active?.version})"
			programArgument("--username=Dev")
			jvmArguments.addAll("-Xmx4G", "-Xms2G", "-Dfile.encoding=UTF-8", "-Dconsole.encoding=UTF-8")
		}
		register("clientSmoke") {
			client()
			gameDirectory = clientSmokeDirectory
			ideName = "Forge Client Smoke (${stonecutter.active?.version})"
			programArgument("--username=HBMSmoke")
			programArgument("--quickPlaySingleplayer")
			programArgument("world")
			programArgument("--width=854")
			programArgument("--height=480")
			systemProperty("hbm_m.clientSmoke", "true")
			if (rbmkPolishOnly) systemProperty("hbm_m.rbmkPolishOnly", "true")
			if (rbmkCraneOnly) systemProperty("hbm_m.rbmkCraneOnly", "true")
			if (extendedSiloOnly) systemProperty("hbm_m.extendedSiloOnly", "true")
			if (leviathanOnly) systemProperty("hbm_m.leviathanOnly", "true")
			if (templateFolderJeiOnly) systemProperty("hbm_m.templateFolderJeiOnly", "true")
			if (fluidAppearanceOnly) systemProperty("hbm_m.fluidAppearanceOnly", "true")
			if (turbineRenderOnly) systemProperty("hbm_m.turbineRenderOnly", "true")
			if (facilityRenderOnly) systemProperty("hbm_m.facilityRenderOnly", "true")
			if (turbineShaderPack != null) systemProperty("hbm_m.expectTurbineShader", "true")
			if (fluidAppearanceTestMods != null) systemProperty("hbm_m.expectTeaFluids", "true")
			if (fluidAppearanceStellarityJar != null) systemProperty("hbm_m.expectStellarityShader", "true")
			if(fusionConversionJeiOnly) systemProperty("hbm_m.fusionConversionJeiOnly", "true")
			if(plasmaForgeJeiOnly) systemProperty("hbm_m.plasmaForgeJeiOnly", "true")
			if(plasmaForgeOnly) systemProperty("hbm_m.plasmaForgeOnly", "true")
			if (darkFusionOnly) systemProperty("hbm_m.darkFusionOnly", "true")
			if(icfOnly) systemProperty("hbm_m.icfOnly", "true")
			if(ashFacilityOnly) systemProperty("hbm_m.ashFacilityOnly", "true")
			if(solidifierCompletionOnly) systemProperty("hbm_m.solidifierCompletionOnly", "true")
			if(crackingTowerOnly) systemProperty("hbm_m.crackingTowerOnly", "true")
			if(catalyticReformerOnly) systemProperty("hbm_m.catalyticReformerOnly", "true")
			if(cokerOnly) systemProperty("hbm_m.cokerOnly", "true")
			if(pressureOilOnly) systemProperty("hbm_m.pressureOilOnly", "true")
			if(cokeOnly) systemProperty("hbm_m.cokeOnly", "true")
			if(selectorIntentOnly) systemProperty("hbm_m.selectorIntentOnly", "true")
			if(combinationFacilityOnly) systemProperty("hbm_m.combinationFacilityOnly", "true")
			if(electricHeaterOnly) systemProperty("hbm_m.electricHeaterOnly", "true")
			if(solidFuelHeaterOnly) systemProperty("hbm_m.solidFuelHeaterOnly", "true")
			if(rbmkCoolerOnly) systemProperty("hbm_m.rbmkCoolerOnly", "true")
			if(reactorPowerOnly) systemProperty("hbm_m.reactorPowerOnly", "true")
			if(bombMenusOnly) systemProperty("hbm_m.bombMenusOnly", "true")
			if (respiratorOnly) systemProperty("hbm_m.respiratorOnly", "true")
			if (ppeCraftingOnly) systemProperty("hbm_m.ppeCraftingOnly", "true")
			if (ppeTransplantOnly) systemProperty("hbm_m.ppeTransplantOnly", "true")
			if(icfJeiOnly) systemProperty("hbm_m.icfJeiOnly", "true")
			systemProperty("hbm_m.disableNetwork", "true")
			if (withJeiRuntime) systemProperty("hbm_m.expectJei", "true")
			jvmArguments.addAll("-Xmx4G", "-Xms1G", "-Dfile.encoding=UTF-8", "-Dconsole.encoding=UTF-8")
			taskBefore(prepareClientSmokeWorld)
		}
		register("server") {
			server()
			gameDirectory = file("run/")
			ideName = "Forge Server (${stonecutter.active?.version})"
			programArgument("--nogui")
			jvmArguments.addAll("-Xmx4G", "-Xms2G")
		}
		register("restartSmokePhase1") {
			server()
			gameDirectory = restartSmokeDirectory
			ideName = "Forge Restart Smoke Prepare (${stonecutter.active?.version})"
			programArgument("--nogui")
			systemProperty("hbm_m.restartSmokePhase", "prepare")
			if (dfcRestartOnly) systemProperty("hbm_m.dfcRestartOnly", "true")
			systemProperty("hbm_m.disableNetwork", "true")
			jvmArguments.addAll("-Xmx4G", "-Xms1G")
			taskBefore(prepareRestartSmokeDirectory)
		}
		register("restartSmokePhase2") {
			server()
			gameDirectory = restartSmokeDirectory
			ideName = "Forge Restart Smoke Verify (${stonecutter.active?.version})"
			programArgument("--nogui")
			systemProperty("hbm_m.restartSmokePhase", "verify")
			if (dfcRestartOnly) systemProperty("hbm_m.dfcRestartOnly", "true")
			systemProperty("hbm_m.disableNetwork", "true")
			jvmArguments.addAll("-Xmx4G", "-Xms1G")
		}
		register("gameTestServer") {
			type.set("gameTestServer")
			gameDirectory = gameTestDirectory
			ideName = "Forge Game Tests (${stonecutter.active?.version})"
			systemProperty("forge.enabledGameTestNamespaces",
				providers.gradleProperty("hbm.gameTestNamespaces").orElse(if (ppeTransplantOnly)
					"hbm_m_ppe_transplant,hbm_m_audit" else
					"${prop("mod.id")},hbm_m_fusion,hbm_m_audit,hbm_m_abm,hbm_m_reactor_materials,hbm_m_press,hbm_m_consumables,hbm_m_crates,hbm_m_asbestos,hbm_m_defense,hbm_m_common_materials,hbm_m_ppe,hbm_m_ppe_transplant,hbm_m_blast,hbm_m_milestones,hbm_m_industry,hbm_m_dfc,hbm_m_nuclear_repair,hbm_m_extended,hbm_m_orbital_assembly").get())
			if (taczTestJar != null) systemProperty("hbm_m.expectTacz", "true")
			providers.gradleProperty("hbm.taczTestGun").orNull?.let { systemProperty("hbm_m.expectTaczGun", it) }
			systemProperty("hbm_m.disableNetwork", "true")
			if (withProjectERuntime) {
				systemProperty("hbm_m.expectProjectE", "true")
				providers.gradleProperty("hbm.commonMaterialsPolicy").orNull?.let {
					systemProperty("hbm_m.expectCommonMaterialPolicy", it)
				}
			}
			if (providers.gradleProperty("hbm.recipeAudit").orNull == "true") {
				systemProperty("hbm_m.recipeAuditOutput", rootProject.file("build/reports/recipe-audit/runtime.json").absolutePath)
			}
			if (withFirstAidRuntime) systemProperty("hbm_m.expectFirstAid", "true")
			if (tinkersTestMods != null) systemProperty("hbm_m.expectTinkers", "true")
			if (withMekanismRuntime) {
				systemProperty("hbm_m.expectMekanism", "true")
			}
			if (adAstraTestMods != null) {
				systemProperty("hbm_m.expectAdAstra", "true")
			}
			jvmArguments.addAll("-Xmx4G", "-Xms1G")
			taskBefore(prepareGameTestStructures)
			taskBefore(prepareTaczPack)
			taskBefore(prepareAdAstraTagFix)
		}
		register("data") {
			data()
			gameDirectory = file("run/")
			ideName = "Forge Data (${stonecutter.active?.version})"
			jvmArguments.addAll("-Xmx4G", "-Xms2G", "-Dfile.encoding=UTF-8", "-Dconsole.encoding=UTF-8")
			val datagenOutput = rootProject.file("src/generated/resources")
			val existingResources = rootProject.file("src/main/resources")
			programArgument("--mod")
			programArgument(prop("mod.id"))
			programArgument("--all")
			programArgument("--output")
			programArgument(datagenOutput.absolutePath)
			programArgument("--existing")
			programArgument(existingResources.absolutePath)
		}
	}

	mods {
		register(prop("mod.id")) {
			sourceSet(sourceSets["main"])
		}
	}
}

mixin {
	add(sourceSets.main.get(), prop("mod.mixin_refmap"))
	config(prop("mod.mixin_config"))
}

repositories {
	if (taczTestJar != null) flatDir { dirs(taczTestJar.parentFile) }
	if (fluidAppearanceTestMods != null) flatDir { dirs(fluidAppearanceTestMods) }
	if (fluidAppearanceJeiJar != null) flatDir { dirs(fluidAppearanceJeiJar.parentFile) }
	if (fluidAppearanceStellarityJar != null) flatDir { dirs(fluidAppearanceStellarityJar.parentFile) }
	if (turbineOculusJar != null) flatDir { dirs(turbineOculusJar.parentFile) }
	mavenLocal()
	mavenCentral()
	maven("https://maven.minecraftforge.net/") { name = "MinecraftForge" }
	maven("https://maven.parchmentmc.org") { name = "ParchmentMC" }
	maven("https://maven.shedaniel.me/") { name = "Shedaniel" }
	strictMaven("https://api.modrinth.com/maven", "maven.modrinth") { name = "Modrinth" }
	strictMaven("https://cursemaven.com", "curse.maven") { name = "CurseForge" }
	strictMaven("https://maven.architectury.dev/", "dev.architectury") { name = "Architectury" }
	// Create compat (опционально): Create, Flywheel. См. com.hbm_m.compat.create.
	maven("https://maven.createmod.net") { name = "Create" }
	maven("https://maven.ithundxr.dev/mirror") { name = "Ithundxr Mirror" }
	flatDir { dirs(rootProject.file("libs")) }
}

dependencies {
	add(
		forgeServerInstaller.name,
		"net.minecraftforge:forge:${prop("deps.minecraft")}-${prop("deps.forge")}:installer"
	) {
		isTransitive = false
	}

	annotationProcessor("org.spongepowered:mixin:${libs.versions.mixin.get()}:processor")

	implementation(libs.moulberry.mixinconstraints)
	jarJar(libs.moulberry.mixinconstraints)

	"modImplementation"("dev.architectury:architectury-forge:${prop("deps.architectury")}")
	jarJar("dev.architectury:architectury-forge:${prop("deps.architectury")}")

	"modCompileOnly"("curse.maven:jei-238222:${prop("deps.jei")}")
	"modCompileOnly"("curse.maven:jade-324717:6855440")
	if (providers.gradleProperty("hbm.jadeRuntime").orNull == "true" && !withDevClientMods) {
		"modRuntimeOnly"("curse.maven:jade-324717:6855440")
	}
	// Public option-page API only; Embeddium remains an optional client mod.
	"modCompileOnly"("curse.maven:embeddium-908741:5681725")
	// ProjectE is a soft dependency. The API artifact is compile-only; the full
	// mod is present only in the dedicated compatibility run/test environment.
	"modCompileOnly"("curse.maven:projecte-226410:4901951")

	testImplementation(platform("org.junit:junit-bom:5.10.3"))
	testImplementation("org.junit.jupiter:junit-jupiter")
	testRuntimeOnly("org.junit.platform:junit-platform-launcher")
	// Create compat — compile-only (мод опциональный, работает и без Create).
	// slim-артефакт без транзитивных зависимостей; flywheel-api нужен только для
	// сигнатур Create MovementBehaviour (VisualizationContext и т.п.).
	"modCompileOnly"("com.simibubi.create:create-1.20.1:${prop("deps.create")}:slim") {
		isTransitive = false
	}
	"modCompileOnly"("dev.engine-room.flywheel:flywheel-forge-api-1.20.1:${prop("deps.flywheel")}")
	// Keep the default runtime equivalent to a clean dedicated server. These
	// client/profiling helpers can be requested explicitly for interactive work:
	// ./gradlew runClient -Phbm.devClientMods=true
	if (fluidAppearanceJeiJar != null) {
		"modRuntimeOnly"("hbm.fluid.fixture:${fluidAppearanceJeiJar.nameWithoutExtension}:local")
	} else if (withJeiRuntime || withDevClientMods) {
		"modRuntimeOnly"("curse.maven:jei-238222:${prop("deps.jei")}")
	}
	if (withFirstAidRuntime) {
		"modRuntimeOnly"("curse.maven:first-aid-276837:5531834")
	}
	if (tinkersTestMods != null) {
		for (pattern in listOf("TConstruct-1.20.1-*.jar", "Mantle-1.20.1-*.jar")) {
			val fixture = fileTree(tinkersTestMods) { include(pattern) }
			check(fixture.files.size == 1) { "Expected exactly one $pattern in $tinkersTestMods" }
			"modRuntimeOnly"("hbm.tinkers.fixture:${fixture.singleFile.nameWithoutExtension}:local")
		}
	}
	if (withDevClientMods) {
		"modRuntimeOnly"("curse.maven:embeddium-908741:5681725")
		"modRuntimeOnly"("curse.maven:oculus-581495:6020952")
		"modRuntimeOnly"("curse.maven:modernfix-790626:7515215")
		"modRuntimeOnly"("curse.maven:smooth-boot-reloaded-633412:5016280")
		"modRuntimeOnly"("curse.maven:screenshot-to-clipboard-326950:3643026")
		"modRuntimeOnly"("maven.modrinth:spark:1.10.53-forge")
		"modRuntimeOnly"("maven.modrinth:VYRu7qmG:QtSVNyjm")
		"modRuntimeOnly"("maven.modrinth:ordsPcFz:Zsh14XeQ")
		"modRuntimeOnly"("curse.maven:jade-324717:6855440")
	}
	if (turbineOculusJar != null && !withDevClientMods) {
		"modRuntimeOnly"("curse.maven:embeddium-908741:5681725")
		"modRuntimeOnly"("hbm.turbine.fixture:${turbineOculusJar.nameWithoutExtension}:local")
	}

	// Optional compatibility runtime used by the ProjectE smoke-test matrix.
	if (withProjectERuntime) {
		"modRuntimeOnly"("curse.maven:projecte-226410:4901949")
	}

	// Mekanism's full runtime is loaded only by the compatibility GameTest. The
	// integration itself remains API-neutral: Universal Cables discover HBM's
	// standard Forge Energy capability and perform Mekanism's Joule conversion.
	if (withMekanismRuntime) {
		"modRuntimeOnly"("maven.modrinth:mekanism:10.4.16.80")
	}
	if (taczTestJar != null) {
		check(taczTestJar.isFile) { "Missing TaCZ test JAR: $taczTestJar" }
		"modRuntimeOnly"("hbm.tacz.fixture:${taczTestJar.nameWithoutExtension}:local")
	}
	if (fluidAppearanceTestMods != null) {
		for (pattern in listOf("FarmersDelight-*.jar", "farmersrespite-*.jar", "youkaishomecoming-*.jar")) {
			val fixture = fileTree(fluidAppearanceTestMods) { include(pattern) }
			check(fixture.files.size == 1) { "Expected exactly one $pattern in $fluidAppearanceTestMods" }
			"modRuntimeOnly"("hbm.fluid.fixture:${fixture.singleFile.nameWithoutExtension}:local")
		}
	}
	if (fluidAppearanceStellarityJar != null) {
		"modRuntimeOnly"("hbm.fluid.fixture:${fluidAppearanceStellarityJar.nameWithoutExtension}:local")
	}
	if (adAstraTestMods != null) {
		check(withMekanismRuntime) { "Ad Astra compatibility tests require -Phbm.mekanismRuntime=true" }
		for (pattern in listOf("ad_astra-forge-*.jar", "botarium-forge-*.jar",
				"resourcefullib-forge-*.jar", "resourcefulconfig-forge-*.jar")) {
			val fixture = fileTree(adAstraTestMods) { include(pattern) }
			check(fixture.files.size == 1) { "Expected exactly one $pattern in $adAstraTestMods" }
			"modRuntimeOnly"("hbm.compat.fixture:${fixture.singleFile.nameWithoutExtension}:local")
		}
	}
}

sourceSets {
	main {
		resources.srcDir(rootProject.file("src/generated/resources"))
	}
}

tasks.named("createMinecraftArtifacts") {
	dependsOn(tasks.named("stonecutterGenerate"))
}

// Forge can return a successful process exit even when mod loading failed
// before GameTests started. Delete stale evidence and verify the server log so
// CI cannot accidentally accept a crash or a previous run's success marker.
tasks.named("runGameTestServer") {
	dependsOn(syncGeneratedResourcesToBuild)
	doFirst {
		gameTestLog.delete()
	}
}

tasks.register("verifyGameTestServer") {
	group = "verification"
	description = "Runs Forge GameTests and verifies their dedicated-server log"
	dependsOn("runGameTestServer")
	doLast {
		check(gameTestLog.isFile) { "GameTest server did not create ${gameTestLog.absolutePath}" }
		val logText = gameTestLog.readText()
		check(Regex("All \\d+ required tests passed").containsMatchIn(logText)) {
			"GameTest success marker is missing from ${gameTestLog.absolutePath}"
		}
		check(!logText.contains("required tests failed", ignoreCase = true)) {
			"GameTest failures were reported in ${gameTestLog.absolutePath}"
		}
		check(!logText.contains("Mod Loading has failed", ignoreCase = true)) {
			"Forge mod loading failed before GameTests completed"
		}
		check(logText.contains("HBM_RECIPE_RUNTIME_READY")) {
			"The dedicated server did not finish loading HBM machine recipes"
		}
		check(logText.contains("HBM_AIRBORNE_ASBESTOS_CANCER_PASS")) {
			"Airborne asbestos must cause a persistent effect while protective chestplates, coal and carried dust stay safe"
		}
		check(listOf("CRAFT", "BLAST", "LOCAL_RADIATION", "AMBIENT").all { logText.contains("HBM_DEFENSE_${it}_PASS") }) {
			"Defensive blocks require paid recipes, real crater preservation and positional radiation shielding"
		}
		check(logText.contains("HBM_RBMK_COOLER_CONSERVATION_PASS") && logText.contains("HBM_RBMK_COOLER_LIFECYCLE_PASS")) { "RBMK cooler requires actual conserved coolant, bounded loaded-neighbor cooling and stale-capability regression tests" }
		check(logText.contains("HBM_RBMK_COOLER_NATIVE_DUCT_PASS") && logText.contains("HBM_RBMK_COOLER_CONSTRUCTION_PASS")) { "RBMK cooling requires actual below/top ducts, finite transferred coolant, source-mass crafting and bounded grate collision shapes" }
		check(listOf("PROCESS", "WATER", "RECOVERY", "FLUID", "LIFECYCLE", "SAVE", "NATIVE", "MENU", "CONSTRUCTION").all { logText.contains("HBM_RBMK_HEATER_${it}_PASS") }) { "RBMK heater requires conserved real thermal processing, finite fluids, recovery, lifecycle, persistence and construction" }
		check(logText.contains("HBM_RBMK_NATURAL_POWER_PASS")) { "Fresh RBMK fuel must naturally cold-start and produce conserved steam and actual extracted FE, then SCRAM" }
		check(listOf("BOTTOM_DUCT", "PLUMBING_CRAFT", "SURVIVAL_FEEDS", "SURVIVAL_BUDGET").all { logText.contains("HBM_FUSION_${it}_PASS") }) { "The starter Fusion Torus requires craftable native plumbing, paid fuel production, a working bottom port and a sustained power surplus" }
		check(logText.contains("HBM_BOMB_MENU_PASS")) { "Bomb menus must preserve synchronized slots and lock all armed component extraction" }
		check(logText.contains("HBM_MODULAR_MISSILE_PAD_PASS")) { "Modular missile launch pads must retain synchronized fuel and recover typed leftovers" }
		check(listOf("RESIDUAL_HEAT", "THERMAL_CACHE", "NEUTRON_CACHE", "FLUX_SANITY").all { logText.contains("HBM_RBMK_${it}_PASS") }) { "Central RBMK simulation must retain residual conduction while rejecting stale columns and invalid flux" }
		check(listOf("BOILER_CAPABILITY", "BOILER_LEGACY", "BOILER_QUARANTINE", "OUTGASSER_CAPABILITY", "OUTGASSER_QUARANTINE").all { logText.contains("HBM_RBMK_${it}_PASS") }) { "RBMK steam and irradiation fluid paths require generation-fenced capabilities and lossless invalid-save quarantine" }
		check(listOf("SHARED_OUTPUT", "SHARED_INPUT", "PORT_LIFECYCLE").all { logText.contains("HBM_PWR_${it}_PASS") }) { "Physical PWR aliases must share one finite tank budget and invalidate stale connections" }
		check(listOf("POWER", "BACKPRESSURE", "MENU", "LIFECYCLE", "STRUCTURE", "INVALID_SAVE", "ITEM_LIFECYCLE", "CONTROL_SECURITY").all { logText.contains("HBM_ZIRNOX_${it}_PASS") }) { "ZIRNOX must naturally generate paid steam/FE, hold backpressure and guard vessel, menu, fluid, fuel ownership and remote controls" }
		check(logText.contains("HBM_COKER_ALL_ROWS_PASS")) { "Every source Coker row must retain exact materials and heat after sixty-five distinct ready machine epochs" }
		check(logText.contains("HBM_COKE_OPTIONAL_IRON_GEM_PASS")) { "The actual Forge loader must conditionally omit empty iron-gem compatibility without publishing a primary recipe barrier" }
		check(logText.contains("HBM_PETCOKE_FURNACE_PAID_PASS")) { "Petroleum coke must pay the unchanged exact vanilla furnace invoice in a fresh fixture at its actual world position" }
		check(logText.contains("HBM_URANIUM_ORE_TAG_PASS") && logText.contains("HBM_URANIUM_ORE_NATURAL_PASS")) { "Both registered uranium ore strata must enter the actual item/block tags and naturally pay acidizer and centrifuge bills" }
		check(logText.contains("HBM_ACIDIZER_BARREL_REPAIR_PASS") && logText.contains("HBM_CENTRIFUGE_PAID_REPAIR_PASS")) { "Nuclear machines must conserve container fluid and paid Centrifuge progress across backpressure and reload" }
		check(listOf("GEOMETRY", "CAP_HOLD", "OVEN_ASH_SMOKE", "FIREBOX_CONSUMER", "CONSTRUCTION_CATALOG", "TAGGED_ANVIL", "UPSTREAM", "SOURCE_FUEL_QUOTES", "VANILLA_FUEL_QUOTES").all { logText.contains("HBM_SOLID_HEATER_${it}_PASS") }) { "Solid heaters require both original bodies, finite source fuel and clipping, real native smoke/fuel ash, actual thermal consumers and complete tier-two construction" }
		check(listOf("DONOR", "LEGACY", "QUARANTINE", "PORTABLE").all { logText.contains("HBM_SOLID_HEATER_${it}_PASS") }) { "Solid heater lifecycle requires actual half-efficiency donor heat, safe old state migration, raw quarantine and exclusive portable ownership with stale-capability rejection" }
		check(logText.contains("HBM_SOLID_HEATER_ASH_AUDIT_EXPORT_PASS")) { "Ash acquisition must reflect real single-fuel ignition, whole outputs and banked credits without crafting, EMC anchors or free machine/fuel seeds" }
		check(listOf("QUOTE_CAP", "DONOR").all { logText.contains("HBM_SOLID_HEATER_CONFIG_${it}_PASS") }) { "Live heater configuration must preserve earned quotes, over-cap heat, v1/v2 saves, actual consumer extraction and committed fractional donor accounting" }
		check(listOf("FUEL_FAMILIES", "CONFIG_SCHEMA", "CONFIG_CACHE", "TYPED_FUEL", "FUEL_BOUNDS").all { logText.contains("HBM_SOLID_HEATER_${it}_PASS") }) { "Heater configuration requires all eight source families, validated native/source JSON, immutable cached snapshots, actual Forge smelting-context fuel and bounded finite quotes" }
		check(logText.contains("HBM_ASHPIT_FUEL_SNAPSHOT_PASS") && logText.contains("HBM_ASHPIT_FUEL_QUARANTINE_PASS")) { "Genuinely earned fuel-ash credits need immutable save snapshots, exact reload recovery and raw-schema quarantine that preserves independent fly/soot recovery" }
		check(listOf("GEOMETRY_POWER", "SOURCE_SETTINGS", "REAL_CONSUMER", "CONSTRUCTION_CATALOG", "ACTUAL_ANVIL", "UPSTREAM").all { logText.contains("HBM_ELECTRIC_HEATER_${it}_PASS") }) { "Electric Heater requires its original body, finite source settings, real oven heat and tagged tier3 anvil production" }
		check(listOf("NATIVE_LIFECYCLE", "DONOR", "LEGACY_REBUILD", "QUARANTINE", "PORTABLE_EPOCH").all { logText.contains("HBM_ELECTRIC_HEATER_${it}_PASS") }) { "Heater lifecycle requires conserved native energy, actual donor heat, safe legacy recovery, raw-schema quarantine and exactly-once portable ownership" }
		check(listOf("PACKET", "ALLOCATION", "JSON").all { logText.contains("HBM_ANVIL_INVENTORY_${it}_PASS") }) { "Tagged anvil inventory bills require exact packet counts, overlap-safe atomic allocation and validated additive JSON requirements" }
		check(logText.contains("HBM_COMBINATION_CATALOG_PASS") && Regex("HBM_COMBINATION_SOURCE_ROW_PASS").findAll(logText).count() == 15 && logText.contains("HBM_COMBINATION_COMPLETION_PASS") && logText.contains("HBM_COMBINATION_OPTIONAL_OUTPUT_PASS") && logText.contains("HBM_COMBINATION_BRIQUETTE_UPSTREAM_PASS")) { "Full Combination source recipes require all fifteen naturally paid new rows, optional-output backpressure and genuine briquette supply" }
		check(listOf("GEOMETRY", "CONTAINERS", "RETAINED_EXPORT", "LEGACY", "PORTABLE", "QUARANTINE").all { logText.contains("HBM_COMBINATION_FACILITY_${it}_PASS") }) { "Full Combination facility requires actual18-cell/33face geometry, four-slot recovery, post-feed native export, explicit non-destructive compact migration, exclusive portable ownership and raw-schema quarantine" }
		if (withProjectERuntime) {
			check(logText.contains("HBM_ACIDIZER_LIVE_EMC_PASS")) { "The live ProjectE price graph must honor the exact Acidizer invoice and active policy" }
			check(logText.contains("HBM_COMMON_MATERIAL_EMC_PASS")) { "Live ProjectE must price the mined limestone lump and preserve its processing chain" }
			check(listOf("HBM_COMBINATION_OPTIONAL_EMC_INVOICES_PASS", "HBM_COMBINATION_ITEM_ONLY_EMC_PASS", "HBM_COMBINATION_RESIDUAL_EMC_GRAPH_PASS", "HBM_COMBINATION_COUPLED_EMC_GRAPH_PASS").all { logText.contains(it) }) { "Actual ProjectE callbacks and coupled hidden-fraction graph must preserve optional Combination outputs, source upstream bills and fixed vanilla values without finished anchors or zero-tar contamination" }
			check(logText.contains("HBM_ELECTRIC_HEATER_PORTABLE_EMC_PASS")) { "Both plain and charged portable heater state must remain outside EMC duplication" }
			check(logText.contains("HBM_SOLID_HEATER_PORTABLE_EMC_PASS")) { "Both solid heaters and their genuine portable combustion state must remain outside EMC duplication" }
			check(logText.contains("HBM_COKE_EMC_INVOICES_PASS") && logText.contains("HBM_COKE_EMC_GRAPH_PASS") && logText.contains("HBM_COKE_LIVE_EMC_PASS")) { "Coal/lignite coke requires actual source recipe callbacks, conservative coupled coke/creosote/downstream graphs and positive source-derived live prices" }
			check(logText.contains("Found and loaded EMC mapper: HBMModernizedOilUpgrading") && logText.contains("Collected Mappings from com.hbm_m.compat.projecte.HbmOilUpgradeEMCMapper")) { "ProjectE must discover and execute the actual pressure-oil mapper, not only its isolated test entrypoint" }
			check(logText.contains("Found and loaded RecipeType Mapper: HBMModernizedMachineRecipes")) {
				"ProjectE did not discover HBM's machine recipe mapper"
			}
			listOf(
				"assembler",
				"press",
				"arc_furnace",
				"blast_furnace",
				"shredding",
				"combination_oven",
				"chemical_plant",
				"centrifuge",
				"anvil"
			).forEach { recipeType ->
				val mapping = Regex(
					"Found and handled (\\d+) of (\\d+) Recipes of Type hbm_m:$recipeType"
				).find(logText)
				check(mapping != null) {
					"ProjectE did not report HBM $recipeType recipe mappings"
				}
				val (handled, total) = mapping.destructured
				check(total.toInt() > 0 && handled == total) {
					"ProjectE handled $handled of $total HBM $recipeType recipes"
				}
			}
			check(Regex("Registered [1-9]\\d* EMC values").containsMatchIn(logText)) {
				"ProjectE did not finish generating EMC values"
			}
			check(!logText.contains("Exception during Mapping Collection")) {
				"ProjectE aborted EMC mapping for an HBM machine recipe"
			}
			check(!logText.contains("A fatal error occurred while trying to map the recipe")) {
				"ProjectE reported a fatal HBM recipe mapping error"
			}
		}
		if (withMekanismRuntime) {
			check(Regex("Mekanism.*Version 10\\.4\\.16 initializing").containsMatchIn(logText)) {
				"Mekanism 10.4.16 did not initialize in the compatibility runtime"
			}
			check(Regex("Mekanism.*Mod loaded\\.").containsMatchIn(logText)) {
				"Mekanism did not complete mod loading"
			}
			check(logText.contains("HBM_SOLIDIFIER_MEKANISM_PORT_PASS")) { "Actual Mekanism cable did not pay the finite physical-port Solidifier invoice" }
			check(logText.contains("HBM_REFORMER_MEKANISM_PORT_PASS")) { "Actual Mekanism cable did not pay five finite physical-port Reformer reactions with all coproducts and reusable catalyst" }
			check(logText.contains("HBM_VACUUM_MEKANISM_PORT_PASS") && logText.contains("HBM_HYDRO_MEKANISM_PORT_PASS")) { "Actual Mekanism cable must pay both finite pressure-oil invoices through genuine corner faces without electrical export" }
			check(logText.contains("HBM_COKE_MEKANISM_DUST_PASS")) { "An actual Mekanism dust must work through natural thermal coking without inheriting HBM hazards" }
			check(logText.contains("HBM_ELECTRIC_HEATER_MEKANISM_PORT_PASS")) { "Actual Mekanism cube/cable must pay the finite heater invoice through its real facade" }
		}
	}
}

tasks.named("runClientSmoke") {
	dependsOn(syncGeneratedResourcesToBuild)
	doFirst {
		check(retainedClientSmokeSince == null) { "Saved-evidence revalidation requires excluding runClientSmoke; omit hbm.clientSmokeEvidenceSince to launch a fresh run" }
		clientSmokeRunStartedAt = System.currentTimeMillis()
		clientSmokeLog.delete()
		if (ppeTransplantOnly) for (name in ppeTransplantCaptures) {
			clientSmokeDirectory.resolve("screenshots/$name").delete()
		}
		if (turbineRenderOnly && withMekanismRuntime) {
			for (view in listOf("buffered", "off-center", "batched")) {
				clientSmokeDirectory.resolve("screenshots/hbm-turbine-pipe-$view.png").delete()
			}
		} else if (turbineRenderOnly) {
			clientSmokeDirectory.resolve("screenshots/hbm-industrial-turbine-farm.png").delete()
		}
		if (facilityRenderOnly) {
			clientSmokeDirectory.resolve("screenshots/hbm-facility-meshes.png").delete()
			clientSmokeDirectory.resolve("screenshots/hbm-facility-meshes-baseline.png").delete()
			clientSmokeDirectory.resolve("screenshots/hbm-fusion-breeder-lighting.png").delete()
		}
		if (turbineShaderPack != null) {
			val shaderDirectory = clientSmokeDirectory.resolve("shaderpacks").apply { mkdirs() }
			turbineShaderPack.copyTo(shaderDirectory.resolve(turbineShaderPack.name), overwrite = true)
			val shaderConfig = clientSmokeDirectory.resolve("config/oculus.properties")
			shaderConfig.parentFile.mkdirs()
			shaderConfig.writeText("enableShaders=true\nshaderPack=${turbineShaderPack.name}\n")
		}
        if (darkFusionOnly) {
            for (name in listOf("core", "emitter", "injector", "receiver", "stabilizer", "world", "jei")) {
                clientSmokeDirectory.resolve("screenshots/hbm-dfc-$name.png").delete()
            }
        }
		clientSmokeScreenshot.delete()
		clientSmokeBombGuiScreenshot.delete()
		clientSmokeTsarGuiScreenshot.delete()
		clientSmokeSoyuzGuiScreenshot.delete()
		clientSmokeNuclearFlashScreenshot.delete()
		reactorChemicalSmokeScreenshots.forEach { it.delete() }
		chemicalJeiSmokeScreenshot.delete()
		purexJeiSmokeScreenshot.delete()
		fractionJeiSmokeScreenshot.delete()
		silexJeiSmokeScreenshot.delete()
		fuelCycleJeiSmokeScreenshot.delete()
		storageDrumJeiSmokeScreenshot.delete()
		steamFacilityJeiSmokeScreenshot.delete()
		solarLargeJeiSmokeScreenshot.delete()
		watzJeiSmokeScreenshot.delete()
		rotaryJeiSmokeScreenshot.delete()
		rotaryCastingJeiSmokeScreenshot.delete()
		oreSlopperJeiSmokeScreenshot.delete()
		bedrockSmeltingJeiSmokeScreenshot.delete()
		compressorJeiSmokeScreenshots.forEach { it.delete() }
		fusionJeiSmokeScreenshots.forEach { it.delete() }
		fusionConversionJeiSmokeScreenshots.forEach { it.delete() }
		plasmaForgeJeiSmokeScreenshots.forEach { it.delete() }
		icfJeiSmokeScreenshots.forEach { it.delete() }
		solidifierCompletionJeiSmokeScreenshots.forEach { it.delete() }
		crackerJeiSmokeScreenshots.forEach { it.delete() }
		reformerJeiSmokeScreenshots.forEach { it.delete() }
		cokerJeiSmokeScreenshots.forEach { it.delete() }
		cokerMixerJeiSmokeScreenshots.forEach { it.delete() }
		oilProcessingJeiSmokeScreenshots.forEach { it.delete() }
		oilMixerJeiSmokeScreenshots.forEach { it.delete() }
		cokeJeiSmokeScreenshots.forEach { it.delete() }
		selectorIntentSmokeScreenshots.forEach { it.delete() }
		combinationSourceJeiScreenshots.forEach { it.delete() }
		combinationFacilityScreenshots.forEach { it.delete() }
		electricHeaterScreenshots.forEach { it.delete() }
		solidHeaterScreenshots.forEach { it.delete() }
		solidHeaterProfileScreenshots.forEach { it.delete() }
		solidHeaterProfileJeiScreenshots.forEach { it.delete() }
		solidHeaterJeiScreenshots.forEach { it.delete() }
	}
}

tasks.register("verifyDarkFusionClient") {
    group = "verification"
    description = "Checks the five DFC Survival screens, real controls, active render and optional JEI recipes."
    if (darkFusionOnly) dependsOn("runClientSmoke")
    doLast {
        check(darkFusionOnly) { "Use -Phbm.darkFusionOnly=true" }
        val logText = clientSmokeLog.readText()
        check(logText.contains("HBM_DARK_FUSION_CLIENT_PASS")) { "DFC survival client exercise did not complete: $clientSmokeLog" }
        val views = listOf("core", "emitter", "injector", "receiver", "stabilizer", "world") +
                if (withJeiRuntime) listOf("jei") else emptyList()
        for (view in views) {
            val screenshot = clientSmokeDirectory.resolve("screenshots/hbm-dfc-$view.png")
            check(screenshot.isFile && screenshot.length() > 0 && screenshot.lastModified() >= clientSmokeRunStartedAt) {
                "Missing fresh DFC screenshot: $screenshot"
            }
        }
    }
}

tasks.register("verifyTurbinePipeClient") {
	group = "verification"
	description = "Places an Industrial Turbine beside an existing Mekanism pipe and captures both rendering paths."
	if (turbineRenderOnly && withMekanismRuntime) dependsOn("runClientSmoke")
	doLast {
		check(turbineRenderOnly && withMekanismRuntime) { "Use -Phbm.turbineRenderOnly=true -Phbm.mekanismRuntime=true" }
		check(clientSmokeLog.readText().contains("HBM_INDUSTRIAL_TURBINE_MECHANICAL_PIPE_PASS")) {
			"Mekanism pipe placement, transfer or rendering smoke failed: $clientSmokeLog"
		}
		for (view in listOf("buffered", "off-center", "batched")) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/hbm-turbine-pipe-$view.png")
			check(screenshot.isFile && screenshot.length() > 0 && screenshot.lastModified() >= clientSmokeRunStartedAt) {
				"Missing fresh capture for $view: $screenshot"
			}
		}
	}
}

tasks.register("verifyFacilityRenderClient") {
	group = "verification"
	description = "Renders 37 machines through normal and cached meshes in the same client scene"
	if (facilityRenderOnly) dependsOn("runClientSmoke")
	doLast {
		check(facilityRenderOnly) { "Set -Phbm.facilityRenderOnly=true" }
		val log = clientSmokeLog.readText()
		check(log.contains("HBM_FACILITY_MESH_PASS machines=37 models=7 shader=${turbineShaderPack != null}")
			&& log.contains("newBufferedQuads=0 animated=true originalFullbright=true culled=true")) {
			"Missing seven-model render evidence: $clientSmokeLog"
		}
		check(log.contains("HBM_FUSION_BREEDER_LIGHTING_PASS")) { "The Breeder casing must use world lighting" }
		for (name in listOf("hbm-facility-meshes.png", "hbm-facility-meshes-baseline.png", "hbm-fusion-breeder-lighting.png")) {
			val snapshot = clientSmokeDirectory.resolve("screenshots/$name")
			check(snapshot.isFile && snapshot.length() > 0 && snapshot.lastModified() >= clientSmokeRunStartedAt) {
				"Missing fresh screenshot: $snapshot"
			}
		}
	}
}

tasks.register("verifyPpeTransplantClient") {
	group = "verification"
	description = "Checks newly restored PPE on a live Forge player"
	if (ppeTransplantOnly) dependsOn("runClientSmoke")
	doLast {
		check(ppeTransplantOnly) { "Set -Phbm.ppeTransplantOnly=true; this mode defaults to hbm_m_ppe_transplant,hbm_m_audit" }
		val serverLog = gameTestLog.readText()
		check(Regex("All \\d+ required tests passed").containsMatchIn(serverLog)
			&& listOf("HBM_FABULOUS_HAT_PASS", "HBM_SCRAP_DINEUTRONIUM_PASS", "HBM_RADIATION_PREVENTION_PASS",
				"HBM_WINGS_CRAFTING_PASS", "HBM_WINGS_FLIGHT_PASS", "HBM_ALBION_TACHYON_PASS",
				"HBM_MODULAR_JETPACK_CRAFT_PASS", "HBM_MODULAR_JETPACK_FLIGHT_PASS",
				"HBM_RADAWAY_CHAIN_PASS", "HBM_RADAWAY_TREATMENT_PASS", "HBM_SIOX_PASS",
				"HBM_IODINE_CYCLOTRON_PASS").all(serverLog::contains)) {
			"Missing dedicated-server PPE evidence: $gameTestLog"
		}
		val clientLog = clientSmokeLog.readText()
		check(listOf("HBM_PPE_TRANSPLANT_ARMOR_CLIENT_PASS", "HBM_WINGS_CLIENT_PASS",
			"HBM_MODULAR_JETPACK_CLIENT_PASS").all(clientLog::contains)) {
			"Missing live PPE equip/model evidence: $clientSmokeLog"
		}
		for (name in ppeTransplantCaptures) {
			val snapshot = clientSmokeDirectory.resolve("screenshots/$name")
			check(snapshot.isFile && snapshot.length() > 0 && snapshot.lastModified() >= clientSmokeRunStartedAt) {
				"Missing fresh PPE capture: $snapshot"
			}
		}
	}
}

tasks.register("verifyPpeCraftingClient") {
	group = "verification"
	description = "Checks the four-piece PaA guide and armor-table upgrades in a real JEI client"
	if (ppeCraftingOnly) dependsOn("runClientSmoke")
	doLast {
		check(ppeCraftingOnly) { "Set -Phbm.ppeCraftingOnly=true -Phbm.jeiRuntime=true -Phbm.gameTestNamespaces=hbm_m_ppe" }
		val server = gameTestLog.readText()
		check(Regex("All \\d+ required tests passed").containsMatchIn(server)
			&& listOf("HBM_PAA_SETS_PASS", "HBM_ARMOR_SERVOS_PASS", "HBM_LIQUIDATOR_MEDAL_PASS",
				"HBM_MEDICAL_LOOT_PASS", "HBM_BANDAID_PASS firstAid=$withFirstAidRuntime", "HBM_ARMOR_SERUM_PASS",
				"HBM_REACTIVE_LOOT_PASS", "HBM_REACTIVE_IMPACT_PASS firstAid=$withFirstAidRuntime", "HBM_REACTIVE_CLEANSE_PASS",
				"HBM_DEFENSE_CRAFT_LOOT_PASS", "HBM_MERCURY_BOTTLE_PASS", "HBM_DEFENSE_IMPACT_PASS firstAid=$withFirstAidRuntime",
				"HBM_MAGNET_CRAFT_PASS", "HBM_MAGNET_MOTION_PASS", "HBM_MAGNET_BUDGET_PASS",
				"HBM_VT40_WEAR_PASS fittedOnly=true fiveOutcomes=true noFreeRepairs=true saved=true twoHearts=true firstAid=$withFirstAidRuntime",
				"HBM_VT40_CRAB_PASS", "HBM_HEART_CRAFT_PASS", "HBM_HEART_LOOT_PASS",
				"HBM_REVIVAL_SOURCES_PASS", "HBM_REVIVAL_FINITE_PASS", "HBM_REVIVAL_SHACKLES_PASS",
				"HBM_WEATHER_CHARM_PASS", "HBM_NATURAL_METEOR_IMPACT_PASS", "HBM_CORRUPTED_BROADCAST_PASS", "HBM_WEATHER_PEDESTAL_PASS",
				"HBM_GOLD_CUTTER_PASS", "HBM_GOLD_CUTTER_PEDESTAL_PASS", "HBM_ARMOR_CAPACITOR_PACKS_PASS", "HBM_ARMOR_BATTERY_SWAP_PASS",
				"HBM_LIFE_EXTENDER_RECIPE_PASS", "HBM_LIFE_EXTENDER_SHIELD_PASS", "HBM_NEUTRINO_RECIPE_PASS", "HBM_NEUTRINO_SCAN_PASS",
				"HBM_NEUTRINO_BUDGET_PASS", "HBM_NEUTRINO_SURVIVAL_PASS", "HBM_TESLA_COIL_PASS", "HBM_BACK_TESLA_PASS",
				"HBM_QUEEN_LOOT_PASS", "HBM_QUEEN_HITS_PASS firstAid=$withFirstAidRuntime",
				"HBM_PORTABLE_JETPACK_CRAFT_PASS", "HBM_PORTABLE_JETPACK_FLIGHT_PASS").all(server::contains)) {
			"Missing required PPE server evidence: $gameTestLog"
		}
		val client = clientSmokeLog.readText()
		check(listOf("HBM_PAA_CLIENT_PASS battlePieces=4 miningPieces=3",
				"HBM_PAA_PLAYER_CRAFT_PASS recipeBook=4 craftingOutput=4 equippedSlots=4 exactMaterials=true",
				"HBM_PAA_JEI_PASS exactSearch=4 visible=4 craftingRecipes=4 hbmBlastFurnace=true unquotedSearch=true setGuide=true",
				"HBM_SERVO_MEDAL_CLIENT_PASS tableClicks=true wornBonusesSynced=true hudDoseSynced=true removalClears=true jei=true",
				"HBM_MEDICAL_ARMOR_CLIENT_PASS tableClicks=true poisonAndStrengthSynced=true removedStops=true tooltipModels=true jei=true",
				"HBM_REACTIVE_ARMOR_CLIENT_PASS fittedThree=true quartzDoseSynced=true cleansedEffectsSynced=true sourceAndEffects=true jei=true",
				"HBM_REACTIVE_DEFENSE_CLIENT_PASS realTank=true outputSynced=true armorTable=true attackerWitherSynced=true recipeInfo=true",
				"HBM_ARMOR_MAGNET_CLIENT_PASS tableClicks=true realToggleKey=true trackedPull=true disabledStable=true normalPickup=true jei=true",
				"HBM_VT40_CLIENT_PASS tableClicks=true extraHealthSynced=true wearSynced=true crabRendered=true jei=true",
				"HBM_HEART_CLIENT_PASS recipeBook=true paidFinalCraft=true tableClicks=true maxHealthSynced=80 jei=true",
				"HBM_REVIVAL_CLIENT_PASS tableClicks=true realLethalHit=true positiveHealth=true chargeSynced=2 resistance=true jei=true",
				"HBM_WEATHER_CLIENT_PASS chestTable=true liveBroadcaster=true meteorTracked=true safeSynced=true originalRenderer=true jei=true",
				"HBM_WEATHER_PEDESTAL_CLIENT_PASS realUse=true syncedItem=true renderer=true emptyHandReturn=true jei=true",
				"HBM_GOLD_CUTTER_CLIENT_PASS realTable=true syncedBoots=true fuseCleared=true oneDropVisible=true jei=true",
				"HBM_ARMOR_BATTERY_CLIENT_PASS originalModels=3 craftedRecipes=3 assemblerRecipes=3 realTable=true increasedAndClamped=true chargeSynced=true jei=true",
				"HBM_LIFE_EXTENDER_CLIENT_PASS realTable=true hud25=true liveHit17=true hudRemoved=true jei=true",
				"HBM_NEUTRINO_CLIENT_PASS realTable=true frequencySynced=true liveScanner=true throughWall=true framePixels=true unfitCleared=true jei=true",
				"HBM_TESLA_CLIENT_PASS realTable=true model=true worldCoil=true paidChargeSynced=true arcPixels=true removed=true jei=true",
				"HBM_QUEEN_CLIENT_PASS realLock=true lootClick=true realTable=true lethalHitBlocked=true sound=true noCost=true removed=true jei=true",
				"HBM_PORTABLE_JETPACK_CLIENT_PASS realTable=true realRefill=true realKeys=true serverAscent=true paid=true hover=true toggle=true originalRenderer=true jei=true"
			).all(client::contains)) { "Missing focused PPE client evidence: $clientSmokeLog" }
		for (file in listOf("hbm-paa-battle-hazmat.png", "hbm-paa-mining.png", "hbm-servos-and-medal-table.png",
			"hbm-medical-armor-table.png", "hbm-reactive-armor-table.png", "hbm-mercury-bottle-tank.png", "hbm-armor-magnet-table.png",
			"hbm-cyber-crab-and-vt40.png", "hbm-heart-upgrade-table.png", "hbm-revival-used-bottle.png", "hbm-natural-meteor-charm.png",
			"hbm-meteor-charm-pedestal.png", "hbm-golden-wire-cutter.png", "hbm-armor-battery-table.png", "hbm-life-extender.png", "hbm-neutrino-lens.png",
			"hbm-back-tesla.png", "hbm-queen-of-spades.png", "hbm-portable-jetpack.png")) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/$file")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) {
				"Missing fresh screenshot: $screenshot"
			}
		}
	}
}

tasks.register("verifyRespiratorClient") {
	group = "verification"
	description = "Checks synced cartridge installation and worn models in a real client (-Phbm.respiratorOnly=true)"
	if (respiratorOnly) dependsOn("runClientSmoke")
	doLast {
		check(respiratorOnly) { "Set -Phbm.respiratorOnly=true -Phbm.gameTestNamespaces=hbm_m_ppe" }
		val gameTestEvidence = gameTestLog.readText()
		check(Regex("All \\d+ required tests passed").containsMatchIn(gameTestEvidence) &&
			listOf("HBM_RESPIRATOR_CLOUD_PASS", "HBM_PPE_CLADDING_PASS", "HBM_PPE_MOUNT_PASS", "HBM_PPE_HAZMAT_KIT_PASS", "HBM_PPE_GHIORSIUM_PASS", "HBM_PAA_SETS_PASS battlePieces=4 miningPieces=3 furnacePlates=23 matchingSeal=true", "HBM_HEV_PROGRESSION_PASS",
				"HBM_SUIT_BATTERY_RECIPES_PASS", "HBM_SUIT_BATTERY_USE_PASS", "HBM_LIQUIDATOR_ATTRIBUTES_PASS",
				"HBM_MAGNET_CRAFT_PASS", "HBM_MAGNET_MOTION_PASS", "HBM_MAGNET_BUDGET_PASS",
				"HBM_ENVIRONMENT_RECIPES_PASS", "HBM_ENVIRONMENT_WATER_PASS", "HBM_STEAMSUIT_CRAFT_PASS",
				"HBM_STEAMSUIT_BARREL_PASS", "HBM_STEAMSUIT_PPE_PASS", "HBM_STEAMSUIT_LANDING_PASS",
				"HBM_FAU_RECIPES_PASS", "HBM_FAU_EXPOSURE_PASS",
				"HBM_METEORITE_METALLURGY_PASS", "HBM_METEORITE_HEAT_PASS", "HBM_METEORITE_PREVIEW_PASS",
				"HBM_TUNGSTEN_BEAM_PASS", "HBM_TUNGSTEN_BEAM_EDGES_PASS", "HBM_DEMON_CORE_FAU_PASS", "HBM_DEMON_CORE_SAVE_PASS",
				"HBM_ANCIENT_TOMB_PASS", "HBM_TOMB_GAS_LIVE_PASS",
				"HBM_DIESELSUIT_CRAFT_PASS", "HBM_DIESELSUIT_BARREL_PASS", "HBM_DIESELSUIT_PPE_PASS", "HBM_LUNAR_CRAFT_PASS", "HBM_LUNAR_POWER_PASS",
				"HBM_LUNAR_WINGED_RECIPE_PASS", "HBM_LUNAR_WINGED_FLIGHT_PASS", "HBM_DNT_CHAINSTEEL_PASS", "HBM_DNT_PLATING_PASS",
				"HBM_ACCELERATOR_FEEDSTOCK_PASS", "HBM_ACCELERATOR_RULES_PASS", "HBM_ALBION_LINE_PASS", "HBM_DNT_SINGULARITY_PASS",
				"HBM_EXPOSURE_BATCH_PASS", "HBM_EXPOSURE_PRODUCTS_PASS", "HBM_EXPOSURE_HIGGS_PASS",
				"HBM_EUPHEMIUM_CRAFT_PASS", "HBM_EUPHEMIUM_PROTECTION_PASS firstAid=$withFirstAidRuntime",
				"HBM_EUPHEMIUM_GEOLOGY_PASS", "HBM_EUPHEMIUM_METALLURGY_PASS",
				"HBM_FIRE_PROXIMITY_CRAFT_PASS", "HBM_FIRE_PROXIMITY_DAMAGE_PASS firstAid=$withFirstAidRuntime",
				"HBM_LEGACY_METAL_PPE_CRAFT_PASS", "HBM_LEGACY_METAL_PPE_DAMAGE_PASS firstAid=$withFirstAidRuntime",
				"HBM_STANDALONE_HEADGEAR_SOURCE_PASS", "HBM_STANDALONE_HEADGEAR_PROTECTION_PASS",
				"HBM_ALBION_DIGAMMA_PASS", "HBM_ASH_GOGGLES_PROCESS_PASS", "HBM_DRX_ROD_WET_RECOVERY_PASS",
				"HBM_BOXCARS_VAULT_PASS", "HBM_BOXCARS_PRINT_CRAFT_PASS",
				"HBM_COMBINE_ROBES_CRAFT_PASS", "HBM_COMBINE_PROTECTION_PASS firstAid=$withFirstAidRuntime", "HBM_ROBES_DIGAMMA_PASS",
				"HBM_STANDALONE_ARMOR_RECIPES_PASS", "HBM_STANDALONE_ARMOR_PROTECTION_PASS firstAid=$withFirstAidRuntime",
				"HBM_SECURITY_RECIPES_PASS", "HBM_ARMOR_INSERT_RECIPES_PASS", "HBM_INSERT_HAZARDS_PASS",
				"HBM_SECURITY_INSERT_PROTECTION_PASS firstAid=$withFirstAidRuntime",
				"HBM_EXPEDITION_LOOT_PASS", "HBM_EXPEDITION_PPE_PASS firstAid=$withFirstAidRuntime",
				"HBM_REMNANT_CRAFT_PASS", "HBM_REMNANT_PPE_PASS firstAid=$withFirstAidRuntime",
				"HBM_REMNANT_MELEE_RECIPE_PASS", "HBM_REMNANT_MELEE_PASS bothCombos=true heavy=true wall=true noReplay=true swapCancels=true uncharged=true",
				"HBM_NCR_ROCKET_RECIPES_PASS controller=true paidBatches=10",
				"HBM_NCR_ROCKET_INPUT_PASS", "HBM_NCR_ROCKET_IMPACT_PASS cartridges=5",
				"HBM_BISMUTH_RECIPES_PASS", "HBM_BISMUTH_PPE_PASS", "HBM_SUIT_DASH_PASS direction=3",
				"HBM_CLASSIC_ARMOR_RECIPES_PASS", "HBM_CLASSIC_ARMOR_PPE_PASS",
				"HBM_PROTECTIVE_PADS_PASS", "HBM_STATIC_PADS_PASS", "HBM_OBSIDIAN_CLADDING_PASS", "HBM_ARMOR_POLISH_PASS",
				"HBM_HELMET_OPTICS_PASS", "HBM_GAS_SENSOR_PASS",
				"HBM_ARMOR_SERVOS_PASS", "HBM_LIQUIDATOR_MEDAL_PASS",
				"HBM_MEDICAL_LOOT_PASS", "HBM_BANDAID_PASS firstAid=$withFirstAidRuntime", "HBM_ARMOR_SERUM_PASS",
				"HBM_REACTIVE_LOOT_PASS", "HBM_REACTIVE_IMPACT_PASS firstAid=$withFirstAidRuntime", "HBM_REACTIVE_CLEANSE_PASS",
				"HBM_DEFENSE_CRAFT_LOOT_PASS", "HBM_MERCURY_BOTTLE_PASS", "HBM_DEFENSE_IMPACT_PASS firstAid=$withFirstAidRuntime",
				"HBM_MASK_MAN_KEY_PASS", "HBM_MASK_MAN_SHOT_PASS", "HBM_WORM_PRIME_PROGRESSION_PASS", "HBM_WORM_PRIME_ENCOUNTER_PASS",
				"HBM_DNT_POWERED_SHIELD_PASS", "HBM_DNT_ROCKET_INTENT_PASS", "HBM_ALBION_SPARKTICLE_PASS realMultiblocks=30 paidShots=11")
				.all(gameTestEvidence::contains)) { "Missing successful PPE world tests: $gameTestLog" }
		val evidence = clientSmokeLog.readText()
		check(listOf("HBM_RESPIRATOR_CLIENT_PASS", "HBM_RESPIRATOR_VISOR_PASS", "HBM_PAA_CLIENT_PASS battlePieces=4 miningPieces=3 hasteSynced=true hasteExpires=true tooltips=8 sealStatus=true", "HBM_HEV_CLIENT_PASS", "HBM_SUIT_BATTERY_CLIENT_PASS", "HBM_ENVIRONMENT_CLIENT_PASS", "HBM_STEAMSUIT_CLIENT_PASS", "HBM_FAU_CLIENT_PASS", "HBM_TUNGSTEN_BEAM_CLIENT_PASS", "HBM_DEMON_CORE_CLIENT_PASS", "HBM_DIESELSUIT_CLIENT_PASS", "HBM_LUNAR_CLIENT_PASS",
			"HBM_LUNAR_WINGED_CLIENT_PASS", "HBM_ALBION_CLIENT_PASS", "HBM_MASK_MAN_CLIENT_PASS", "HBM_WORM_PRIME_CLIENT_PASS", "HBM_DNT_ROCKET_CLIENT_PASS", "HBM_EXPOSURE_CLIENT_PASS", "HBM_EUPHEMIUM_CLIENT_PASS", "HBM_FIRE_PROXIMITY_CLIENT_PASS fourWornPieces=true legacyLayers=true jei=$withJeiRuntime",
			"HBM_LEGACY_METAL_PPE_CLIENT_PASS wornSets=3 syncedBuffs=true mixedExpiry=true jei=$withJeiRuntime",
			"HBM_STANDALONE_HEADGEAR_CLIENT_PASS realKey=true wornObj=true movesLight=true cleansLight=true clientOnly=true maskJei=$withJeiRuntime",
			"HBM_ASH_GOGGLES_CLIENT_PASS localHaze=true caps=.95/.75/.25 wornModel=true jei=$withJeiRuntime",
			"HBM_BOXCARS_CLIENT_PASS rightClick=true slotSync=true crafted=true jei=$withJeiRuntime",
			"HBM_SPENT_FUEL_POOL_CLIENT_PASS opened=true dryLocked=true wetSynced=true recovered=true",
			"HBM_COMBINE_ROBES_CLIENT_PASS wornSets=2 buffsSynced=true realPillUse=true oneHeartSynced=true restored=true jei=$withJeiRuntime",
			"HBM_STANDALONE_ARMOR_CLIENT_PASS realEquip=true swapReturned=true originalWorn=true matchedTooltip=true jei=$withJeiRuntime",
			"HBM_SECURITY_INSERT_CLIENT_PASS realTableClicks=true wornSet=true remainingWearSynced=true speedRestored=true jei=$withJeiRuntime",
			"HBM_REMNANT_CLIENT_PASS originalWorn=8 variantMeshes=true paidOptics=true powerLoss=true jei=$withJeiRuntime",
			"HBM_REMNANT_MELEE_CLIENT_PASS realKeys=true serverHits=true modes=2 firstPersonMeshes=true heldRepeats=true jei=$withJeiRuntime",
			"HBM_NCR_ROCKET_CLIENT_PASS realKeys=2 ammoSync=true syncedModes=true legacyMesh=true recipesJei=$withJeiRuntime",
			"HBM_BISMUTH_CLIENT_PASS realDashKey=true authoritativeImpulse=true syncedHud=true originalMesh=true cloudSix=true jei=$withJeiRuntime",
			"HBM_CLASSIC_ARMOR_CLIENT_PASS wornPieces=12 originalMeshes=true syncedBuffs=true realVatsKey=true chargeLoss=true jei=$withJeiRuntime",
			"HBM_PROTECTIVE_MOD_CLIENT_PASS tableClicks=true staticChargeSynced=true tooltips=5 recipesJei=$withJeiRuntime",
			"HBM_HELMET_EQUIPMENT_CLIENT_PASS realOpticsKey=true renderedLightmap=true zeroChargeOff=true vanillaPotionPreserved=true personalSensorSound=true jei=$withJeiRuntime",
			"HBM_SERVO_MEDAL_CLIENT_PASS tableClicks=true wornBonusesSynced=true hudDoseSynced=true removalClears=true jei=$withJeiRuntime",
			"HBM_MEDICAL_ARMOR_CLIENT_PASS tableClicks=true poisonAndStrengthSynced=true removedStops=true tooltipModels=true jei=$withJeiRuntime",
			"HBM_REACTIVE_ARMOR_CLIENT_PASS fittedThree=true quartzDoseSynced=true cleansedEffectsSynced=true sourceAndEffects=true jei=$withJeiRuntime",
			"HBM_REACTIVE_DEFENSE_CLIENT_PASS realTank=true outputSynced=true armorTable=true attackerWitherSynced=true recipeInfo=$withJeiRuntime",
			"HBM_ARMOR_MAGNET_CLIENT_PASS tableClicks=true realToggleKey=true trackedPull=true disabledStable=true normalPickup=true jei=$withJeiRuntime",
			"HBM_EXPEDITION_CLIENT_PASS originalWorn=8 liveHud=true mixedRevoked=true realKey=true lootChestSynced=true")
			.all(evidence::contains)) { "Missing PPE client smoke evidence: $clientSmokeLog" }
		check(!withJeiRuntime || (evidence.contains("HBM_PAA_JEI_PASS exactSearch=4 visible=4") && evidence.contains("HBM_LUNAR_WINGED_JEI_PASS")
			&& evidence.contains("hbmBlastFurnace=true unquotedSearch=true setGuide=true")
			&& evidence.contains("HBM_DNT_METALLURGY_JEI_PASS") && evidence.contains("HBM_ACCELERATOR_FEEDSTOCK_JEI_PASS")
			&& evidence.contains("HBM_DNT_SINGULARITY_JEI_PASS")
			&& evidence.contains("HBM_WORM_PRIME_JEI_PASS")
			&& evidence.contains("HBM_ALBION_SPARKTICLE_JEI_PASS")
			&& evidence.contains("HBM_EXPOSURE_CLIENT_PASS rearPort=true powerSynced=true dosesSynced=true activeModel=true jei=true")
			&& evidence.contains("HBM_EUPHEMIUM_CLIENT_PASS fourWornPieces=true legacyTextures=true foodAndEffectsSynced=true craftingJei=true")
			&& evidence.contains("jeiRendered=true")
			&& evidence.contains("renderedJei=true"))) { "Missing PPE JEI lookup or rendered recipe evidence: $clientSmokeLog" }
		for (state in listOf("equipped", "optics", "warning", "jetpack")) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/hbm-lunar-$state.png")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) { "Missing fresh screenshot: $screenshot" }
		}
		for (state in listOf("equipped", "vats", "thermal", "refill")) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/hbm-dieselsuit-$state.png")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) { "Missing fresh screenshot: $screenshot" }
		}
		for (file in listOf("hbm-tungsten-beam.png") + if (withJeiRuntime) listOf("hbm-tungsten-beam-jei.png", "hbm-demon-core-jei.png", "hbm-albion-sparkticle-jei.png") else emptyList()) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/$file")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) { "Missing fresh screenshot: $screenshot" }
		}
		for (fixture in listOf("gas_mask_empty", "gas_mask", "gas_mask_m65", "gas_mask_mono", "gas_mask_olde", "hazmat_helmet_red", "hazmat_helmet_grey", "liquidator_helmet", "goggles", "attachment_mask", "attachment_mask_mono")) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/hbm-respirator-$fixture.png")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) { "Missing fresh screenshot: $screenshot" }
		}
		for (set in listOf("battle-hazmat", "mining")) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/hbm-paa-$set.png")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) { "Missing fresh screenshot: $screenshot" }
		}
		for (state in listOf("menu") + if (withJeiRuntime) listOf("jei") else emptyList()) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/hbm-exposure-chamber-$state.png")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) { "Missing fresh screenshot: $screenshot" }
			val bookScreenshot = clientSmokeDirectory.resolve("screenshots/hbm-boxcars-$state.png")
			check(bookScreenshot.isFile && bookScreenshot.length() > 0L && bookScreenshot.lastModified() >= clientSmokeRunStartedAt) { "Missing fresh screenshot: $bookScreenshot" }
		}
		for (suffix in listOf("") + if (withJeiRuntime) listOf("-jei") else emptyList()) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/hbm-euphemium-armor$suffix.png")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) { "Missing fresh screenshot: $screenshot" }
		}
		for (file in listOf("hbm-hev-equipped.png", "hbm-hev-hud.png", "hbm-suit-battery-pickup.png", "hbm-balls-o-tron-prime.png", "hbm-dnt-rocket-boots.png", "hbm-fire-proximity-armor.png", "hbm-ncr-ranged.png",
			"hbm-bismuth-dash.png", "hbm-bismuth-cloud.png",
			"hbm-classic-t51.png", "hbm-classic-ajr.png", "hbm-classic-ajro.png",
			"hbm-static-pads-armor-table.png",
			"hbm-helmet-optics-on.png", "hbm-helmet-optics-off.png",
			"hbm-servos-and-medal-table.png",
			"hbm-medical-armor-table.png",
			"hbm-reactive-armor-table.png",
			"hbm-mercury-bottle-tank.png",
			"hbm-armor-magnet-table.png",
			"hbm-cobalt-armor.png", "hbm-starmetal-armor.png", "hbm-schrabidium-armor.png", "hbm-mask-of-infamy.png", "hbm-no9-lamp.png",
			"hbm-ash-goggles-bare.png", "hbm-ash-goggles-filtered.png", "hbm-ash-goggles-worn.png", "hbm-spent-fuel-pool.png",
			"hbm-combine-armor.png", "hbm-digamma-robes.png", "hbm-ballistic-jacket.png",
			"hbm-ballistic-jacket-drift.png", "hbm-steel-armor.png", "hbm-security-insert-table.png", "hbm-security-armor.png",
			"hbm-taurun-armor.png", "hbm-trenchmaster-armor.png", "hbm-unlocked-red-room.png")) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/$file")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) { "Missing fresh screenshot: $screenshot" }
		}
		for (visor in listOf("standard", "worn", "m65", "goggles", "hazmat", "liquidator", "asbestos", "disabled")) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/hbm-visor-$visor.png")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) { "Missing fresh screenshot: $screenshot" }
		}
		for (state in listOf("equipped", "powered-dive", "unpowered-dive")) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/hbm-envsuit-$state.png")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) { "Missing fresh screenshot: $screenshot" }
		}
		for (state in listOf("equipped", "hud", "refill")) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/hbm-steamsuit-$state.png")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) { "Missing fresh screenshot: $screenshot" }
		}
		for (state in listOf("equipped", "thermal")) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/hbm-fau-$state.png")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) { "Missing fresh screenshot: $screenshot" }
		}
	}
}

tasks.register("verifyFluidAppearanceClient") {
	group = "verification"
	description = "Checks tanks and the actual JEI ingredient grid in a real client (use -Phbm.fluidAppearanceOnly=true -Phbm.jeiRuntime=true)"
	if (fluidAppearanceOnly) dependsOn("runClientSmoke")
	doLast {
		check(fluidAppearanceOnly) { "Set -Phbm.fluidAppearanceOnly=true -Phbm.jeiRuntime=true" }
		check(clientSmokeLog.isFile && clientSmokeLog.readText().contains("HBM_FLUID_APPEARANCE_CLIENT_PASS")) {
			"Client did not verify fluid appearance; see ${clientSmokeLog.absolutePath}"
		}
		for (name in listOf("hbm-fluid-appearance.png", "hbm-fluid-jei-grid.png")) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/$name")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) {
				"Missing fresh screenshot for $name"
			}
		}
	}
}

tasks.register("verifyTemplateFolderJeiClient") {
	group = "verification"
	description = "Verifies recipe focus and rendering in JEI (-Phbm.templateFolderJeiOnly=true -Phbm.jeiRuntime=true)"
	if (templateFolderJeiOnly) dependsOn("runClientSmoke")
	doLast {
		check(templateFolderJeiOnly) { "Set -Phbm.templateFolderJeiOnly=true -Phbm.jeiRuntime=true" }
		check(clientSmokeLog.isFile && clientSmokeLog.readText().contains("HBM_TEMPLATE_FOLDER_JEI_PASS")) {
			"Client did not verify the Template Folder in JEI; see ${clientSmokeLog.absolutePath}"
		}
		for (page in listOf("stamp", "assembly")) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/hbm-template-folder-$page-jei.png")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) {
				"Missing fresh JEI screenshot for Template Folder $page"
			}
		}
	}
}

tasks.register("verifyRbmkPolishClient") {
	group = "verification"
	description = "Checks RBMK rod assets, live controls, wall display, and animated caps (-Phbm.rbmkPolishOnly=true)"
	if (rbmkPolishOnly) dependsOn("runClientSmoke")
	doLast {
		check(rbmkPolishOnly) { "Set -Phbm.rbmkPolishOnly=true" }
		val log = clientSmokeLog.readText()
		for (marker in listOf("HBM_RBMK_ROD_PRESENTATION_PASS", "HBM_RBMK_CLIENT_SMOKE_PASS", "HBM_RBMK_CONSOLE_TELEMETRY_CLIENT_PASS", "HBM_RBMK_AUTO_CLIENT_SMOKE_PASS", "HBM_RBMK_WALL_DISPLAY_CLIENT_PASS", "HBM_RBMK_CONTROL_CAPS_CLIENT_PASS", "HBM_RBMK_RADIO_CLIENT_PASS", "HBM_RBMK_RADIO_CONTROLS_CLIENT_PASS", "HBM_RBMK_RADIO_READOUTS_CLIENT_PASS"))
			check(log.contains(marker)) { "Missing $marker in ${clientSmokeLog.absolutePath}" }
		for (name in listOf("hbm-rbmk-control.png", "hbm-rbmk-auto-control.png", "hbm-rbmk-console-telemetry.png", "hbm-rbmk-wall-display.png", "hbm-rbmk-control-caps-raised.png", "hbm-rbmk-control-caps-inserted.png", "hbm-rbmk-radio-gauge-menu.png", "hbm-rbmk-radio-gauge-world.png", "hbm-rbmk-radio-keypad-menu.png", "hbm-rbmk-radio-controls-world.png", "hbm-rbmk-readout-lamps.png", "hbm-rbmk-readouts-world.png")) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/$name")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) {
				"Missing fresh RBMK screenshot: $name"
			}
		}
	}
}

tasks.register("verifyLeviathanClient") {
	group = "verification"
	description = "Uses the physical Leviathan selector, runs the turbine and captures its world renderer"
	if (leviathanOnly) dependsOn("runClientSmoke")
	doLast {
		check(leviathanOnly) { "Set -Phbm.leviathanOnly=true -Phbm.gameTestNamespaces=hbm_m_extended" }
		check("HBM_LEVIATHAN_CLIENT_PASS" in clientSmokeLog.readText()) { "Leviathan client smoke did not finish: $clientSmokeLog" }
		for (scene in listOf("selector", "turbine", "buffered")) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/hbm-leviathan-$scene.png")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) {
				"Missing fresh Leviathan screenshot: $screenshot"
			}
		}
	}
}

tasks.register("verifyRbmkCraneClient") {
	group = "verification"
	description = "Operates the physical crane in an actual client and captures the live console and gantry"
	if (rbmkCraneOnly) dependsOn("runClientSmoke")
	doLast {
		check(rbmkCraneOnly) { "Set -Phbm.rbmkCraneOnly=true -Phbm.gameTestNamespaces=hbm_m_extended" }
		check("HBM_RBMK_CRANE_CLIENT_PASS" in clientSmokeLog.readText()) { "RBMK crane client smoke did not finish: $clientSmokeLog" }
		for (scene in listOf("controls", "world")) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/hbm-rbmk-crane-$scene.png")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) {
				"Missing fresh RBMK crane screenshot: $screenshot"
			}
		}
	}
}

tasks.register("verifyExtendedSiloClient") {
	group = "verification"
	description = "Runs the Extended Edition hatch and live launch sequence in a real Forge client"
	if (extendedSiloOnly) dependsOn("runClientSmoke")
	doLast {
		check(extendedSiloOnly) { "Set -Phbm.extendedSiloOnly=true -Phbm.gameTestNamespaces=hbm_m_extended" }
		check("HBM_EXTENDED_SILO_CLIENT_PASS" in clientSmokeLog.readText()) { "Extended silo client smoke did not finish: $clientSmokeLog" }
		for (name in listOf("hbm-silo-opening.png", "hbm-silo-clear-launch.png")) {
			val screenshot = clientSmokeDirectory.resolve("screenshots/$name")
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) {
				"Missing fresh silo screenshot: $screenshot"
			}
		}
	}
}

tasks.named("runRestartSmokePhase1") {
	dependsOn(syncGeneratedResourcesToBuild)
}

val verifyRestartSmokePhase1 by tasks.registering {
	group = "verification"
	description = "Creates persisted bomb, missile, orbital strike, Soyuz, satellite, and explosion state"
	dependsOn("runRestartSmokePhase1")
	doLast {
		check(restartSmokeLog.isFile) {
			"Restart smoke phase one did not create ${restartSmokeLog.absolutePath}"
		}
		val logText = restartSmokeLog.readText()
		val marker = if (dfcRestartOnly) "HBM_DFC_RESTART_PREPARED" else "HBM_RESTART_SMOKE_PHASE1_READY"
		check(logText.contains(marker)) {
			"Restart smoke phase one did not write $marker"
		}
		check(!logText.contains("Minecraft server has crashed", ignoreCase = true)) {
			"Dedicated server crashed during restart smoke phase one"
		}
	}
}

tasks.named("runRestartSmokePhase2") {
	dependsOn(verifyRestartSmokePhase1)
	doFirst {
		restartSmokeLog.delete()
	}
}

val verifyServerRestartPersistence by tasks.registering {
	group = "verification"
	description = "Stops and restarts a real server to verify bomb, missile, orbital, Soyuz, satellite, and explosion persistence"
	dependsOn("runRestartSmokePhase2")
	doLast {
		check(restartSmokeLog.isFile) {
			"Restart smoke phase two did not create ${restartSmokeLog.absolutePath}"
		}
		val logText = restartSmokeLog.readText()
		if (dfcRestartOnly) {
			check(logText.contains("HBM_DFC_RESTART_PASS")) { "Dark Fusion Core did not recover and resume a paid pulse across two JVMs" }
			check(!logText.contains("Minecraft server has crashed", ignoreCase = true)) { "Dedicated DFC restart smoke crashed" }
			return@doLast
		}
		check(logText.contains("HBM_RESTART_SMOKE_PHASE2_RECOVERED")) {
			"The restarted server did not recover every persisted state"
		}
		check(logText.contains("HBM_RESEARCH_RESTART_PASS")) {
			"Research reactor did not resume from disk after a server restart"
		}
		check(logText.contains("HBM_FACTORY_RESTART_PASS")) {
			"Chemical Factory lanes, power, coolant or orientation did not survive a real restart"
		}
		check(logText.contains("HBM_PWR_RESTART_PASS")) {
			"PWR vessel, fuel, coolant, ownership or thermal facility did not resume after a real restart"
		}
		check(logText.contains("HBM_PUREX_RESTART_PASS")) {
			"PUREX did not retain and complete paid isotope recovery or preserve paused fluid recovery across restart"
		}
		check(logText.contains("HBM_FRACTION_TOWER_RESTART_PASS")) { "Fraction tower stack did not retain its passive phase and exact coproducts across disk restart" }
		check(logText.contains("HBM_SILEX_FEL_RESTART_PASS")) { "Paid laser separation did not resume its solution, progress and cursor across disk restart" }
		check(logText.contains("HBM_INTAKE_RESTART_PASS")) { "Air intake did not retain partial output and finite energy across disk restart" }
		check(logText.contains("HBM_STORAGE_DRUM_RESTART_PASS")) { "Storage drum did not retain typed source, aging progress and exact coproducts across disk restart" }
		check(logText.contains("HBM_STEAM_FACILITY_RESTART_PASS")) { "Steam facilities did not retain stages, flywheel/FE and paid condensation across disk restart" }
		check(logText.contains("HBM_SOLAR_LARGE_RESTART_PASS")) { "Aimed solar links, tool selection and Large Turbine work did not survive disk restart" }
		check(logText.contains("HBM_WATZ_RESTART_PASS")) { "WATZ stacked fuel, coolant and physical pump state did not survive disk restart" }
		check(logText.contains("HBM_ROTARY_RESTART_PASS")) { "Rotary paid steam/fuel work and molten material did not survive disk restart" }
		check(logText.contains("HBM_SLOPPER_RESTART_PASS")) { "Ore Slopper paid work, exact source fractions and water/slop did not survive disk restart" }
		check(logText.contains("HBM_COMPRESSOR_RESTART_PASS")) { "Compressor paid native-pressure contents did not survive a real disk restart and complete the cold coolant chain" }
		check(logText.contains("HBM_FUSION_RESTART_PASS")) { "Fusion source facility did not cold-start, persist actual paid 99/100 progress and bonus, and resume without serialized ignition/plasma replay" }
		check(logText.contains("HBM_MHDT_RESTART_PASS")) { "MHD paid electricity/coolant did not survive two JVMs and resume only with a fresh source pulse" }
		check(logText.contains("HBM_PLASMA_FORGE_RESTART_PASS")) { "Plasma Forge paid96/100 work, isotope credit, inputs and source ignition did not resume exactly once across real JVMs" }
		check(logText.contains("HBM_SOLDERER_RESTART_PASS")) { "Solderer paid Quantum Computer work and retained energy did not resume exactly once across real JVMs" }
		check(logText.contains("HBM_PYROOVEN_RESTART_PASS")) { "Pyro Oven paid39/40 work and all coproducts did not survive a real JVM restart" }
		check(logText.contains("HBM_ICF_RESTART_PASS")) { "ICF physical lasers, finite fuel work, heat and coolant did not survive a real JVM restart without replaying saved optical pulses" }
		check(logText.contains("HBM_CHIMNEY_ASHPIT_RESTART_PASS")) { "Paid smoke clock and both ash coproduct residues did not survive a real JVM restart" }
		check(logText.contains("HBM_SOLIDIFIER_RESTART_PASS")) { "Solidifier paid99/100 work, retained fluid and finite electricity did not survive a real JVM restart" }
		check(logText.contains("HBM_SOLIDIFIER_FUEL_RESTART_PASS")) { "Trait-valued Solidifier kerosene work, exact source heat/quantity and final paid fuel output did not survive two actual JVMs without replay" }
		check(logText.contains("HBM_CRACKER_RESTART_PASS")) { "Source catalytic cracker's finite feed/steam, all coproducts and epoch fence did not survive two real JVMs without replay" }
		check(logText.contains("HBM_REFORMER_RESTART_PASS")) { "Catalytic Reformer must retain its paid energy/feed, reusable catalyst, all three coproducts and world-epoch fence across two real JVMs" }
		check(logText.contains("HBM_COKER_RESTART_PASS")) { "Thermal Coker must retain actual paid heat/work/fingerprint/epoch, complete only its finite source feed and recover both coke and liquid across two real JVMs" }
		check(logText.contains("HBM_PRESSURE_OIL_RESTART_PASS")) { "Vacuum/Hydro must persist real earned pressure, finite HE, catalyst and epoch checkpoints across two JVMs and recover all products without replay" }
		check(logText.contains("HBM_COKE_RESTART_PASS")) { "Coal/lignite coking must retain actual partially paid heat, both coproducts and process epochs across two real JVMs, recover through genuine ports and remain idle without replay" }
		check(logText.contains("HBM_FUSION_BREEDER_RESTART_PASS")) { "Fusion breeder did not retain paid strict-threshold neutron work and complete only one freshly paid epoch after restart" }
		check(logText.contains("HBM_COMBINATION_RESTART_PASS")) { "Combination oven paid heat work and finite exchanger supply did not survive two JVMs and finish exact calcium/CO2 without replay" }
		check(logText.contains("HBM_COMBINATION_FACILITY_RESTART_PASS")) { "All three full18-cell facilities must retain33provision faces, four slots, exclusive container baselines and their original finite work across actual JVMs" }
		check(logText.contains("HBM_ELECTRIC_HEATER_RESTART_PASS")) { "Finite native electricity, source heater state and both real thermal consumers must resume across two actual JVMs without heat/work replay" }
		check(logText.contains("HBM_SOLID_HEATER_RESTART_PASS")) { "Both solid-fuel source facilities must resume their exact combustion, ash and retained smoke state across actual JVMs and finish only genuinely paid consumer work" }
		check(logText.contains("HBM_SOLID_HEATER_PROFILE_RESTART_PASS")) { "An actual second JVM must honor changed heater settings without losing or rewriting previously paid burn/heat/ash state" }
		check(logText.contains("HBM_FRACTIONAL_MELT_RESTART_PASS")) { "Exact typed-fragment ninth-mB carry did not survive a real JVM restart without loss or replay" }
		check(logText.contains("HBM_WATZ_INCIDENT_RESTART_PASS")) { "WATZ failure claims did not resume without duplicated effects or recoverable inventory" }
		check(logText.contains("HBM_RESTART_SMOKE_PASS")) {
			"Recovered bomb, missile, orbital, Soyuz, satellite, or explosion work did not resume without duplication"
		}
		check(logText.contains("HBM_RBMK_RESTART_PASS")) {
			"Operating RBMK fuel, control rods and coolant did not survive restart"
		}
		check(logText.contains("HBM_RBMK_AUTO_RESTART_PASS")) {
			"Automatic RBMK settings or emergency-shutdown latch did not survive restart"
		}
		check(logText.contains("HBM_RBMK_COOLER_RESTART_PASS")) { "RBMK cooling requires eighty actually paid world epochs, exact full-output disk checkpoint and two new paid epochs after restart" }
		check(logText.contains("HBM_RBMK_HEATER_RESTART_PASS")) { "Naturally earned RBMK thermal fluid stock must persist across actual JVMs and resume without replay" }
		check(logText.contains("HBM_ZIRNOX_RESTART_PASS")) { "ZIRNOX must persist actually earned steam and finite fresh-fuel accounting across actual JVMs" }
		check(!logText.contains("Minecraft server has crashed", ignoreCase = true)) {
			"Dedicated server crashed during restart smoke phase two"
		}
	}
}

tasks.named("verifyModernization") {
	dependsOn(verifyServerRestartPersistence)
}

tasks.named("jar") {
	dependsOn(syncGeneratedResourcesToBuild)
}

// The generated resources are part of main's runtime output. Gradle 9 requires
// every consumer of that output to declare the producer explicitly, including
// Javadoc's resolved main classpath.
tasks.named("javadoc") {
	dependsOn(syncGeneratedResourcesToBuild)
}

tasks.register("verifyClientSmoke") {
	group = "verification"
	description = "Launches a real client, joins an integrated world, and verifies HBM sync"
	dependsOn("runClientSmoke")
	doLast {
		check(clientSmokeLog.isFile) { "Client smoke run did not create ${clientSmokeLog.absolutePath}" }
		// A run may cross midnight: Log4j rotates earlier success/sync markers
		// out of latest.log. Include only dated archives created during THIS run,
		// never old runs or debug archives that could yield a stale false pass.
		val rolledLogs = clientSmokeLog.parentFile.listFiles().orEmpty().filter {
			it.isFile && it.lastModified() >= clientSmokeRunStartedAt &&
				Regex("\\d{4}-\\d{2}-\\d{2}-\\d+\\.log\\.gz").matches(it.name)
		}.sortedBy { it.name }
		val logText = rolledLogs.joinToString("\n") {
			GZIPInputStream(it.inputStream()).bufferedReader().use { reader -> reader.readText() }
		} + "\n" + clientSmokeLog.readText()
		check(logText.contains("HBM_CLIENT_SMOKE_PASS")) {
			"Client did not complete the integrated-world HBM interaction"
		}
		check(logText.contains("HBM_BOMB_SCALED_MENU_PASS")) { "Scaled bomb menus must acknowledge physical pickup, return and server readiness" }
		check(logText.contains("HBM_MODULAR_MISSILE_ASSEMBLER_CLIENT_PASS") && logText.contains("HBM_MODULAR_MISSILE_PAD_CLIENT_PASS")) { "Modular missile clients must see the full assembler energy and valid liquid fuel gauges" }
		check(logText.contains("HBM_ICF_CLIENT_SMOKE_PASS") && logText.contains("HBM_ICF_ASSET_PASS")) { "Actual ICF/Pyro/Mixer paid client interactions or source assets were not verified" }
		// Readiness can be observed repeatedly while phase29 waits for earned soot;
		// it is not a click counter. Each single-use transition must still occur once.
		check(listOf(23,29,33).all { phase -> Regex("HBM_ICF_MENU_INTERACTION_ACK phase=$phase ").containsMatchIn(logText) }
			&& listOf(24,30,34).all { phase -> Regex("HBM_ICF_CLIENT_PHASE phase=$phase ").findAll(logText).count()==1 }) { "Both Pyro opens and the Mixer open require acknowledged facade/pose/empty-hand state followed by one actual single-use phase transition" }
		check(logText.contains("HBM_ASH_FACILITY_CLIENT_SMOKE_PASS") && logText.contains("HBM_ASH_FACILITY_ASSET_PASS")) { "Industrial chimney/ashpit must pass source assets, real finite paid thermal smoke, native transfer and actual take-only GUI recovery" }
		check(logText.contains("HBM_SOLIDIFIER_CLIENT_SMOKE_PASS") && logText.contains("HBM_SOLIDIFIER_ASSET_PASS")) { "Solidifier must pass original three-part rendering/artwork, finite paid WATZ conversion, backpressure and authenticated recovery" }
		check(logText.contains("HBM_CRACKER_CLIENT_PASS") && logText.contains("HBM_CRACKER_ASSET_PASS") && logText.contains("HBM_CRACKER_NATIVE_INVOICE")) { "Catalytic Cracker must use its original physical body/ports, actual finite native steam invoice, source assets, safe GUI recovery and earned cracked-oil-to-tar processing" }
		if(withJeiRuntime) check(logText.contains("HBM_CRACKER_JEI_PASS") && Regex("HBM_CRACKER_JEI_VIEWPORT_PASS").findAll(logText).count() == 12 && Regex("HBM_CRACKER_TEXT_PASS").findAll(logText).count() >= 2 && crackerJeiSmokeScreenshots.all { it.isFile }) { "Catalytic Cracker requires all twelve actual selected JEI draws, canonical fonts, contained full windows and fresh captures" }
		check(logText.contains("HBM_REFORMER_CLIENT_PASS") && logText.contains("HBM_REFORMER_ASSET_PASS") && logText.contains("HBM_REFORMER_CLIENT_INVOICE")) { "Catalytic Reformer must place its original body, genuinely craft and retain its catalyst, pay actual physical-port FE/native feed and recover earned output containers" }
		check(logText.contains("HBM_REFORMER_HUD_ISOLATION_PASS")) { "Reformer HUD must render in gameplay without leaking behind actual machine, selector or JEI screens" }
		check(logText.contains("HBM_REFORMER_PRODUCT_CONTAINER_ACK_PASS")) { "Reformer product recovery requires exact authoritative invoice and bounded independent client item/tank acknowledgements" }
		if(withJeiRuntime) check(logText.contains("HBM_REFORMER_JEI_PASS") && Regex("HBM_REFORMER_JEI_VIEWPORT_PASS").findAll(logText).count() == 9 && Regex("HBM_REFORMER_TEXT_PASS").findAll(logText).count() >= 2 && reformerJeiSmokeScreenshots.all { it.isFile }) { "Catalytic Reformer requires nine actual JEI draws, real translated fonts, actual draw-canvas bounds and fresh captures" }
		check(logText.contains("HBM_COKER_CLIENT_PASS") && logText.contains("HBM_COKER_ASSET_PASS") && logText.contains("HBM_COKER_CLIENT_INVOICE")) { "Coker must use its source body/artwork, finite actual thermal source/native feed, paired earned products, output recovery, real active-only smoke and screen-isolated HUD" }
		if(withJeiRuntime) check(logText.contains("HBM_COKER_JEI_PASS") && Regex("HBM_COKER_JEI_VIEWPORT_PASS").findAll(logText).count() == 33 && Regex("HBM_COKER_TEXT_PASS").findAll(logText).count() >= 2 && cokerJeiSmokeScreenshots.all { it.isFile }) { "Coker requires all thirty-three actual source recipe draws, canonical fonts, full-window/draw-canvas bounds and fresh captures" }
		if(withJeiRuntime) check(logText.contains("HBM_COKER_MIXER_FEEDSTOCK_JEI_PASS") && Regex("HBM_COKER_MIXER_JEI_VIEWPORT_PASS").findAll(logText).count() == 3 && Regex("HBM_COKER_MIXER_TEXT_PASS").findAll(logText).count() >= 2 && cokerMixerJeiSmokeScreenshots.all { it.isFile }) { "New egg/raw-fish/sunflower Mixer routes require actual ingredient shapes, no phantom fluids, canonical text and three rendered/captured JEI pages" }
		check(logText.contains("HBM_OIL_PROCESSING_CLIENT_PASS") && logText.contains("HBM_OIL_PROCESSING_CLIENT_INVOICE") && Regex("HBM_OIL_PROCESSING_ASSET_PASS").findAll(logText).count() == 2 && Regex("HBM_OIL_PROCESSING_GUI_PASS").findAll(logText).count() == 2) { "Vacuum/Hydro must pass original bodies/artwork, real compression/finite HE/native feeds, all products, pressure-safe recovery, source boiler audio and isolated HUD" }
		check(Regex("HBM_OIL_PLACEMENT_ACK_PASS").findAll(logText).count() == 2) { "Both real Survival placements require synchronized stone support and authoritative pose before their single placement click" }
		check(logText.contains("HBM_COKE_CLIENT_PASS") && logText.contains("HBM_COKE_CLIENT_INVOICE") && logText.contains("HBM_COKE_DERIVED_PLAN") && Regex("HBM_COKE_GUI_INPUT_PASS").findAll(logText).count() == 4 && Regex("HBM_COKE_ICON_PASS").findAll(logText).count() == 2) { "Four genuine coal/lignite gem/dust GUI routes must pay real source heat, retain coke and creosote, feed earned creosote into the actual Coker and preserve original item sprites" }
		check(Regex("HBM_COKE_PLACEMENT_ACK_PASS").findAll(logText).count() == 1) { "The downstream Coker requires both real placement contexts to acknowledge source geometry, support, authoritative pose and entity-free collision before its single Survival click" }
		check(logText.contains("HBM_COKE_COMBINATION_ICON_PASS")) { "The actual Combination Oven controller item vertices must fit a sixteen-pixel GUI slot as well as the two new coke sprites" }
		check(listOf("HBM_ELECTRIC_HEATER_CLIENT_PASS", "HBM_ELECTRIC_HEATER_PLACEMENT_PASS", "HBM_ELECTRIC_HEATER_ASSET_PASS", "HBM_ELECTRIC_HEATER_INVOICE_PASS", "HBM_ELECTRIC_HEATER_EFFECTS_PASS").all { logText.contains(it) } && Regex("HBM_ELECTRIC_HEATER_SETTING_ACK").findAll(logText).count()==11 && Regex("HBM_ELECTRIC_HEATER_TEXT_PASS").findAll(logText).count()==2 && electricHeaterScreenshots.all { it.isFile }) { "Original heater requires actual Survival placement, all eleven screwdriver states, finite4000FE conversion, bounded HUD and active-only hum/removal lifecycle" }
		check(listOf("LEGACY_BLOCKED", "LEGACY_CLIENT").all { logText.contains("HBM_ELECTRIC_HEATER_${it}_PASS") }) { "Recovery must stay inside one cell until explicit safe rebuild" }
		check(logText.contains("HBM_SOLID_HEATER_CLIENT_PASS") && Regex("HBM_SOLID_HEATER_PLACEMENT_PASS").findAll(logText).count()==2 && Regex("HBM_SOLID_HEATER_GUI_INPUT_ACK").findAll(logText).count()==2 && Regex("HBM_SOLID_HEATER_NATURAL_INVOICE").findAll(logText).count()==2 && Regex("HBM_SOLID_HEATER_ASH_INVENTORY_ACK").findAll(logText).count()==2 && solidHeaterScreenshots.all { it.isFile }) { "Both source fuel heaters must actually place, synchronize two-slot input/recovery and short-safe heat, naturally exhaust finite coal, deliver real consumer heat and recover earned ash" }
		check(Regex("HBM_SOLID_HEATER_ASSET_PASS").findAll(logText).count()==2 && Regex("HBM_SOLID_HEATER_GUI_TEXT_PASS").findAll(logText).count()==2 && Regex("HBM_SOLID_HEATER_LEGACY_PASS").findAll(logText).count()==2) { "Both source heaters require original bounded assets, canonical GUI text and real non-destructive legacy rebuild witnesses" }
		check(Regex("HBM_SOLID_HEATER_LEGACY_CAPTURE_SETTLED").findAll(logText).count()==2) { "Both legacy captures must wait for actual cleared consumer cells, source renderer frames, an empty render queue and naturally expired messages/particles" }
		check(listOf("LOGIN", "STALE_PACKET", "OVERCAP", "RESTORE", "CLIENT").all { logText.contains("HBM_SOLID_HEATER_PROFILE_${it}_PASS") }
			&& listOf("initial", "live").all { stage -> logText.contains("HBM_SOLID_HEATER_PROFILE_PACKET_ACK stage=$stage ") }) { "Live profiles require actual config packet receipts, integrated-server stale-packet rejection, retained paid over-cap state and complete settings/player restoration" }
		if (withJeiRuntime) check(listOf("CATALOG", "JEI", "STABLE_CATALOG").all { logText.contains("HBM_SOLID_HEATER_PROFILE_${it}_PASS") }) { "Live settings must update real JEI quotes and outputs without a RecipeManager change or repeated unchanged-catalog rebuilds" }
		check((solidHeaterProfileScreenshots + if (withJeiRuntime) solidHeaterProfileJeiScreenshots else emptyList()).all { it.isFile && it.length()>0L && it.lastModified()>=clientSmokeRunStartedAt }) { "Live profile evidence requires fresh pre-change/over-cap GUIs and six actual selected JEI pages when installed" }
		if (withJeiRuntime) {
			val sourceFuelText = logText.substringBefore("HBM_SOLID_HEATER_JEI_PASS")
			val liveFuelText = logText.substringAfter("HBM_SOLID_HEATER_JEI_PASS").substringBefore("HBM_SOLID_HEATER_PROFILE_JEI_PASS")
			check(logText.contains("HBM_SOLID_HEATER_JEI_PASS") &&
				Regex("HBM_SOLID_HEATER_JEI_TEXT_PASS").findAll(logText).count()==4 &&
				listOf("en_us", "ru_ru").all { locale ->
					val marker = Regex("HBM_SOLID_HEATER_JEI_TEXT_PASS locale=$locale ")
					marker.findAll(sourceFuelText).count()==1 && marker.findAll(liveFuelText).count()==1
				} && solidHeaterJeiScreenshots.all { it.isFile }) {
				"Default and live-profile fuel quotes each require one EN/RU text proof, bounded selected JEI pages and thirty-six fresh source captures"
			}
		}
		check((solidHeaterScreenshots + if (withJeiRuntime) solidHeaterJeiScreenshots else emptyList()).all { it.isFile && it.length()>0L && it.lastModified()>=clientSmokeRunStartedAt }) { "Solid heater evidence must contain eight fresh nonempty machine captures and, with JEI, thirty-six fresh fuel pages from this actual client run" }
		if (withJeiRuntime) check(listOf("ANVIL_VIEWPORT", "ANVIL_JEI").all { logText.contains("HBM_ELECTRIC_HEATER_${it}_PASS") }) { "The actual selected anvil JEI page must draw every counted source alternative inside the viewport" }
		check(logText.contains("HBM_SELECTOR_INTENT_CLIENT_PASS") && Regex("HBM_SELECTOR_NO_EDIT_PASS").findAll(logText).count() == 6 && Regex("HBM_SELECTOR_EDIT_ACK").findAll(logText).count() == 9 && selectorIntentSmokeScreenshots.all { it.isFile }) { "Untouched stale selectors must submit nothing; real edits must submit once and preserve other factory lanes" }
		check(listOf("HBM_COMBINATION_FACILITY_CLIENT_PASS", "HBM_COMBINATION_PLACEMENT_PASS", "HBM_COMBINATION_ASSET_PASS", "HBM_COMBINATION_BACKPRESSURE_PASS", "HBM_COMBINATION_CONTAINER_PASS", "HBM_COMBINATION_OPTIONAL_CLIENT_PASS", "HBM_COMBINATION_EFFECTS_PASS", "HBM_COMBINATION_THERMAL_INVOICE").all { logText.contains(it) } && combinationFacilityScreenshots.all { it.isFile }) { "The original18-cell/four-slot Combination facility must earn and recover a real16k barrel plus item-only/fluid-only products, pay680kTU and actually draw/stop its original effects" }
		if(withJeiRuntime) check(logText.contains("HBM_COMBINATION_SOURCE_JEI_PASS") && Regex("HBM_COMBINATION_JEI_VIEWPORT_PASS").findAll(logText).count() == 53 && Regex("HBM_COMBINATION_JEI_TEXT_PASS").findAll(logText).count() == 2 && combinationSourceJeiScreenshots.all { it.isFile }) { "All53 source Combination JEI pages must draw their genuine optional outputs and fit the whole viewport in canonical EN/RU" }
		check(Regex("HBM_COKE_INVENTORY_ACK_PASS").findAll(logText).count() == 9) { "All four coke input clicks, four Combination recoveries and the Coker recovery require exact authoritative server acknowledgements, not predicted client slots" }
		if(withJeiRuntime) check(logText.contains("HBM_COKE_JEI_PASS") && Regex("HBM_COKE_JEI_VIEWPORT_PASS").findAll(logText).count() == 4 && Regex("HBM_COKE_TEXT_PASS").findAll(logText).count() == 2 && cokeJeiSmokeScreenshots.all { it.isFile }) { "All four source coke JEI pages must render true item plus fluid OUTPUTS and thermal work, fit complete windows/canvas and pass canonical EN/RU fonts" }
		check(Regex("HBM_OIL_HUD_LAYOUT_PASS").findAll(logText).count() == 2 && listOf("vacuum_distill", "hydrotreater").all { logText.contains("HBM_OIL_HUD_BOUNDS_PASS kind=$it ") }) { "Oil HUD must fit all eight worst-filled profiles in canonical EN/RU and both actual gameplay draws above the bottom sixty pixels reserved for vanilla survival HUD" }
		if(withJeiRuntime) check(logText.contains("HBM_OIL_PROCESSING_JEI_PASS") && Regex("HBM_OIL_PROCESSING_JEI_VIEWPORT_PASS").findAll(logText).count() == 8 && Regex("HBM_OIL_PROCESSING_TEXT_PASS").findAll(logText).count() >= 2 && oilProcessingJeiSmokeScreenshots.all { it.isFile }) { "Both Vacuum and all six Hydro rows require actual selected JEI draws, canonical fonts, full-window/canvas bounds and fresh captures" }
		if(withJeiRuntime) check(logText.contains("HBM_OIL_MIXER_JEI_PASS") && Regex("HBM_OIL_MIXER_JEI_VIEWPORT_PASS").findAll(logText).count() == 3 && Regex("HBM_OIL_MIXER_TEXT_PASS").findAll(logText).count() >= 2 && oilMixerJeiSmokeScreenshots.all { it.isFile }) { "Restored900:100 diesel blends and wood-ash/vanilla-water lye need three real selected Mixer JEI pages without phantom ingredients" }
		check(logText.contains("HBM_SOLIDIFIER_COMPLETION_CLIENT_PASS") && logText.contains("HBM_SOLIDIFIER_COMPLETION_ASSET_PASS") && Regex("HBM_SOLIDIFIER_RESTORED_ROUTE_PASS").findAll(logText).count() == 11 && Regex("HBM_SOLIDIFIER_GUI_RECOVERY_ACK").findAll(logText).count() == 9) { "Completed Solidifier catalog must earn all eleven restored witness outputs, acknowledge nine authoritative GUI recoveries, place falling Oil Sand, mix earned tar and burn both actual earned fuels" }
		if(withJeiRuntime) {
			// The shared window probe also runs once with no selected recipe.
			// Count only the eight specific pages that really drew, not that
			// earlier generic viewport check (selected=null, frames=0).
			val expectedPages = setOf("mercury", "slop", "oil", "crackoil", "woodoil", "lubricant", "kerosene", "balefire")
			val renderedPages = Regex("HBM_SOLIDIFIER_COMPLETION_JEI_VIEWPORT_PASS selected=hbm_m:solidification/([a-z_]+) bounds=\\S+ actualDrawFrames=(\\d+)")
				.findAll(logText).filter { it.groupValues[2].toInt() >= 2 }.map { it.groupValues[1] }.toList()
			check(logText.contains("HBM_SOLIDIFIER_COMPLETION_JEI_PASS") && renderedPages.size == expectedPages.size && renderedPages.toSet() == expectedPages && solidifierCompletionJeiSmokeScreenshots.all { it.isFile }) { "Completed Solidifier catalog must pass canonical fonts, eight actual selected pages and whole-window bounds" }
		}
		if(withJeiRuntime) check(logText.contains("HBM_ASH_FACILITY_JEI_PASS") && clientSmokeDirectory.resolve("screenshots/hbm-ash-capture-jei.png").isFile) { "Ash capture must pass canonical fonts, actual selected draws and whole-window JEI bounds" }
		if(withJeiRuntime) check(logText.contains("HBM_SOLIDIFIER_JEI_PASS") && clientSmokeDirectory.resolve("screenshots/hbm-solidifier-jei.png").isFile) { "Solidifier must expose only real bound production recipes and pass actual JEI draw/font/window checks" }
		check(logText.contains("HBM_PYRO_SOUND_CLIENT_PASS")) { "Pyro processing loop must be observed active in the real SoundManager and stop when idle" }
		check(logText.contains("HBM_MIXER_CLIENT_OUTPUT_FRAME_PASS")) { "Mixer earned output screenshot must wait for actual settled post-output GUI frames" }
		check(logText.contains("HBM_MIXER_ARTWORK_FRAME_PASS")) { "Mixer actual retained PNG bevels must contain all assigned fluid and item draw rectangles" }
		if(withJeiRuntime) check(logText.contains("HBM_ICF_JEI_PASS") && Regex("HBM_ICF_JEI_TEXT_PASS").findAll(logText).count() >= 2 && Regex("HBM_ICF_JEI_VIEWPORT_PASS").findAll(logText).count() >= 4) { "ICF source recipes must pass actual draws, both canonical languages and four whole-window viewport checks" }
		if(withJeiRuntime) check(Regex("HBM_ICF_GUI_TEXT_PASS").findAll(logText).count() >= 2) { "ICF title and worst-valid-count physical-port HUD must fit both canonical languages" }

		check(logText.contains("HBM_RBMK_CLIENT_SMOKE_PASS") && logText.contains("HBM_RBMK_CONSOLE_TELEMETRY_CLIENT_PASS")) {
			"Client did not render and interact with the RBMK reactor menus and receive periodic console telemetry"
		}
		check(logText.contains("HBM_RBMK_AUTO_CLIENT_SMOKE_PASS")) {
			"Client did not configure, SCRAM and resume automatic RBMK control through its GUI"
		}
		check(logText.contains("HBM_RBMK_COOLER_CLIENT_PASS") && logText.contains("HBM_RBMK_COOLER_CLIENT_INVOICE_PASS")) { "RBMK cooler must open from its real upper column, synchronize coolant/heat, hold full output and recover actual warm coolant" }
		check(logText.contains("HBM_RBMK_HEATER_CLIENT_PASS") && logText.contains("HBM_RBMK_HEATER_CLIENT_INVOICE_PASS")) { "RBMK heater must cold-start naturally and support actual GUI, finite fluid recovery and server-authoritative controls" }
		check(logText.contains("HBM_ZIRNOX_CLIENT_PASS")) { "ZIRNOX requires real client interaction with a naturally powered finite-fuel facility" }
		check(logText.contains("HBM_ZIRNOX_IDLE_EXTERNAL_SYNC_PASS")) { "Stopped ZIRNOX must deliver isolated native and Forge fills to the client without reactor activity masking stale gauges" }
		check(logText.contains("HBM_ZIRNOX_SCALED_INPUT_PASS")) { "ZIRNOX artwork must fit the actual viewport and scaled mouse pickup/putback must reach the authoritative slot" }
		check(logText.contains("HBM_RESEARCH_CLIENT_SMOKE_PASS")) {
			"Client did not render and interact with the research reactor"
		}
		check(logText.contains("HBM_CHEMICAL_CLIENT_SMOKE_PASS")) {
			"Client did not render the chemical plant GUI, open its recipe selector and process crude oil"
		}
		check(logText.contains("HBM_FACTORY_CLIENT_SMOKE_PASS")) {
			"Client did not exercise the Chemical Factory, its selector, model animation and sound"
		}
		check(logText.contains("HBM_PWR_CLIENT_SMOKE_PASS")) {
			"Client did not exercise PWR control, 45 fuel models, heat exchanger configuration and the boiler menu"
		}
		check(logText.contains("HBM_GAS_CENTRIFUGE_CLIENT_SMOKE_PASS")) {
			"Client did not exercise gas-centrifuge recovery controls, Forge tank access and icon bounds"
		}
		check(logText.contains("HBM_PUREX_CLIENT_SMOKE_PASS")) {
			"PUREX did not render its model/menu, synchronize telemetry or complete paid reprocessing through real controls"
		}
		if (withJeiRuntime) check(logText.contains("HBM_PUREX_JEI_SMOKE_PASS")) { "PUREX recipes did not render in JEI" }
		check(logText.contains("HBM_FRACTION_TOWER_CLIENT_SMOKE_PASS")) { "Fraction tower did not render and process distilled kerosene through actual controls" }
		if (withJeiRuntime) check(logText.contains("HBM_FRACTION_TOWER_JEI_SMOKE_PASS")) { "Fraction tower recipes did not render in JEI" }
		check(logText.contains("HBM_SILEX_FEL_CLIENT_SMOKE_PASS")) { "SILEX/FEL did not render and complete real paid separation through actual controls" }
		check(logText.contains("HBM_INTAKE_CLIENT_SMOKE_PASS")) { "Air intake did not render and export finite paid atmospheric air" }
		check(logText.contains("HBM_STORAGE_DRUM_CLIENT_SMOKE_PASS")) { "Storage drum did not render its original model/menu and complete conserved typed waste aging" }
		check(logText.contains("HBM_STEAM_FACILITY_CLIENT_SMOKE_PASS")) { "Steam facility did not render original animated models/menus and complete conserved paid processing" }
		check(logText.contains("HBM_STEAM_IDLE_CONDENSER_SYNC_PASS")) { "Idle powered condenser did not synchronize incoming energy without a processing tick" }
		check(logText.contains("HBM_STEAM_FACILITY_HUD_SMOKE_PASS")) { "Actual condenser-part crosshair did not display controller telemetry" }
		check(logText.contains("HBM_SOLAR_LARGE_CLIENT_SMOKE_PASS")) { "Aimed solar collection and Large Turbine did not render and process real finite water/steam" }
		check(logText.contains("HBM_WATZ_CLIENT_SMOKE_PASS")) { "WATZ did not physically form, operate a real two-segment coolant stack and safely recover fuel through its original menus" }
		check(logText.contains("HBM_WATZ_LIGHTING_SMOKE_PASS")) { "Hidden WATZ assembly cells still shadow the original shell instead of passing exterior skylight" }
		check(logText.contains("HBM_ROTARY_CLIENT_SMOKE_PASS")) { "Rotary did not render, process a real source bill and cast two actual ingots" }
		check(logText.contains("HBM_ORE_SLOPPER_CLIENT_SMOKE_PASS")) { "Ore Slopper did not form its original body, consume real density ore and produce conserved outputs" }
		check(logText.contains("HBM_COMPRESSOR_CLIENT_SMOKE_PASS")) { "Two original Compressors did not process finite power and preserve actual native pressure through pipes and controls" }
		check(logText.contains("HBM_FUSION_CLIENT_SMOKE_PASS")) { "Original fusion construction, controls, paid cold ignition, animations, audio and steam-to-FE loop did not pass actual client interaction" }
		check(logText.contains("HBM_FUSION_CONVERSION_CLIENT_SMOKE_PASS")) { "Actual MHD generation, conserved coolant/FE and both neutron breeding modes did not pass client interaction" }
		check(logText.contains("HBM_FUSION_CONVERSION_ASSET_PASS")) { "MHD/Breeder original meshes, unchanged GUI and distinct material palette failed asset verification" }
		check(logText.contains("HBM_PLASMA_FORGE_CLIENT_SMOKE_PASS") && logText.contains("HBM_PLASMA_FORGE_INVOICES")) { "Actual paid Plasma Forge welds, live plasma forwarding and source Solderer Quantum Computer did not pass client interaction" }
		check(logText.contains("HBM_PLASMA_FORGE_ASSET_PASS")) { "Original Plasma Forge mesh groups, unchanged GUI, item bounds or material sprites failed actual asset checks" }
		if(withJeiRuntime) check(logText.contains("HBM_PLASMA_FORGE_JEI_PASS") && Regex("HBM_PLASMA_FORGE_JEI_VIEWPORT_PASS").findAll(logText).count() >= 3 && Regex("HBM_PLASMA_FORGE_JEI_TEXT_PASS").findAll(logText).count() >= 2) { "Plasma Forge source bills or Solderer fluid/power counts did not fit actual JEI/canonical language bounds" }
		if(withJeiRuntime) check(logText.contains("HBM_FUSION_CONVERSION_JEI_PASS")) { "MHD/Breeder live-source rules were not shown in actual JEI" }
		if(withJeiRuntime) check(Regex("HBM_FUSION_CONVERSION_JEI_VIEWPORT_PASS").findAll(logText).count() >= 3 && Regex("HBM_FUSION_CONVERSION_JEI_TEXT_PASS").findAll(logText).count() >= 2) { "Actual MHD/Breeder JEI windows or canonical-language notes escape the viewport" }
		check(logText.contains("HBM_FUSION_SURVIVAL_PLACEMENT_PASS")) { "Fusion client fixture did not prove actual Survival mode and consumption of its core, raw coil and five attachment items" }
		check(logText.contains("HBM_FUSION_SELECTOR_RENDER_PASS")) { "Fusion selector screenshot was not taken after an actual completed screen render" }
		check(logText.contains("HBM_FUSION_ASSET_SMOKE_PASS")) { "Fusion source GUI hashes, mesh item bounds and material palettes were not verified" }
		if (withJeiRuntime) check(logText.contains("HBM_FUSION_JEI_SMOKE_PASS") && logText.contains("HBM_FUSION_JEI_TEXT_BOUNDS_PASS")) { "Fusion recipes/boiler/exact BSCCO did not render truthful bounded recipes" }
		if (withJeiRuntime) check(Regex("HBM_FUSION_JEI_VIEWPORT_PASS").findAll(logText).count() >= 4) { "All four actual Fusion/Ca JEI windows must fit the minimum viewport" }
		if (withJeiRuntime) check(Regex("HBM_FUSION_OVEN_JEI_TEXT_BOUNDS_PASS").findAll(logText).count() >= 2) { "Calcium oven heat-work/gas instructions must fit in both canonical languages" }
		if (withJeiRuntime) check(logText.contains("HBM_COMPRESSOR_JEI_SMOKE_PASS")) { "Compressor pressure-aware recipes did not render or resolve by actual ingredient focus" }
		if (withJeiRuntime) check(Regex("HBM_COMPRESSOR_JEI_VIEWPORT_PASS").findAll(logText).count() >= 2) { "Both actual Compressor JEI pressure pages must fit the minimum viewport" }
		check(logText.contains("HBM_BEDROCK_FRAGMENT_PALETTE_SMOKE_PASS")) { "A genuine typed bedrock fragment has a missing model, incorrect source palette or malformed inventory icon" }
		if (withJeiRuntime) check(logText.contains("HBM_ORE_SLOPPER_JEI_SMOKE_PASS")) { "JEI did not explain real source-density Slopper processing and exact fragment smelting" }
		if (withJeiRuntime) check(Regex("HBM_ORE_PROCESSING_JEI_VIEWPORT_PASS").findAll(logText).count() >= 2) { "Actual Slopper and exact-smelting JEI windows were not both checked inside the minimum viewport" }
		if (withJeiRuntime) check(logText.contains("HBM_ROTARY_JEI_SMOKE_PASS")) { "Rotary molten output did not connect to reusable basin casting in JEI" }
		check(logText.contains("HBM_WATZ_PALETTE_SMOKE_PASS")) { "WATZ fresh/spent fuel sprites did not preserve all24 original two-endpoint palettes and alpha" }
		if (withJeiRuntime) check(logText.contains("HBM_SILEX_JEI_SMOKE_PASS")) { "Weighted SILEX recipes did not render in JEI" }
		if (withJeiRuntime) check(logText.contains("HBM_RBMK_FUEL_CYCLE_JEI_SMOKE_PASS")) { "Stateful RBMK recovery did not render all provenance/burnup/Xe alternatives in JEI" }
		if (withJeiRuntime) check(logText.contains("HBM_STORAGE_DRUM_JEI_SMOKE_PASS")) { "Storage drum aging recipes did not render all exact source/product pairs in JEI" }
		if (withJeiRuntime) check(logText.contains("HBM_STEAM_FACILITY_JEI_SMOKE_PASS")) { "Steam facility stage ratios and exact power bills did not render in JEI" }
		if (withJeiRuntime) check(logText.contains("HBM_SOLAR_LARGE_JEI_SMOKE_PASS")) { "Solar source prerequisites and Large Turbine cooling stages did not render in JEI" }
		if (withJeiRuntime) check(logText.contains("HBM_WATZ_JEI_SMOKE_PASS")) { "WATZ did not show all12 kind-preserving pellet conversions and truthful hot-coolant instructions in JEI" }
		for (screenshot in reactorChemicalSmokeScreenshots + if (withJeiRuntime) listOf(chemicalJeiSmokeScreenshot, purexJeiSmokeScreenshot, fractionJeiSmokeScreenshot, silexJeiSmokeScreenshot, fuelCycleJeiSmokeScreenshot, storageDrumJeiSmokeScreenshot, steamFacilityJeiSmokeScreenshot, solarLargeJeiSmokeScreenshot, watzJeiSmokeScreenshot, rotaryJeiSmokeScreenshot, rotaryCastingJeiSmokeScreenshot, oreSlopperJeiSmokeScreenshot, bedrockSmeltingJeiSmokeScreenshot) + compressorJeiSmokeScreenshots + fusionJeiSmokeScreenshots + fusionConversionJeiSmokeScreenshots + plasmaForgeJeiSmokeScreenshots + icfJeiSmokeScreenshots else emptyList()) {
			check(screenshot.isFile && screenshot.length() > 0L && screenshot.lastModified() >= clientSmokeRunStartedAt) {
				"Client did not save a fresh reactor/chemical-plant screenshot: ${screenshot.absolutePath}"
			}
		}
		check(logText.contains("HBM_ARMOR_CLIENT_SMOKE_PASS sets=5 slots=20")) {
			"Client did not render all five usable power armor sets"
		}
		check(logText.contains("missileAssemblerInteraction=true")) {
			"Client did not open and start the exact size-15 N2 build through the missile assembler GUI"
		}
		if (withJeiRuntime) {
			check(logText.contains("HBM_CHEMICAL_JEI_SMOKE_PASS")) {
				"Client did not render the chemical plant recipe and catalyst icon in JEI"
			}
			check(logText.contains("HBM_ACIDIZER_JEI_SMOKE_PASS")) {
				"Client did not inspect and render the usable plutonium Acidizer recipe in JEI"
			}
			check(Regex("HBM_JEI_RUNTIME_SYNC anvil=\\d+ assembler=[1-9]\\d* chemical=[1-9]\\d* press=[1-9]\\d* shredder=[1-9]\\d* blast=[1-9]\\d*")
					.containsMatchIn(logText)) {
				"JEI loaded, but the post-login HBM machine recipe synchronization did not populate every datapack category"
			}
		}
		check(logText.contains(
			"bombModels=11 missileModels=30 missilePartModels=117 customItemRendered=true " +
					"launchPadSync=true missileEntity=true missileTrack=true " +
					"customMissileRendered=true satelliteModels=13 soyuzLauncherSync=true " +
						"soyuzEntity=true soyuzRendered=true soyuzCountdownLoop=true " +
						"tsarComponentOverlays=true tsarFissionBadge=true tsarFusionBadge=true " +
						"tsarGuiScreenshot=true " +
						"soyuzMenuInteraction=true soyuzGuiScreenshot=true " +
						"soyuzCapsuleMenuInteraction=true nuclearFlash=true " +
						"sirenLoop=true screenshot=true bombGuiScreenshot=true " +
						"missileDefinitions=122 renderedWorldTicks="
		)) {
			"Client did not render and observe the complete bomb/missile/Soyuz smoke-test surface"
		}
		check(clientSmokeScreenshot.isFile && clientSmokeScreenshot.length() > 0L) {
			"Client smoke gallery screenshot was not written to ${clientSmokeScreenshot.absolutePath}"
		}
		check(clientSmokeBombGuiScreenshot.isFile && clientSmokeBombGuiScreenshot.length() > 0L) {
			"Client smoke bomb-GUI screenshot was not written to ${clientSmokeBombGuiScreenshot.absolutePath}"
		}
		check(clientSmokeTsarGuiScreenshot.isFile && clientSmokeTsarGuiScreenshot.length() > 0L) {
			"Client smoke Tsar-GUI screenshot was not written to ${clientSmokeTsarGuiScreenshot.absolutePath}"
		}
		check(clientSmokeSoyuzGuiScreenshot.isFile && clientSmokeSoyuzGuiScreenshot.length() > 0L) {
			"Client smoke Soyuz-GUI screenshot was not written to ${clientSmokeSoyuzGuiScreenshot.absolutePath}"
		}
		check(clientSmokeNuclearFlashScreenshot.isFile && clientSmokeNuclearFlashScreenshot.length() > 0L) {
			"Client smoke nuclear-flash screenshot was not written to ${clientSmokeNuclearFlashScreenshot.absolutePath}"
		}
		val flashImage = javax.imageio.ImageIO.read(clientSmokeNuclearFlashScreenshot)
		check(flashImage != null) { "Client smoke nuclear-flash screenshot is not a readable image" }
		var sampledPixels = 0
		var whitePixels = 0
		val sampleStepX = maxOf(1, flashImage.width / 32)
		val sampleStepY = maxOf(1, flashImage.height / 18)
		for (y in 0 until flashImage.height step sampleStepY) {
			for (x in 0 until flashImage.width step sampleStepX) {
				val rgb = flashImage.getRGB(x, y)
				val red = rgb shr 16 and 0xFF
				val green = rgb shr 8 and 0xFF
				val blue = rgb and 0xFF
				sampledPixels++
				if (red >= 245 && green >= 245 && blue >= 245) whitePixels++
			}
		}
		check(whitePixels == sampledPixels) {
			"Nuclear-flash screenshot was not full-screen white: $whitePixels/$sampledPixels sampled pixels"
		}
		check(!logText.contains("Minecraft has crashed", ignoreCase = true)) {
			"Minecraft reported a crash during the client smoke run"
		}
		check(!logText.contains("Unknown recipe category: hbm_m:")) {
			"HBM machine recipes leaked into the vanilla recipe book"
		}
		check(!logText.contains("Invalid path in pack: hbm_m:")) {
			"The HBM resource pack contains an illegal resource path"
		}
		check(!logText.contains("Missing textures in model hbm_m:mp_")) {
			"At least one physical custom-missile part baked with a missing atlas texture"
		}
		check(!logText.contains("Key mapping key.hbm_m.") || !logText.contains("registered after event")) {
			"An HBM key mapping was registered after Forge's registration event"
		}
	}
}

tasks.withType<JavaCompile>().configureEach { options.encoding = "UTF-8" }
tasks.withType<Test>().configureEach { useJUnitPlatform() }

stonecutter {
}
