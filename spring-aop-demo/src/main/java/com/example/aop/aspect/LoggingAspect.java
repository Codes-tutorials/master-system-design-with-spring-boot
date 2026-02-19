package com.example.aop.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import java.util.Arrays;

@Aspect
@Component
public class LoggingAspect {
  private static final Logger log = LoggerFactory.getLogger(LoggingAspect.class);

  @Around("@annotation(com.example.aop.aspect.LogExecutionTime) || execution(* com.example.aop.controller.*.*(..)) || execution(* com.example.aop.service.*.*(..))")
  public Object logAround(ProceedingJoinPoint pjp) throws Throwable {
    long start = System.currentTimeMillis();
    String methodName = pjp.getSignature().toShortString();
    Object[] args = pjp.getArgs();
    
    log.info(">> Executing {} with args: {}", methodName, Arrays.toString(args));

    try {
      Object result = pjp.proceed();
      long elapsed = System.currentTimeMillis() - start;
      log.info("<< {} finished in {} ms. Result: {}", methodName, elapsed, result);
      return result;
    } catch (Throwable t) {
      long elapsed = System.currentTimeMillis() - start;
      log.error("XX {} failed after {} ms with exception: {}", methodName, elapsed, t.getMessage());
      throw t;
    }
  }
}
