package chaimae.net.aop;

import chaimae.net.annotation.SecuredBy;
import chaimae.net.security.SecurityContext;
import java.util.Arrays;
import org.aspectj.lang.annotation.*;

@Aspect
public class SecurityAspect {
    @Before("execution(@chaimae.net.annotation.SecuredBy * *(..)) && @annotation(requirement)")
    public void authorize(SecuredBy requirement) {
        var user = SecurityContext.current();
        if (user == null) { throw new SecurityException("Authentification requise."); }
        if (Arrays.stream(requirement.roles()).noneMatch(user.roles()::contains)) {
            throw new SecurityException("Role insuffisant.");
        }
    }
}
