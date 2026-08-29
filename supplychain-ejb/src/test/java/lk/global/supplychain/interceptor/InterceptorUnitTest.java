package lk.global.supplychain.interceptor;

import jakarta.interceptor.InvocationContext;
import jakarta.persistence.EntityManager;
import lk.global.supplychain.ejb.AuditLogLocal;
import lk.global.supplychain.entity.Alert;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InterceptorUnitTest {

    @Nested
    class PerformanceMonitoring {

        @Mock InvocationContext ctx;
        @Mock EntityManager em;

        private PerformanceMonitoringInterceptor interceptor() {
            PerformanceMonitoringInterceptor i = new PerformanceMonitoringInterceptor();
            setField(i, "em", em);
            return i;
        }

        @Test
        void doesNotRaiseAlertUnderThreshold() throws Exception {
            when(ctx.proceed()).thenReturn(null);
            interceptor().monitor(ctx);
            verify(em, never()).persist(any());
        }

        @Test
        void raisesAlertWhenOverThreshold() throws Exception {
            when(ctx.proceed()).thenAnswer(inv -> { Thread.sleep(520); return null; });
            when(ctx.getTarget()).thenReturn(new SlowDummyTarget());
            when(ctx.getMethod()).thenReturn(SlowDummyTarget.class.getMethod("doWork"));

            interceptor().monitor(ctx);

            ArgumentCaptor<Alert> captor = ArgumentCaptor.forClass(Alert.class);
            verify(em).persist(captor.capture());
            assertEquals("SLOW_METHOD", captor.getValue().getAlertType());
        }

        @Test
        void stillRaisesAlertEvenIfTargetMethodThrows() throws Exception {
            when(ctx.proceed()).thenAnswer(inv -> { Thread.sleep(520); throw new RuntimeException("boom"); });
            when(ctx.getTarget()).thenReturn(new SlowDummyTarget());
            when(ctx.getMethod()).thenReturn(SlowDummyTarget.class.getMethod("doWork"));

            assertThrows(RuntimeException.class, () -> interceptor().monitor(ctx));
            verify(em).persist(any(Alert.class)); // proves the finally-block guarantee
        }

        /**
         * A real, public target class with a real, public method to hand
         * back from the mocked InvocationContext. The bug this replaces —
         * {@code getClass().getMethod("raisesAlertWhenOverThreshold")} —
         * looked up a method on THIS test class, but JUnit 5 test methods
         * are package-private by convention, and {@link Class#getMethod}
         * only ever finds {@code public} methods. That threw
         * NoSuchMethodException while still inside the
         * {@code when(...).thenReturn(...)} chain, which is also exactly
         * why the very next test failed with a totally different-looking
         * error (UnfinishedStubbingException): the first test's stubbing
         * call never completed, so Mockito's strict-stubs state carried
         * that "unfinished" stub into the next mock interaction. One root
         * cause, two confusing symptoms.
         */
        static class SlowDummyTarget {
            public void doWork() {}
        }
    }

    @Nested
    class AuditLogging {

        @Mock InvocationContext ctx;
        @Mock AuditLogLocal auditLog;

        private AuditLoggingInterceptor interceptor() {
            AuditLoggingInterceptor i = new AuditLoggingInterceptor();
            setField(i, "auditLog", auditLog);
            return i;
        }

        @Test
        void logsSuccessAndReturnsOriginalResult() throws Exception {
            when(ctx.proceed()).thenReturn("ok");
            when(ctx.getTarget()).thenReturn(new DummyTarget());
            when(ctx.getMethod()).thenReturn(DummyTarget.class.getMethod("someMethod"));

            Object result = interceptor().logInvocation(ctx);

            assertEquals("ok", result);
            verify(auditLog).log(eq("DummyTarget"), isNull(), eq("METHOD_INVOKED"), isNull(), contains("completed successfully"));
        }

        @Test
        void logsFailureAndRethrowsOriginalException() throws Exception {
            RuntimeException boom = new RuntimeException("insufficient stock");
            when(ctx.proceed()).thenThrow(boom);
            when(ctx.getTarget()).thenReturn(new DummyTarget());
            when(ctx.getMethod()).thenReturn(DummyTarget.class.getMethod("someMethod"));

            RuntimeException thrown = assertThrows(RuntimeException.class, () -> interceptor().logInvocation(ctx));
            assertSame(boom, thrown, "the original exception must propagate unchanged, not be swallowed");
            verify(auditLog).log(eq("DummyTarget"), isNull(), eq("METHOD_FAILED"), isNull(), contains("insufficient stock"));
        }

        static class DummyTarget {
            public void someMethod() {}
        }
    }

    private static void setField(Object target, String name, Object value) {
        try {
            var f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) { throw new RuntimeException(e); }
    }
}
