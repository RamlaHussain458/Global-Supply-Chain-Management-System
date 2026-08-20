package lk.global.supplychain.interceptor;

import jakarta.annotation.Priority;
import jakarta.ejb.EJB;
import jakarta.inject.Inject;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;
import lk.global.supplychain.ejb.AuditLogLocal;

@Audited
@Interceptor
@Priority(Interceptor.Priority.APPLICATION)
public class AuditLoggingInterceptor {

    @Inject
    private AuditLogLocal auditLog;

    @AroundInvoke
    public Object logInvocation(InvocationContext context) throws Exception {
        String method = context.getTarget().getClass().getSimpleName() + "." + context.getMethod().getName();
        try {
            Object result = context.proceed();
            auditLog.log(context.getTarget().getClass().getSimpleName(), null,
                    "METHOD_INVOKED", null, method + " completed successfully");
            return result;
        } catch (Exception e) {
            auditLog.log(context.getTarget().getClass().getSimpleName(), null,
                    "METHOD_FAILED", null, method + " threw " + e.getClass().getSimpleName() + ": " + e.getMessage());
            throw e;
        }
    }
}
