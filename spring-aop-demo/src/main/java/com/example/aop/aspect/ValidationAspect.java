package com.example.aop.aspect;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import java.lang.annotation.Annotation;
import java.math.BigDecimal;

@Aspect
@Component
public class ValidationAspect {

  @Before("execution(* com.example.aop..*(.., @com.example.aop.aspect.ValidateAmount (*), ..))")
  public void validateAmount(JoinPoint jp) {
    Object[] args = jp.getArgs();
    MethodSignature signature = (MethodSignature) jp.getSignature();
    Annotation[][] parameterAnnotations = signature.getMethod().getParameterAnnotations();

    for (int i = 0; i < args.length; i++) {
      for (Annotation annotation : parameterAnnotations[i]) {
        if (annotation instanceof ValidateAmount) {
          Object arg = args[i];
          if (arg instanceof BigDecimal) {
             BigDecimal amount = (BigDecimal) arg;
             if (amount.compareTo(BigDecimal.ZERO) <= 0) {
               throw new IllegalArgumentException("Amount must be positive");
             }
          } else if (arg instanceof Number) {
             if (((Number) arg).doubleValue() <= 0) {
               throw new IllegalArgumentException("Amount must be positive");
             }
          }
        }
      }
    }
  }
}
