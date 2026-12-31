/*
 * Copyright and licensing information for this source code can be found in
 * the NOTICE and LICENSE files distributed with this project.
 */

package org.springframework.boot.context.properties.bind;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import org.springframework.util.Assert;
import org.springframework.util.ReflectionUtils;

/**
 * Access to Scala 3 case class methods without a mandatory Scala dependency.
 *
 * @author OpenAI Codex
 */
final class ScalaBinding {

	private static final Map<String, String> COLLECTIONS = Map.ofEntries(
			Map.entry("scala.collection.immutable.List", "scala.collection.immutable.List"),
			Map.entry("scala.collection.immutable.Vector", "scala.collection.immutable.Vector"),
			Map.entry("scala.collection.immutable.Seq", "scala.collection.immutable.Seq"),
			Map.entry("scala.collection.Seq", "scala.collection.immutable.Seq"),
			Map.entry("scala.collection.immutable.Set", "scala.collection.immutable.Set"),
			Map.entry("scala.collection.Set", "scala.collection.immutable.Set"),
			Map.entry("scala.collection.immutable.Map", "scala.collection.immutable.Map"),
			Map.entry("scala.collection.Map", "scala.collection.immutable.Map"));

	private ScalaBinding() {
	}

	static @Nullable Class<?> companion(Class<?> type) {
		if (!isProduct(type)) {
			return null;
		}
		ClassLoader loader = type.getClassLoader();
		try {
			Class<?> mirror = Class.forName("scala.deriving.Mirror$Product", false, loader);
			Class<?> companion = Class.forName(type.getName() + "$", false, loader);
			return mirror.isAssignableFrom(companion) ? companion : null;
		}
		catch (ClassNotFoundException | LinkageError ex) {
			return null;
		}
	}

	private static boolean isProduct(Class<?> type) {
		if (type.getName().equals("scala.Product")) {
			return true;
		}
		for (Class<?> candidate : type.getInterfaces()) {
			if (isProduct(candidate)) {
				return true;
			}
		}
		Class<?> parent = type.getSuperclass();
		return parent != null && isProduct(parent);
	}

	static @Nullable Method defaultMethod(Class<?> type, int index) {
		Method method = ReflectionUtils.findMethod(type, "$lessinit$greater$default$" + (index + 1));
		return (method != null && Modifier.isStatic(method.getModifiers())) ? method : null;
	}

	static boolean isOption(Class<?> type) {
		return type.getName().equals("scala.Option");
	}

	static boolean isCollection(Class<?> type) {
		return COLLECTIONS.containsKey(type.getName());
	}

	static Object collection(Class<?> type, Object value) {
		try {
			ClassLoader loader = type.getClassLoader();
			Class<?> converters = Class.forName("scala.jdk.javaapi.CollectionConverters", false, loader);
			Class<?> iterable = Class.forName("scala.collection.IterableOnce", false, loader);
			Class<?> factory = Class.forName(collectionFactory(type), false, loader);
			Class<?> sourceType = (value instanceof Map) ? Map.class : java.util.List.class;
			Method convert = converters.getMethod("asScala", sourceType);
			Object source = ReflectionUtils.invokeMethod(convert, null, value);
			Assert.state(source != null, "Scala collection conversion returned null");
			return invoke(factory.getMethod("from", iterable), source);
		}
		catch (ReflectiveOperationException ex) {
			throw new IllegalStateException("Cannot create Scala collection " + type.getName(), ex);
		}
	}

	static String collectionFactory(Class<?> type) {
		String factory = COLLECTIONS.get(type.getName());
		Assert.state(factory != null, "Unknown Scala collection");
		return factory;
	}

	static Object option(Class<?> type, @Nullable Object value) {
		Method method = ReflectionUtils.findMethod(type, (value != null) ? "apply" : "empty",
				(value != null) ? new Class<?>[] { Object.class } : new Class<?>[0]);
		if (method == null) {
			throw new IllegalStateException("Cannot create Scala option");
		}
		return (value != null) ? invoke(method, value) : invoke(method);
	}

	private static Object invoke(Method method, Object... args) {
		Object result = ReflectionUtils.invokeMethod(method, null, args);
		Assert.state(result != null, "Scala factory returned null");
		return result;
	}

}
