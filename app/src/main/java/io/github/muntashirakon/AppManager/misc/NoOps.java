// SPDX-License-Identifier: GPL-3.0-or-later

package io.github.muntashirakon.AppManager.misc;

import static java.lang.annotation.ElementType.CONSTRUCTOR;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.SOURCE;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * Denotes that the method, constructor or class does not contain any checks from {@link `}. This is useful to prevent
 * cycles when checking for root, ADB, etc.
 * <p>
 * TODO: Build a annotation detector
 */
@Documented
@Retention(SOURCE)
@Target({METHOD, CONSTRUCTOR, TYPE})
public @interface NoOps {
    /**
     * Whether any {@link } checks have been used.
     */
    boolean used() default false;
}
