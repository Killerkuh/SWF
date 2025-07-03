/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2023  SteamWar.de-Serverteam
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

package de.steamwar.sql;

import de.steamwar.sql.internal.*;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.*;
import java.util.stream.Collectors;

public enum UserPerm {
    PREFIX_NONE, // special value, not stored in database
    PREFIX_YOUTUBER,
    PREFIX_GUIDE,
    PREFIX_BUILDER,
    PREFIX_SUPPORTER,
    PREFIX_MODERATOR,
    PREFIX_DEVELOPER,
    PREFIX_ADMIN,

    RESTRICTED_MODS,
    COLOR_CHAT,
    TEAM,
    TICKET_LOG,
    BUILD,
    CHECK,
    MODERATION,
    ADMINISTRATION;

    public static final Map<UserPerm, Prefix> prefixes;
    public static final Prefix emptyPrefix;
    static {
        // https://www.digminecraft.com/lists/color_list_pc.php
        SqlTypeMapper.nameEnumMapper(UserPerm.class);
        Map<UserPerm, Prefix> p = new EnumMap<>(UserPerm.class);
        emptyPrefix = new Prefix("§7", "");
        p.put(PREFIX_NONE, emptyPrefix);
        p.put(PREFIX_YOUTUBER, new Prefix("§7", "YT"));
        p.put(PREFIX_GUIDE, new Prefix("§a", "Guide")); // 55FF55

        p.put(PREFIX_SUPPORTER, new Prefix("§x§3§d§4§8§e§3", "Sup")); // 3D58E3
        p.put(PREFIX_MODERATOR, new Prefix("§x§c§7§5§e§2§2", "Mod")); // C75E22
        p.put(PREFIX_BUILDER, new Prefix("§2", "Arch")); // 00AA00
        p.put(PREFIX_DEVELOPER, new Prefix("§3", "Dev")); // 00AAAA
        p.put(PREFIX_ADMIN, new Prefix("§x§F§2§2§8§2§4", "Admin")); // F22824
        prefixes = Collections.unmodifiableMap(p);
    }

    private static final Table<UserPermTable> table = new Table<>(UserPermTable.class, "UserPerm");
    private static final SelectStatement<UserPermTable> getPerms = table.selectFields("user");
    private static final Statement addPerm = table.insertAll();
    private static final Statement removePerm = table.delete(Table.PRIMARY);

    public static Set<UserPerm> getPerms(int user) {
        return getPerms.listSelect(user).stream().map(up -> up.perm).collect(Collectors.toSet());
    }

    public static void addPerm(SteamwarUser user, UserPerm perm) {
        addPerm.update(user, perm);
    }

    public static void removePerm(SteamwarUser user, UserPerm perm) {
        removePerm.update(user, perm);
    }

    @Getter
    @AllArgsConstructor
    public static class Prefix {
        private final String colorCode;
        private final String chatPrefix;
    }

    @AllArgsConstructor
    public static class UserPermTable {
        @Field(keys = {Table.PRIMARY})
        private final int user;
        @Field(keys = {Table.PRIMARY})
        private final UserPerm perm;
    }
}
