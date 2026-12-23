package io.fabrikt.maven;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.util.List;
import org.apache.maven.plugin.MojoFailureException;
import org.codehaus.plexus.configuration.DefaultPlexusConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CliArgumentMapperTest {
    private final CliArgumentMapper mapper = new CliArgumentMapper();

    @TempDir
    Path projectDirectory;

    @Test
    void mapsScalarRepeatableAndBooleanArguments() throws Exception {
        DefaultPlexusConfiguration arguments = arguments("com.example.customer");
        arguments.addChild(value("serializationLibrary", "JACKSON_3"));
        DefaultPlexusConfiguration targets = new DefaultPlexusConfiguration("targets");
        targets.addChild(value("value", "http_models"));
        targets.addChild(value("value", "client"));
        arguments.addChild(targets);
        arguments.addChild(value("includeCompanionObject", "true"));
        arguments.addChild(value("disabledOption", "false"));

        List<String> result = mapper.map(
                projectDirectory,
                "src/main/openapi/customer.yaml",
                null,
                projectDirectory.resolve("target/generated-sources"),
                arguments);

        assertThat(result)
                .containsExactly(
                        "--output-directory",
                        projectDirectory.resolve("target/generated-sources").toString(),
                        "--api-file",
                        projectDirectory.resolve("src/main/openapi/customer.yaml").toString(),
                        "--base-package",
                        "com.example.customer",
                        "--serialization-library",
                        "JACKSON_3",
                        "--targets",
                        "http_models",
                        "--targets",
                        "client",
                        "--include-companion-object")
                .doesNotContain("--disabled-option");
    }

    @Test
    void acceptsKebabCaseArgumentNames() throws Exception {
        DefaultPlexusConfiguration arguments = new DefaultPlexusConfiguration("arguments");
        arguments.addChild(value("base-package", "com.example.customer"));
        arguments.addChild(value("serialization-library", "JACKSON_3"));

        List<String> result = mapper.map(
                projectDirectory, "customer.yaml", null, projectDirectory.resolve("generated"), arguments);

        assertThat(result)
                .containsSubsequence(
                        "--base-package",
                        "com.example.customer",
                        "--serialization-library",
                        "JACKSON_3");
    }

    @Test
    void mapsGeneratedAnnotationOutputOption() throws Exception {
        DefaultPlexusConfiguration arguments = arguments("com.example.customer");
        DefaultPlexusConfiguration outputOptions = new DefaultPlexusConfiguration("outputOpts");
        outputOptions.addChild(value("value", "ADD_GENERATED_ANNOTATION"));
        arguments.addChild(outputOptions);

        List<String> result = mapper.map(
                projectDirectory, "customer.yaml", null, projectDirectory.resolve("generated"), arguments);

        assertThat(result).containsSubsequence("--output-opts", "ADD_GENERATED_ANNOTATION");
    }

    @Test
    void mapsFabrikt28Arguments() throws Exception {
        DefaultPlexusConfiguration arguments = arguments("com.example.customer");
        arguments.addChild(value("serializationLibrary", "JACKSON_2"));
        arguments.addChild(values("httpClientOpts", "RESPONSE_MEDIA_TYPE_FUNCTIONS"));
        arguments.addChild(values("httpModelOpts", "EXCLUDE_READ_ONLY", "EXCLUDE_WRITE_ONLY"));
        arguments.addChild(values(
                "typeOverrides",
                "DATETIME_AS_OFFSETDATETIME",
                "BYTE_AS_BYTEARRAY",
                "BINARY_AS_BYTEARRAY",
                "URI_AS_URI",
                "UUID_AS_UUID",
                "DATE_AS_LOCALDATE",
                "DATE_AS_KOTLINXLOCALDATE",
                "ANY_AS_ANY"));
        arguments.addChild(values(
                "httpModelAdditionalAnnotations", "java.lang.Deprecated", "com.example.Validated"));

        List<String> result = mapper.map(
                projectDirectory, "customer.yaml", null, projectDirectory.resolve("generated"), arguments);

        assertThat(result)
                .containsSubsequence("--serialization-library", "JACKSON_2")
                .containsSubsequence(
                        "--http-client-opts",
                        "RESPONSE_MEDIA_TYPE_FUNCTIONS")
                .containsSubsequence(
                        "--http-model-opts",
                        "EXCLUDE_READ_ONLY",
                        "--http-model-opts",
                        "EXCLUDE_WRITE_ONLY")
                .containsSubsequence(
                        "--type-overrides",
                        "DATETIME_AS_OFFSETDATETIME",
                        "--type-overrides",
                        "BYTE_AS_BYTEARRAY",
                        "--type-overrides",
                        "BINARY_AS_BYTEARRAY",
                        "--type-overrides",
                        "URI_AS_URI",
                        "--type-overrides",
                        "UUID_AS_UUID",
                        "--type-overrides",
                        "DATE_AS_LOCALDATE",
                        "--type-overrides",
                        "DATE_AS_KOTLINXLOCALDATE",
                        "--type-overrides",
                        "ANY_AS_ANY")
                .containsSubsequence(
                        "--http-model-additional-annotations",
                        "java.lang.Deprecated",
                        "--http-model-additional-annotations",
                        "com.example.Validated");
    }

    @Test
    void mapsFabrikt28_1Arguments() throws Exception {
        DefaultPlexusConfiguration arguments = arguments("com.example.customer");
        arguments.addChild(value("dependenciesGenerationMode", "MAVEN_NOTATION"));
        arguments.addChild(values(
                "httpModelOpts", "REQUEST_RESPONSE_MODELS", "SHARED_COMPOSITION_CONTRACTS"));

        List<String> result = mapper.map(
                projectDirectory, "customer.yaml", null, projectDirectory.resolve("generated"), arguments);

        assertThat(result)
                .containsSubsequence("--dependencies-generation-mode", "MAVEN_NOTATION")
                .containsSubsequence(
                        "--http-model-opts",
                        "REQUEST_RESPONSE_MODELS",
                        "--http-model-opts",
                        "SHARED_COMPOSITION_CONTRACTS");
    }

    @Test
    void mapsFabrikt29Arguments() throws Exception {
        DefaultPlexusConfiguration arguments = arguments("com.example.customer");
        arguments.addChild(values("httpClientOpts", "OPENAPI_SECURITY"));
        arguments.addChild(values("httpControllerOpts", "RESPONSE_MEDIA_TYPE_VERSIONS"));

        List<String> result = mapper.map(
                projectDirectory, "customer.yaml", null, projectDirectory.resolve("generated"), arguments);

        assertThat(result)
                .containsSubsequence("--http-client-opts", "OPENAPI_SECURITY")
                .containsSubsequence("--http-controller-opts", "RESPONSE_MEDIA_TYPE_VERSIONS");
    }

    @Test
    void mapsArgumentsIntroducedAfterFabrikt29_3() throws Exception {
        DefaultPlexusConfiguration arguments = arguments("com.example.customer");
        arguments.addChild(values("httpClientOpts", "SPRING_URI_BUILDER_FACTORY"));
        arguments.addChild(value("instantLibrary", "KOTLIN_TIME_INSTANT"));
        arguments.addChild(values(
                "customTypeMapping", "number:=kotlin.Float", "number:float=kotlin.Double"));

        List<String> result = mapper.map(
                projectDirectory, "customer.yaml", null, projectDirectory.resolve("generated"), arguments);

        assertThat(result)
                .containsSubsequence("--http-client-opts", "SPRING_URI_BUILDER_FACTORY")
                .containsSubsequence("--instant-library", "KOTLIN_TIME_INSTANT")
                .containsSubsequence(
                        "--custom-type-mapping",
                        "number:=kotlin.Float",
                        "--custom-type-mapping",
                        "number:float=kotlin.Double");
    }

    @Test
    void mapsFabrikt30_1Arguments() throws Exception {
        DefaultPlexusConfiguration arguments = arguments("com.example.customer");
        arguments.addChild(values("httpClientOpts", "AGGREGATE_CLIENT"));
        arguments.addChild(value("aggregateClientName", "PlatformClient"));
        arguments.addChild(values(
                "httpControllerOpts",
                "WEBFLUX_FILE_PARTS",
                "KTOR_OPERATION_METADATA_ON",
                "KTOR_OPERATION_METADATA_OFF",
                "KTOR_WRAP_ROUTE_ON",
                "KTOR_WRAP_ROUTE_OFF"));
        arguments.addChild(values(
                "typeOverrides",
                "UUID_AS_KOTLIN_UUID",
                "TIME_AS_STRING",
                "TIME_AS_OFFSETTIME",
                "TIME_AS_LOCALTIME"));
        arguments.addChild(values(
                "schemaTypeMapping",
                "MerchantId=com.example.types.MerchantId",
                "Money=com.example.types.Money;kotlinx=com.example.types.MoneySerializer"));

        List<String> result = mapper.map(
                projectDirectory, "customer.yaml", null, projectDirectory.resolve("generated"), arguments);

        assertThat(result)
                .containsSubsequence("--http-client-opts", "AGGREGATE_CLIENT")
                .containsSubsequence("--aggregate-client-name", "PlatformClient")
                .containsSubsequence(
                        "--http-controller-opts",
                        "WEBFLUX_FILE_PARTS",
                        "--http-controller-opts",
                        "KTOR_OPERATION_METADATA_ON",
                        "--http-controller-opts",
                        "KTOR_OPERATION_METADATA_OFF",
                        "--http-controller-opts",
                        "KTOR_WRAP_ROUTE_ON",
                        "--http-controller-opts",
                        "KTOR_WRAP_ROUTE_OFF")
                .containsSubsequence(
                        "--type-overrides",
                        "UUID_AS_KOTLIN_UUID",
                        "--type-overrides",
                        "TIME_AS_STRING",
                        "--type-overrides",
                        "TIME_AS_OFFSETTIME",
                        "--type-overrides",
                        "TIME_AS_LOCALTIME")
                .containsSubsequence(
                        "--schema-type-mapping",
                        "MerchantId=com.example.types.MerchantId",
                        "--schema-type-mapping",
                        "Money=com.example.types.Money;kotlinx=com.example.types.MoneySerializer");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ONLY_WHEN_REQUESTED", "UNLESS_EXPLICITLY_DISABLED"})
    void mapsAdditionalPropertiesMode(String mode) throws Exception {
        DefaultPlexusConfiguration arguments = arguments("com.example.customer");
        arguments.addChild(value("additionalProperties", mode));

        List<String> result = mapper.map(
                projectDirectory, "customer.yaml", null, projectDirectory.resolve("generated"), arguments);

        assertThat(result)
                .containsSubsequence("--additional-properties", mode);
    }

    @Test
    void mapsFabrikt28_3Arguments() throws Exception {
        DefaultPlexusConfiguration arguments = arguments("com.example.customer");
        arguments.addChild(value("visibility", "INTERNAL"));

        List<String> result = mapper.map(
                projectDirectory, "customer.yaml", null, projectDirectory.resolve("generated"), arguments);

        assertThat(result).containsSubsequence("--visibility", "INTERNAL");
    }

    @Test
    void mapsAllOfParentModelOptions() throws Exception {
        DefaultPlexusConfiguration arguments = arguments("com.example.customer");
        arguments.addChild(values(
                "httpModelOpts", "SEALED_CLASSES_FOR_ALL_OF", "OPEN_CLASSES_FOR_ALL_OF"));

        List<String> result = mapper.map(
                projectDirectory, "customer.yaml", null, projectDirectory.resolve("generated"), arguments);

        assertThat(result)
                .containsSubsequence(
                        "--http-model-opts",
                        "SEALED_CLASSES_FOR_ALL_OF",
                        "--http-model-opts",
                        "OPEN_CLASSES_FOR_ALL_OF");
    }

    @Test
    void keepsRemoteInputUrlsUnchanged() throws Exception {
        List<String> result = mapper.map(
                projectDirectory,
                "https://example.com/customer.yaml",
                null,
                projectDirectory.resolve("generated"),
                arguments("com.example.customer"));

        assertThat(result).containsSubsequence("--api-file", "https://example.com/customer.yaml");
    }

    @Test
    void requiresBasePackage() {
        assertThatThrownBy(() -> mapper.map(
                        projectDirectory,
                        "customer.yaml",
                        null,
                        projectDirectory.resolve("generated"),
                        new DefaultPlexusConfiguration("arguments")))
                .isInstanceOf(MojoFailureException.class)
                .hasMessage("arguments.basePackage must be configured for every Fabrikt execution");
    }

    @Test
    void mapsNestedJsonSchemaInputAndRootName() throws Exception {
        DefaultPlexusConfiguration arguments = arguments("com.example.inventory");
        arguments.addChild(value("jsonSchemaRootName", "InventoryRecord"));

        List<String> result = mapper.map(
                projectDirectory,
                null,
                "src/main/schema/manifest.yaml#/spec/schemaObject",
                projectDirectory.resolve("generated"),
                arguments);

        assertThat(result).containsSubsequence(
                        "--json-schema-file",
                        projectDirectory.resolve("src/main/schema/manifest.yaml#/spec/schemaObject").toString(),
                        "--base-package",
                        "com.example.inventory",
                        "--json-schema-root-name",
                        "InventoryRecord")
                .doesNotContain("--api-file");
    }

    @Test
    void preservesJsonPointerSegmentsWhenResolvingLocalSchemaPath() throws Exception {
        List<String> result = mapper.map(
                projectDirectory,
                null,
                "manifest.yaml#/spec/../schemaObject",
                projectDirectory.resolve("generated"),
                arguments("com.example.inventory"));

        assertThat(result).containsSubsequence(
                "--json-schema-file", projectDirectory.resolve("manifest.yaml") + "#/spec/../schemaObject");
    }

    @Test
    void rejectsJsonSchemaRootNameWithoutJsonSchemaInput() {
        DefaultPlexusConfiguration arguments = arguments("com.example.inventory");
        arguments.addChild(value("jsonSchemaRootName", "InventoryRecord"));

        assertThatThrownBy(() -> mapper.map(
                        projectDirectory,
                        "customer.yaml",
                        null,
                        projectDirectory.resolve("generated"),
                        arguments))
                .isInstanceOf(MojoFailureException.class)
                .hasMessage("arguments.jsonSchemaRootName requires jsonSchemaFile");
    }

    @Test
    void requiresExactlyOneInputFile() {
        assertThatThrownBy(() -> mapper.map(
                        projectDirectory,
                        null,
                        null,
                        projectDirectory.resolve("generated"),
                        arguments("com.example.inventory")))
                .isInstanceOf(MojoFailureException.class)
                .hasMessage("Configure exactly one of inputFile or jsonSchemaFile for every Fabrikt execution");

        assertThatThrownBy(() -> mapper.map(
                        projectDirectory,
                        "customer.yaml",
                        "manifest.yaml",
                        projectDirectory.resolve("generated"),
                        arguments("com.example.inventory")))
                .isInstanceOf(MojoFailureException.class)
                .hasMessage("Configure exactly one of inputFile or jsonSchemaFile for every Fabrikt execution");
    }

    @ParameterizedTest
    @ValueSource(strings = {"outputDirectory", "output-directory", "jsonSchemaFile", "json-schema-file"})
    void rejectsArgumentsManagedByThePlugin(String argumentName) {
        DefaultPlexusConfiguration arguments = arguments("com.example.customer");
        arguments.addChild(value(argumentName, "other"));

        assertThatThrownBy(() -> mapper.map(
                        projectDirectory,
                        "customer.yaml",
                        null,
                        projectDirectory.resolve("generated"),
                        arguments))
                .isInstanceOf(MojoFailureException.class)
                .hasMessage("arguments." + argumentName + " is managed by the Maven plugin and cannot be overridden");
    }

    private DefaultPlexusConfiguration arguments(String basePackage) {
        DefaultPlexusConfiguration arguments = new DefaultPlexusConfiguration("arguments");
        arguments.addChild(value("basePackage", basePackage));
        return arguments;
    }

    private DefaultPlexusConfiguration value(String name, String value) {
        DefaultPlexusConfiguration configuration = new DefaultPlexusConfiguration(name);
        configuration.setValue(value);
        return configuration;
    }

    private DefaultPlexusConfiguration values(String name, String... values) {
        DefaultPlexusConfiguration configuration = new DefaultPlexusConfiguration(name);
        for (String value : values) {
            configuration.addChild(value("value", value));
        }
        return configuration;
    }
}
