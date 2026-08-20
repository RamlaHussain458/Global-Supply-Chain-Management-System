package lk.global.supplychain.interceptor;


import jakarta.annotation.Priority;
import jakarta.ejb.Timer;
import jakarta.interceptor.AroundTimeout;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;


@Audited
@Interceptor
@Priority(Interceptor.Priority.APPLICATION)
public class TimerLoggingInterceptor {

    @AroundTimeout
    public Object logTimeout(InvocationContext context) throws Exception {
        Timer timer =(Timer) context.getTimer();
        System.out.println("TIMER Firing: "+ context.getMethod().getName() +" | info= "+ timer.getInfo());

        try {
            return context.proceed();
        }finally {
            System.out.println("TIMER Completed: "+ context.getMethod().getName());
        }
    }
}
