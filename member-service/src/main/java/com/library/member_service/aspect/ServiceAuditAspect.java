package com.library.member_service.aspect;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Audit trail. It logs only the method name, never the arguments: they contain passwords. */
@Aspect
@Component
public class ServiceAuditAspect {

    private static final Logger log = LoggerFactory.getLogger(ServiceAuditAspect.class);

    /** @AfterReturning: successful register, login and account changes. */
    @AfterReturning("execution(* com.library.member_service.service..*.register*(..))"
            + " || execution(* com.library.member_service.service..*.login*(..))"
            + " || execution(* com.library.member_service.service..*.create*(..))"
            + " || execution(* com.library.member_service.service..*.update*(..))"
            + " || execution(* com.library.member_service.service..*.disable*(..))"
            + " || execution(* com.library.member_service.service..*.enable*(..))")
    public void auditChange(JoinPoint jp) {
        log.info("AUDIT {} succeeded", jp.getSignature().toShortString());
    }

    /** @AfterThrowing: any service failure (bad credentials, duplicate email, not found, ...). */
    @AfterThrowing(pointcut = "execution(* com.library.member_service.service..*(..))", throwing = "ex")
    public void logFailure(JoinPoint jp, Throwable ex) {
        log.warn("{} failed: {}: {}", jp.getSignature().toShortString(),
                ex.getClass().getSimpleName(), ex.getMessage());
    }
}
