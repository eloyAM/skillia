package io.skillia.ut.testutils;

import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.mockito.MockingDetails;
import org.mockito.Mockito;
import org.mockito.stubbing.Stubbing;
import org.mockito.quality.Strictness;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * Fails tests that leave unused non-lenient stubbings on Spring @MockBean fields.
 */
public class StrictMockBeanExtension implements AfterTestExecutionCallback {

    @Override
    public void afterTestExecution(ExtensionContext context) {
        Object testInstance = context.getRequiredTestInstance();
        List<String> unused = new ArrayList<>();

        for (Field field : getAllFields(testInstance.getClass())) {
            if (!field.isAnnotationPresent(MockBean.class)) {
                continue;
            }
            field.setAccessible(true);
            Object mock = readFieldValue(field, testInstance);
            MockingDetails mockingDetails = Mockito.mockingDetails(mock);
            if (mock == null || !mockingDetails.isMock()) {
                continue;
            }

            for (Stubbing stubbing : mockingDetails.getStubbings()) {
                if (!stubbing.wasUsed() && stubbing.getStrictness() != Strictness.LENIENT) {
                    unused.add(field.getName() + ": " + stubbing.getInvocation());
                }
            }
        }

        if (!unused.isEmpty()) {
            fail("Unnecessary stubbings detected on @MockBean(s): " + unused);
        }
    }

    private static Object readFieldValue(Field field, Object target) {
        try {
            return field.get(target);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot access @MockBean field: " + field.getName(), e);
        }
    }

    private static List<Field> getAllFields(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        Class<?> current = type;
        while (current != null && current != Object.class) {
            Collections.addAll(fields, current.getDeclaredFields());
            current = current.getSuperclass();
        }
        return fields;
    }
}

