package chaimae.net.annotation;

import java.lang.annotation.*;

/** Memoisation de methodes sans arguments d'un objet Versioned. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Cachable {
}
