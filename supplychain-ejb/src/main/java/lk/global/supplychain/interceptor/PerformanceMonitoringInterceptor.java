package lk.global.supplychain.interceptor;

import jakarta.annotation.Priority;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lk.global.supplychain.entity.Alert;

@Audited
@Interceptor
@Priority(Interceptor.Priority.APPLICATION + 10)
public class PerformanceMonitoringInterceptor {

    private static final long SLOW_THRESHOLD_MS = 500;

    @PersistenceContext(unitName = "SupplyChainPU")
    private EntityManager em;

    @AroundInvoke
    public Object monitor(InvocationContext context) throws Exception {
        long start = System.currentTimeMillis();

        try {
            return context.proceed();
        }finally {
            long durationMs = System.currentTimeMillis() - start;
            if (durationMs > SLOW_THRESHOLD_MS) {
                Alert alert = new Alert();
                alert.setAlertType("SLOW_METHOD");
                alert.setEntityType(context.getTarget().getClass().getSimpleName());
                alert.setMessage(context.getMethod().getName() + " took " + durationMs + " ms");
                em.persist(alert);
            }
        }
    }
}
