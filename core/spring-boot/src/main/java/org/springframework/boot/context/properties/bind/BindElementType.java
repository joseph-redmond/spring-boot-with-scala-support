/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */

package org.springframework.boot.context.properties.bind;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Specifies the element type of a Scala option or collection when its type argument is
 * erased from the JVM signature.
 *
 * @author OpenAI Codex
 * @since 4.3.0
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface BindElementType {

	/**
	 * The type to bind inside the option or collection. For maps, this is the value type.
	 * @return the element type
	 */
	Class<?> value();

}
