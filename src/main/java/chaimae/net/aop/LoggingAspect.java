package chaimae.net.aop;

import java.util.logging.Level;
import java.util.logging.Logger;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;

@Aspect
@DeclarePrecedence("chaimae.net.aop.LoggingAspect, chaimae.net.aop.SecurityAspect, chaimae.net.aop.CacheAspect")
public class LoggingAspect {
    private static final Logger AUDIT = Logger.getLogger("chaimae.net.audit");

    @Around("execution(@chaimae.net.annotation.Log * *(..))")
    public Object log(ProceedingJoinPoint point) throws Throwable {
        if (!AUDIT.isLoggable(Level.INFO)) { return point.proceed(); }
        long start = System.nanoTime();
        String status = "OK";
        try {
            return point.proceed();
        } catch (Throwable error) {
            status = "ERROR:" + error.getClass().getSimpleName();
            throw error;
        } finally {
            AUDIT.info("method=" + point.getSignature().toLongString()
                    + " duration_us=" + (System.nanoTime() - start) / 1000 + " status=" + status);
        }
    }
}
