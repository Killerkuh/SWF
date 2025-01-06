/*
 *     This file is a part of the SteamWar software.
 *
 *     Copyright (C) 2024  SteamWar.de-Serverteam
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU Affero General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *     GNU Affero General Public License for more details.
 *
 *     You should have received a copy of the GNU Affero General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar;

import de.steamwar.core.Core;
import jdk.internal.misc.Unsafe;
import lombok.AllArgsConstructor;
import lombok.experimental.UtilityClass;
import org.bukkit.Bukkit;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Arrays;


@UtilityClass
public final class Reflection {

	public static final int MAJOR_VERSION;
	public static final int MINOR_VERSION;
	static {
		String[] version = Bukkit.getServer().getBukkitVersion().split("-")[0].split("\\.");
		MAJOR_VERSION = Integer.parseInt(version[1]);
		MINOR_VERSION = version.length > 2 ? Integer.parseInt(version[2]) : 0;
	}

	private static final String ORG_BUKKIT_CRAFTBUKKIT = Bukkit.getServer().getClass().getPackage().getName();
	private static final String LEGACY_NET_MINECRAFT_SERVER = ORG_BUKKIT_CRAFTBUKKIT.replace("org.bukkit.craftbukkit", "net.minecraft.server");

	public static Class<?> getClass(String name) {
		try {
			if(name.startsWith("org.bukkit.craftbukkit")) {
				return Class.forName(ORG_BUKKIT_CRAFTBUKKIT + name.substring(22));
			} else if(MAJOR_VERSION < 17 && name.startsWith("net.minecraft")) {
				return Class.forName(LEGACY_NET_MINECRAFT_SERVER + "." + name.split("[.](?=[^.]*$)")[1]);
			} else {
				return Class.forName(name);
			}
		} catch (ClassNotFoundException e) {
			throw new IllegalArgumentException("Cannot find " + name, e);
		}
	}

	@AllArgsConstructor
	public static class Field<T> {
		private final java.lang.reflect.Field f;

		@SuppressWarnings("unchecked")
		public T get(Object target) {
			try {
				return (T) f.get(target);
			} catch (IllegalAccessException e) {
				throw new IllegalArgumentException("Cannot read field", e);
			}
		}

		public void set(Object target, Object value) {
			try {
				f.set(target, value);
			} catch (IllegalAccessException e) {
				throw new IllegalArgumentException("Cannot write field", e);
			}
		}
	}

	public static <T> Field<T> getField(Class<?> target, String name, Class<T> fieldType) {
		return getField(target, name, fieldType, 0);
	}

	public static <T> Field<T> getField(String className, String name, Class<T> fieldType) {
		return getField(getClass(className), name, fieldType, 0);
	}

	public static <T> Field<T> getField(Class<?> target, Class<T> fieldType, int index) {
		return getField(target, null, fieldType, index);
	}

	public static <T> Field<T> getField(String className, Class<T> fieldType, int index) {
		return getField(getClass(className), fieldType, index);
	}

	public static <T> Field<T> getField(Class<?> target, Class<T> fieldType, int index, Class<?>... parameters) {
		return getField(target, null, fieldType, index, parameters);
	}

	private static <T> Field<T> getField(Class<?> target, String name, Class<T> fieldType, int index, Class<?>... parameters) {
		for (final java.lang.reflect.Field field : target.getDeclaredFields()) {
			if(matching(field, name, fieldType, parameters) && index-- <= 0) {
				field.setAccessible(true);
				return new Field<>(field);
			}
		}

		// Search in parent classes
		if (target.getSuperclass() != null)
			return getField(target.getSuperclass(), name, fieldType, index);

		throw new IllegalArgumentException("Cannot find field with type " + fieldType);
	}

	private static <T> boolean matching(java.lang.reflect.Field field, String name, Class<T> fieldType, Class<?>... parameters) {
		if(name != null && !field.getName().equals(name))
			return false;

		if(!fieldType.isAssignableFrom(field.getType()))
			return false;

		if(parameters.length > 0) {
			Type[] arguments = ((ParameterizedType)field.getGenericType()).getActualTypeArguments();

			for(int i = 0; i < parameters.length; i++) {
				if(arguments[i] instanceof ParameterizedType ?  ((ParameterizedType) arguments[i]).getRawType() != parameters[i] : arguments[i] != parameters[i])
					return false;
			}
		}
		return true;
	}

	@AllArgsConstructor
	public static class Method {
		private final java.lang.reflect.Method m;

		public Object invoke(Object target, Object... arguments) {
			try {
				return m.invoke(target, arguments);
			} catch (Exception e) {
				throw new IllegalArgumentException("Cannot invoke method " + m, e);
			}
		}
	}

	public static Method getMethod(String className, String methodName, Class<?>... params) {
		return getTypedMethod(getClass(className), methodName, null, params);
	}

	public static Method getMethod(Class<?> clazz, String methodName, Class<?>... params) {
		return getTypedMethod(clazz, methodName, null, params);
	}

	public static Method getTypedMethod(Class<?> clazz, String methodName, Class<?> returnType, Class<?>... params) {
		for (final java.lang.reflect.Method method : clazz.getDeclaredMethods()) {
			if ((methodName == null || method.getName().equals(methodName))
					&& (returnType == null || method.getReturnType().equals(returnType))
					&& Arrays.equals(method.getParameterTypes(), params)) {
				method.setAccessible(true);
				return new Method(method);
			}
		}

		// Search in every superclass
		if (clazz.getSuperclass() != null)
			return getTypedMethod(clazz.getSuperclass(), methodName, returnType, params);

		throw new IllegalArgumentException(String.format("Cannot find method %s (%s).", methodName, Arrays.asList(params)));
	}

	@AllArgsConstructor
	public static class Constructor {
		private final java.lang.reflect.Constructor<?> c;

		public Object invoke(Object... arguments) {
			try {
				return c.newInstance(arguments);
			} catch (Exception e) {
				throw new IllegalArgumentException("Cannot invoke constructor " + c, e);
			}
		}
	}

	public static Constructor getConstructor(String className, Class<?>... params) {
		return getConstructor(getClass(className), params);
	}

	public static Constructor getConstructor(Class<?> clazz, Class<?>... params) {
		for (final java.lang.reflect.Constructor<?> constructor : clazz.getDeclaredConstructors()) {
			if (Arrays.equals(constructor.getParameterTypes(), params)) {
				constructor.setAccessible(true);
				return new Constructor(constructor);
			}
		}

		throw new IllegalStateException(String.format("Unable to find constructor for %s (%s).", clazz, Arrays.asList(params)));
	}

	public static Object newInstance(Class<?> clazz) {
		try {
			if (Core.getVersion() > 15) {
				return Unsafe.getUnsafe().allocateInstance(clazz);
			} else {
				return clazz.newInstance();
			}
		} catch (InstantiationException | IllegalAccessException e) {
			throw new SecurityException("Could not create object", e);
		}
	}
}
