/*
 * Copyright 2019 The original author or authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.soabase.recordbuilder.test;

import io.soabase.recordbuilder.processor.RecordBuilderProcessor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.ToolProvider;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class TestCompilerOptions {
    @TempDir
    Path directory;

    @Test
    void compilerOptionsApplyWithoutAnnotation() throws IOException {
        var builder = generate("SampleBuilder", """
                @RecordBuilder
                public record Sample(String name, Set<String> tags) {}
                """, "-AbuilderMethodName=create", "-AuseImmutableCollections=true",
                "-AaddSingleItemCollectionBuilders=true");

        assertThat(builder).contains("SampleBuilder create()", "addTags(", "Set.copyOf(")
                .doesNotContain("stagedBuilder(");
    }

    @Test
    void annotationOverridesOnlyTheAttributesItSets() throws IOException {
        var builder = generate("SampleBuilder", """
                @RecordBuilder
                @RecordBuilder.Options(builderMode = RecordBuilder.BuilderMode.STANDARD_AND_STAGED_REQUIRED_ONLY)
                public record Sample(String name, Set<String> tags) {}
                """, "-AbuilderMethodName=create", "-AuseImmutableCollections=true",
                "-AaddSingleItemCollectionBuilders=true");

        assertThat(builder).contains("SampleBuilder create()", "addTags(", "Set.copyOf(", "stagedBuilder(");
    }

    @Test
    void annotationValueEqualToTheDefaultOverridesCompilerOption() throws IOException {
        var builder = generate("SampleBuilder", """
                @RecordBuilder
                @RecordBuilder.Options(builderMethodName = "builder", useImmutableCollections = false)
                public record Sample(String name, Set<String> tags) {}
                """, "-AbuilderMethodName=create", "-AbuildMethodName=make", "-AuseImmutableCollections=true");

        assertThat(builder).contains("SampleBuilder builder()", "Sample make()").doesNotContain("create()",
                "Set.copyOf(");
    }

    @Test
    void mergedOptionsApplyToIncludes() throws IOException {
        var builder = generate("SampleBuilder", """
                @RecordBuilder.Include(Sample.class)
                @RecordBuilder.Options(buildMethodName = "make")
                interface Including {}

                record Sample(String name) {}
                """, "-AbuilderMethodName=create", "-AbuildMethodName=ignored");

        assertThat(builder).contains("SampleBuilder create()", "Sample make()");
    }

    @Test
    void mergedOptionsApplyToDeconstructors() throws IOException {
        var builder = generate("SampleDaoBuilder", """
                public class Sample {
                    @RecordBuilder.Deconstructor
                    @RecordBuilder.Options(buildMethodName = "make")
                    public void deconstructor(Consumer<String> name) {
                        name.accept("name");
                    }
                }
                """, "-AbuilderMethodName=create", "-AbuildMethodName=ignored");

        assertThat(builder).contains("SampleDaoBuilder create()", "SampleDao make()");
    }

    @Test
    void mergedOptionsApplyToTheBuilderOfARecordInterface() throws IOException {
        var builder = generate("SampleRecordBuilder", """
                @RecordInterface
                @RecordBuilder.Options(builderMethodName = "builder")
                public interface Sample {
                    String name();
                }
                """, "-AbuilderMethodName=create", "-AbuildMethodName=make");

        assertThat(builder).contains("SampleRecordBuilder builder()", "SampleRecord make()").doesNotContain("create()");
    }

    @Test
    void templatesIgnoreCompilerOptions() throws IOException {
        var builder = generate("SampleBuilder", """
                @RecordBuilder.Template(options = @RecordBuilder.Options(buildMethodName = "make"))
                @interface Custom {}

                @Custom
                record Sample(String name) {}
                """, "-AbuilderMethodName=create");

        assertThat(builder).contains("SampleBuilder builder()", "Sample make()").doesNotContain("create()");
    }

    @Test
    void recordInterfaceTemplatesIgnoreCompilerOptions() throws IOException {
        var builder = generate("SampleRecordBuilder",
                """
                        @RecordBuilder.Template(options = @RecordBuilder.Options(buildMethodName = "make"), asRecordInterface = true)
                        @interface Custom {}

                        @Custom
                        interface Sample {
                            String name();
                        }
                        """,
                "-AbuilderMethodName=create");

        assertThat(builder).contains("SampleRecordBuilder builder()", "SampleRecord make()").doesNotContain("create()");
    }

    @Test
    void nullableTypeUseAnnotationOnQualifiedEqualsParameter() throws IOException {
        var builder = generate("SampleBuilder", """
                @RecordBuilder
                public record Sample<Object>(Object value) {}
                """, "-AnullableAnnotationClass=org.jspecify.annotations.Nullable");

        assertThat(builder).contains("boolean equals(java.lang. @Nullable Object o)");
    }

    @Test
    void nullableParameterAnnotationOnQualifiedEqualsParameter() throws IOException {
        var builder = generate("SampleBuilder", """
                @java.lang.annotation.Target(java.lang.annotation.ElementType.PARAMETER)
                @interface ParameterNullable {}

                @RecordBuilder
                @RecordBuilder.Options(nullableAnnotationClass = "sample.ParameterNullable")
                public record Sample<Object>(Object value) {}
                """);

        assertThat(builder).contains("boolean equals(@ParameterNullable java.lang.Object o)");
    }

    private String generate(String generatedClass, String source, String... compilerOptions) throws IOException {
        var sourceFile = Files.writeString(directory.resolve("Sample.java"), """
                package sample;

                import io.soabase.recordbuilder.core.RecordBuilder;
                import io.soabase.recordbuilder.core.RecordInterface;
                import java.util.Set;
                import java.util.function.Consumer;

                """ + source);

        var options = Stream.concat(Stream.of("-d", directory.toString(), "-s", directory.toString(), "-classpath",
                System.getProperty("java.class.path")), Stream.of(compilerOptions)).toList();
        var compiler = ToolProvider.getSystemJavaCompiler();
        var output = new StringWriter();
        try (var fileManager = compiler.getStandardFileManager(null, null, null)) {
            var task = compiler.getTask(output, fileManager, null, options, null,
                    fileManager.getJavaFileObjects(sourceFile));
            task.setProcessors(List.of(new RecordBuilderProcessor()));
            assertThat(task.call()).as(output.toString()).isTrue();
        }
        return Files.readString(directory.resolve("sample").resolve(generatedClass + ".java"));
    }
}
