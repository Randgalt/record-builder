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

import io.soabase.recordbuilder.test.jspecify.RecordWithNullableEqualsBuilder;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class TestNullableEquals {
    @Test
    void testConfiguredNullableEqualsParameter() throws NoSuchMethodException {
        var parameter = RecordWithNullableEqualsBuilder.class.getMethod("equals", Object.class)
                .getAnnotatedParameterTypes()[0];
        Assertions.assertNotNull(parameter.getAnnotation(Nullable.class));
    }

    @Test
    void testUnconfiguredEqualsParameterIsUnchanged() throws NoSuchMethodException {
        var parameter = SimpleRecordBuilder.class.getMethod("equals", Object.class).getAnnotatedParameterTypes()[0];
        Assertions.assertEquals(0, parameter.getAnnotations().length);
    }

    @Test
    void testEqualsBehaviorIsUnchanged() {
        var builder = RecordWithNullableEqualsBuilder.builder().value("first");
        Assertions.assertFalse(builder.equals(null));
        Assertions.assertEquals(builder, RecordWithNullableEqualsBuilder.builder().value("first"));
        Assertions.assertNotEquals(builder, RecordWithNullableEqualsBuilder.builder().value("second"));
    }
}
