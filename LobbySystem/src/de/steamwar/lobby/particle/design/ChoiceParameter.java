/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2026 SteamWar.de-Serverteam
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

package de.steamwar.lobby.particle.design;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

@Getter
public class ChoiceParameter<E> extends Parameter<E> {

    // Internal choices are usable by presets but never offered in the builder or accepted from storage
    public record Choice<E>(String id, E value, boolean internal) {
    }

    private final List<Choice<E>> choices;

    public ChoiceParameter(String key, String nameKey, E defaultValue, List<Choice<E>> choices) {
        super(key, nameKey, defaultValue);
        this.choices = choices;
    }

    public static <E extends Enum<E>> ChoiceParameter<E> ofEnum(String key, String nameKey, E defaultValue, Predicate<E> internal) {
        List<Choice<E>> choices = new ArrayList<>();
        for (E value : defaultValue.getDeclaringClass().getEnumConstants()) {
            choices.add(new Choice<>(value.name(), value, internal.test(value)));
        }
        return new ChoiceParameter<>(key, nameKey, defaultValue, choices);
    }

    public static <E extends Enum<E>> ChoiceParameter<E> ofEnum(String key, String nameKey, E defaultValue) {
        return ofEnum(key, nameKey, defaultValue, value -> false);
    }

    public List<E> getBuildableValues() {
        return choices.stream().filter(choice -> !choice.internal()).map(Choice::value).toList();
    }

    @Override
    public JsonElement toJson(E value) {
        return new JsonPrimitive(choiceOf(value).id());
    }

    @Override
    protected E read(JsonElement json) {
        String id = json.getAsString();
        return choices.stream()
                .filter(choice -> !choice.internal() && choice.id().equals(id))
                .map(Choice::value)
                .findFirst()
                .orElse(null);
    }

    @Override
    public E validate(E value) {
        return choices.stream().anyMatch(choice -> choice.value() == value) ? value : getDefaultValue();
    }

    private Choice<E> choiceOf(E value) {
        return choices.stream()
                .filter(choice -> choice.value() == value)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown choice for " + getKey()));
    }
}
