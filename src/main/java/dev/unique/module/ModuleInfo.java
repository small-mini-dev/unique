package dev.unique.module;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Put this on a class in {@code dev.unique.module.impl} that extends {@link Module}.
 * ModuleManager finds it at startup: the module shows up in the overlay under its category,
 * gets a bind, and is saved in profiles. Nothing else has to be registered by hand.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface ModuleInfo {
	String name();

	Category category();

	String description() default "";

	/** Default key as a GLFW key code. -1 means unbound. */
	int key() default -1;

	boolean enabledByDefault() default false;

	/** Hidden modules still work but are left out of the on-screen module list. */
	boolean hiddenInList() default false;
}
