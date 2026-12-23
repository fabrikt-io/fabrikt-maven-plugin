package io.fabrikt.maven;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MavenPluginIntegrationTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void generatesAndCompilesMultipleExecutionsWithSharedConfigurationAndOverrides() throws Exception {
        Path project = copyProject("multiple-executions");

        MavenResult result = runMaven(project, "clean", "compile");

        assertThat(result.exitCode()).as(result.output()).isZero();
        Path customer = find(project.resolve("target/generated-sources"), "Customer.kt");
        Path order = find(project.resolve("target/generated-sources"), "Order.kt");
        assertThat(Files.readString(customer)).contains("jakarta.validation.constraints.NotNull");
        assertThat(Files.readString(order)).doesNotContain("validation.constraints.NotNull");
        assertThat(find(project.resolve("target/classes"), "Customer.class")).exists();
        assertThat(find(project.resolve("target/classes"), "Order.class")).exists();
    }

    @Test
    void generatesModelsFromNestedJsonSchema() throws Exception {
        Path project = copyProject("json-schema");

        MavenResult result = runMaven(project, "clean", "compile");

        assertThat(result.exitCode()).as(result.output()).isZero();
        Path generatedModel = find(project.resolve("target/generated-sources"), "InventoryRecord.kt");
        assertThat(Files.readString(generatedModel))
                .contains(
                        "package com.example.inventory",
                        "import java.lang.Deprecated",
                        "import javax.`annotation`.processing.Generated",
                        "@Deprecated",
                        "@Generated(",
                        "val id:");
        assertThat(find(project.resolve("target/classes"), "InventoryRecord.class")).exists();
    }

    @Test
    void supportsFabrikt28Options() throws Exception {
        Path project = copyProject("fabrikt-28-1-options");

        MavenResult result = runMaven(project, "clean", "generate-sources");

        assertThat(result.exitCode()).as(result.output()).isZero();

        Path generatedSources = project.resolve("target/generated-sources");
        assertThat(Files.readString(find(generatedSources, "PetRequest.kt")))
                .contains("val secret:")
                .doesNotContain("val id:");
        assertThat(Files.readString(find(generatedSources, "PetResponse.kt")))
                .contains("val id:")
                .doesNotContain("val secret:");
        assertThat(Files.readString(find(generatedSources, "AComposite.kt")))
                .contains("internal interface AComposite", "val id:");
        assertThat(Files.readString(find(generatedSources, "B.kt")))
                .contains("internal data class B(", ") : AComposite");
        assertThat(Files.readString(find(generatedSources, "Parent.kt")))
                .contains("internal open class Parent(");
        assertThat(Files.readString(find(generatedSources, "Child.kt")))
                .contains("internal data class Child(", ") : Parent(");
        assertThat(Files.readString(find(generatedSources, "ApiSecurity.kt")))
                .contains(
                        "public object ApiSecurity",
                        "\"ApiKeyAuth\" to SecurityScheme.ApiKey(Location.HEADER, \"X-API-Key\")",
                        "\"BearerAuth\" to SecurityScheme.Http(\"bearer\", \"JWT\")",
                        "Flow.CLIENT_CREDENTIALS",
                        "\"getItems\" to");
        assertThat(Files.readString(find(generatedSources, "ItemsClient.kt")))
                .contains("getItems(")
                .doesNotContain("getItemsWithApiKey", "apiKeyProvider:", "bearerTokenProvider:");
        assertThat(Files.readString(find(generatedSources, "ContributorsController.kt")))
                .contains(
                        "fun getContributorVersion1(",
                        "fun getContributorVersion2(",
                        "version = \"1\"",
                        "version = \"2\"")
                .doesNotContain("fun getContributor(");
        assertThat(Files.readString(find(generatedSources, "OpenResult.kt")))
                .contains("JsonAnyGetter", "JsonAnySetter", "MutableMap<String, Any?>");
        assertThat(Files.readString(find(generatedSources, "ClosedResult.kt")))
                .doesNotContain("JsonAnyGetter", "JsonAnySetter", "MutableMap<String, Any?>");
        Path generatedKotlinx = project.resolve("target/generated-kotlinx");
        assertThat(Files.readString(find(generatedKotlinx, "OpenResult.kt")))
                .contains(
                        "@Serializable(with = OpenResult.Serializer::class)",
                        "AdditionalPropertiesSerializer",
                        "MutableMap<String, JsonElement>");
        assertThat(Files.readString(find(generatedKotlinx, "ClosedResult.kt")))
                .doesNotContain("AdditionalPropertiesSerializer", "MutableMap<String, JsonElement>");
        assertThat(Files.readString(find(generatedKotlinx, "AdditionalPropertiesSerializer.kt")))
                .contains("class AdditionalPropertiesSerializer<T : Any>");
        Path generatedNextModels = project.resolve("target/generated-next-models");
        assertThat(Files.readString(find(generatedNextModels, "NextOptions.kt")))
                .contains(
                        "import kotlin.time.Instant",
                        "val unformattedNumber: Float?",
                        "val formattedFloat: Double?",
                        "val timestamp: Instant?");
        Path generatedSpringClient = project.resolve("target/generated-spring-client");
        assertThat(Files.readString(find(generatedSpringClient, "ItemsClient.kt")))
                .contains(
                        "import org.springframework.web.util.UriBuilderFactory",
                        "public fun getItem(",
                        "uriBuilderFactory: UriBuilderFactory");
        assertThat(Files.readString(generatedSources.resolve("dependencies")))
                .contains(
                        "<artifactId>jackson-databind</artifactId>",
                        "<artifactId>jackson-module-kotlin</artifactId>");
    }

    @Test
    void supportsFabrikt30_1Options() throws Exception {
        Path project = copyProject("fabrikt-30-1-options");

        MavenResult result = runMaven(project, "clean", "generate-sources");

        assertThat(result.exitCode()).as(result.output()).isZero();

        Path clientModels = project.resolve("target/generated-client-models");
        assertThat(Files.readString(find(clientModels, "PlatformClient.kt")))
                .contains(
                        "public class PlatformClient(",
                        "public val pet: PetClient",
                        "public val owner: OwnerClient");
        assertThat(Files.readString(find(clientModels, "Item.kt")))
                .contains(
                        "import com.example.types.MerchantId",
                        "import java.time.OffsetTime",
                        "import kotlin.uuid.Uuid",
                        "val merchantId: MerchantId?",
                        "val correlationId: Uuid?",
                        "val openingTime: OffsetTime?");

        Path ktorControllers = project.resolve("target/generated-ktor-controllers");
        assertThat(Files.readString(findContaining(ktorControllers, "public data class OperationMetadata(")))
                .contains(
                        "public data class OperationMetadata(",
                        "public val ApplicationCall.operationMetadata:");
        assertThat(Files.readString(findContaining(ktorControllers, "wrapRoute: Route.")))
                .contains(
                        "wrapRoute: Route.(OperationMetadata, Route.() -> Unit) -> Unit",
                        "attributes.put(OperationMetadataKey");

        Path webfluxControllers = project.resolve("target/generated-webflux-controllers");
        assertThat(Files.readString(findContaining(webfluxControllers, "FilePart")))
                .contains(
                        "import org.springframework.http.codec.multipart.FilePart",
                        "@RequestPart(value = \"file\", required = true)",
                        "`file`: FilePart");
    }

    @Test
    void supportsExplicitExecutionAndLeavesCleanupToMavenClean() throws Exception {
        Path project = copyProject("manual-execution");

        MavenResult firstRun = runMaven(project, "fabrikt:generate@generate-customer-api");
        assertThat(firstRun.exitCode()).as(firstRun.output()).isZero();
        Path marker = project.resolve("target/generated-sources/keep-me.txt");
        Files.writeString(marker, "marker");

        MavenResult secondRun = runMaven(project, "fabrikt:generate@generate-customer-api");
        assertThat(secondRun.exitCode()).as(secondRun.output()).isZero();
        assertThat(marker).exists();

        MavenResult cleanRun = runMaven(project, "clean", "fabrikt:generate@generate-customer-api");
        assertThat(cleanRun.exitCode()).as(cleanRun.output()).isZero();
        assertThat(marker).doesNotExist();
    }

    @Test
    void failsTheMavenBuildWhenFabriktFails() throws Exception {
        Path project = copyProject("invalid-configuration");

        MavenResult result = runMaven(project, "fabrikt:generate@generate-invalid-api");

        assertThat(result.exitCode()).isNotZero();
        assertThat(result.output()).contains("Fabrikt exited with code");
    }

    private Path copyProject(String name) throws IOException {
        Path source = Path.of("src/integrationTest/projects", name).toAbsolutePath();
        Path target = temporaryDirectory.resolve(name);
        try (var paths = Files.walk(source)) {
            paths.sorted(Comparator.naturalOrder()).forEach(path -> copy(path, source, target));
        }

        Path pom = target.resolve("pom.xml");
        String configuredPom = Files.readString(pom)
                .replace("@FABRIKT_VERSION@", System.getProperty("fabrikt.plugin.version"))
                .replace("@TEST_REPOSITORY@", System.getProperty("fabrikt.test.repository"));
        Files.writeString(pom, configuredPom);
        return target;
    }

    private void copy(Path source, Path sourceRoot, Path targetRoot) {
        Path target = targetRoot.resolve(sourceRoot.relativize(source).toString());
        try {
            if (Files.isDirectory(source)) {
                Files.createDirectories(target);
            } else {
                Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Could not copy Maven integration test project", exception);
        }
    }

    private MavenResult runMaven(Path project, String... goals) throws Exception {
        Path mavenHome = Path.of(System.getProperty("fabrikt.maven.home"));
        String executableName = System.getProperty("os.name").toLowerCase().contains("windows") ? "mvn.cmd" : "mvn";
        List<String> command = new ArrayList<>();
        command.add(mavenHome.resolve("bin").resolve(executableName).toString());
        command.add("--batch-mode");
        command.add("--no-transfer-progress");
        command.add("-Dmaven.repo.local=" + temporaryDirectory.resolve("maven-repository"));
        command.addAll(List.of(goals));

        Process process = new ProcessBuilder(command)
                .directory(project.toFile())
                .redirectErrorStream(true)
                .start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return new MavenResult(process.waitFor(), output);
    }

    private Path find(Path root, String fileName) throws IOException {
        try (var paths = Files.walk(root)) {
            return paths.filter(path -> path.getFileName().toString().equals(fileName))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError(fileName + " was not found below " + root));
        }
    }

    private Path findContaining(Path root, String fragment) throws IOException {
        try (var paths = Files.walk(root)) {
            for (Path path : paths.filter(Files::isRegularFile).toList()) {
                if (Files.readString(path).contains(fragment)) {
                    return path;
                }
            }
        }
        throw new AssertionError("No file containing '" + fragment + "' was found below " + root);
    }

    private record MavenResult(int exitCode, String output) {}
}
