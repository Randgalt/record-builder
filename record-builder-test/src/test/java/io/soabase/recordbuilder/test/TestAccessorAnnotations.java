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

import com.sun.source.util.JavacTask;
import io.soabase.recordbuilder.processor.ElementUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import javax.lang.model.element.RecordComponentElement;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.net.URI;
import java.util.List;

class TestAccessorAnnotations {
    @Test
    void missingAccessorRetainsTypeAnnotations() throws IOException {
        var source = new SimpleJavaFileObject(URI.create("string:///Example.java"), JavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignoreEncodingErrors) {
                return """
                        import java.lang.annotation.*;
                        @Target(ElementType.TYPE_USE) @interface Mark {}
                        record Example(@Mark String name) {}
                        """;
            }
        };
        var compiler = ToolProvider.getSystemJavaCompiler();
        try (var files = compiler.getStandardFileManager(null, null, null)) {
            var task = (JavacTask) compiler.getTask(null, files, null, List.of("-proc:none"), null, List.of(source));
            task.analyze();
            var component = task.getElements().getTypeElement("Example").getRecordComponents().get(0);
            var missing = (RecordComponentElement) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[] { RecordComponentElement.class }, (proxy, method, args) -> method.getName()
                            .equals("getAccessor") ? null : method.invoke(component, args));

            var annotations = ElementUtils.getAccessorAnnotations(null, missing);
            Assertions.assertEquals(1, annotations.size());
            Assertions.assertEquals("Mark", annotations.get(0).getAnnotationType().toString());
        }
    }
}
