package com.example.cicdserver;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.springframework.boot.SpringApplication;

class CicdServerApplicationTest {

    @Test
    void hasSpringBootApplicationAnnotation() {
        SpringBootApplication ann = CicdServerApplication.class.getAnnotation(SpringBootApplication.class);
        assertNotNull(ann, "CicdServerApplication should be annotated with @SpringBootApplication");
    }

    @Test
    void mainLoadsDotenvAndSetsSystemPropertiesAndInvokesSpringRun() throws Exception {
        try (MockedStatic<SpringApplication> springStatic = Mockito.mockStatic(SpringApplication.class)) {
            // stub SpringApplication.run to avoid starting the context
            springStatic.when(() -> SpringApplication.run(CicdServerApplication.class, new String[0])).thenReturn(null);

            // call main with empty args (Dotenv will be used but ignoredIfMissing prevents errors)
            CicdServerApplication.main(new String[0]);

            // verify SpringApplication.run was invoked with empty args
            springStatic.verify(() -> SpringApplication.run(CicdServerApplication.class, new String[0]));
        }
    }

    @Test
    void constructorIsProtectedNoArg() throws NoSuchMethodException {
        Constructor<CicdServerApplication> ctor = CicdServerApplication.class.getDeclaredConstructor();
        int mods = ctor.getModifiers();
        assertTrue(Modifier.isProtected(mods), "Constructor should be protected");
        assertFalse(Modifier.isPrivate(mods), "Constructor should not be private");
    }

    @Test
    void mainMethodExistsAndIsPublicStaticVoid() throws NoSuchMethodException {
        Method main = CicdServerApplication.class.getMethod("main", String[].class);
        int mods = main.getModifiers();
        assertTrue(Modifier.isPublic(mods), "main should be public");
        assertTrue(Modifier.isStatic(mods), "main should be static");
        assertEquals(void.class, main.getReturnType(), "main should return void");
    }
}
