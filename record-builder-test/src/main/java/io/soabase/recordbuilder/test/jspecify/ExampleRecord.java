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
package io.soabase.recordbuilder.test.jspecify;

import io.soabase.recordbuilder.core.RecordBuilder;
import org.jspecify.annotations.Nullable;

@RecordBuilder
@RecordBuilder.Options(defaultNotNull = true, nullableAnnotationClass = "org.jspecify.annotations.Nullable", addNullableAnnotationToFieldsAndGetters = true)
public record ExampleRecord(String nonNullValue, @Nullable String nullableValue,
        ExampleRecord.@Nullable ExampleInnerType innerType,
        @RecordBuilder.Initializer("nonNullInitializer") String nonNullWithInitializer,
        @RecordBuilder.Initializer("nullableInitializer") @Nullable String nullableWithInitializer) {
    public enum ExampleInnerType {
        ONE, TWO, THREE
    }

    static String nonNullInitializer() {
        return "abc";
    }

    static @Nullable String nullableInitializer() {
        return null;
    }
}
