package com.foodretail.config;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Logs entry, completion, duration, and exceptions for all controller and service executions.
 */
@Aspect
@Component
public class ExecutionLoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(ExecutionLoggingAspect.class);

    @Around("execution(* com.foodretail.controller..*(..)) || execution(* com.foodretail.service..*(..))")
    public Object logExecution(ProceedingJoinPoint joinPoint) throws Throwable {
        String target = joinPoint.getSignature().getDeclaringType().getSimpleName()
                + "." + joinPoint.getSignature().getName();
        long startNs = System.nanoTime();

        log.info("-> Entering {}", target);
        try {
            Object result = joinPoint.proceed();
            long durationMs = (System.nanoTime() - startNs) / 1_000_000;
            log.info("<- Completed {} in {}ms", target, durationMs);
            return result;
        } catch (Throwable ex) {
            long durationMs = (System.nanoTime() - startNs) / 1_000_000;
            log.error("!! Failed {} after {}ms: {} - {}",
                    target, durationMs, ex.getClass().getSimpleName(), ex.getMessage());
            throw ex;
        }
    }
}
