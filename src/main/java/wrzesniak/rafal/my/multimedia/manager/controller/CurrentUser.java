package wrzesniak.rafal.my.multimedia.manager.controller;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The user from the verified Authorization token: the username for a String parameter,
 * the username with the token's name and e-mail for a TokenUser parameter.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface CurrentUser {
}
