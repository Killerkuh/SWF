/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2025 SteamWar.de-Serverteam
 *
 *   This program is free software: you can redistribute it and/or modify
 *   it under the terms of the GNU Affero General Public License as published by
 *   the Free Software Foundation, either version 3 of the License, or
 *   (at your option) any later version.
 *
 *   This program is distributed in the hope that it will be useful,
 *   but WITHOUT ANY WARRANTY; without even the implied warranty of
 *   MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *   GNU Affero General Public License for more details.
 *
 *   You should have received a copy of the GNU Affero General Public License
 *   along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.command;

import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;

public class HandlerForTypeMirror implements Handler.TypeWrapper {

    private final TypeMirror type;
    private final Types types;
    private final Elements elements;

    public HandlerForTypeMirror(TypeMirror type, Types types, Elements elements) {
        this.type = type;
        this.types = types;
        this.elements = elements;
    }

    @Override
    public boolean isAssignableTo(Class<?> clazz) {
        return types.isAssignable(types.erasure(type), types.erasure(elements.getTypeElement(clazz.getTypeName()).asType()));
    }

    @Override
    public boolean isAssignableTo(Handler.TypeWrapper type) {
        if (type instanceof ForClass) {
            return isAssignableTo(((ForClass) type).getClazz());
        } else if (type instanceof HandlerForTypeMirror) {
            return types.isAssignable(types.erasure(this.type), types.erasure(((HandlerForTypeMirror) type).type));
        }
        return false;
    }

    @Override
    public boolean isPrimitive() {
        return type.getKind().isPrimitive();
    }

    @Override
    public boolean isArray() {
        return type instanceof ArrayType;
    }

    @Override
    public boolean isEnum() {
        if (type.getKind() != TypeKind.DECLARED) {
            return false;
        }

        DeclaredType declaredType = (DeclaredType) type;
        Element element = declaredType.asElement();

        return element.getKind() == ElementKind.ENUM;
    }

    @Override
    public boolean is(Class<?> clazz) {
        if (type.getKind() == TypeKind.VOID && clazz == Void.TYPE) {
            return true;
        } else if (type.getKind().isPrimitive() && clazz.isPrimitive()) {
            return type.toString().equals(clazz.getTypeName());
        } else if (!type.getKind().isPrimitive() && !clazz.isPrimitive()) {
            return types.isSameType(types.erasure(type), types.erasure(elements.getTypeElement(clazz.getTypeName()).asType()));
        } else {
            return false;
        }
    }

    @Override
    public boolean is(Handler.TypeWrapper type) {
        if (type instanceof ForClass) {
            return is(((ForClass) type).getClazz());
        } else if (type instanceof HandlerForTypeMirror) {
            return types.isSameType(types.erasure(this.type),  types.erasure(((HandlerForTypeMirror) type).type));
        }
        return false;
    }

    @Override
    public Handler.TypeWrapper getComponentType() {
        if (type instanceof ArrayType) {
            return new HandlerForTypeMirror(((ArrayType) type).getComponentType(), types, elements);
        } else {
            return new HandlerForTypeMirror(null, types, elements);
        }
    }

    @Override
    public String getName() {
        return type.toString();
    }

    @Override
    public String getTypeName() {
        return type.toString();
    }
}
