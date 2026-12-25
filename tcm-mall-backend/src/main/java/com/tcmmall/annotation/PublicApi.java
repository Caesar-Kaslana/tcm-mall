package com.tcmmall.annotation;

import java.lang.annotation.*;

/** Only explicitly marked storefront endpoints accept anonymous requests. */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface PublicApi {
}
