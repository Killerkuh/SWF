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

package de.steamwar.schematicsystem.autocheck;

import com.sk89q.worldedit.extent.clipboard.Clipboard;
import de.steamwar.core.VersionDependent;
import de.steamwar.sql.GameModeConfig;
import de.steamwar.schematicsystem.SchematicSystem;
import de.steamwar.sql.SchematicType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.ToString;
import org.bukkit.Material;

import java.util.*;
import java.util.stream.Collectors;

public class AutoChecker {

    public static AutoCheckerResult check(Clipboard clipboard, GameModeConfig<Material, String> type) {
        return impl.check(clipboard, type);
    }

    public static AutoCheckerResult sizeCheck(Clipboard clipboard, GameModeConfig<Material, String> type) {
        return impl.sizeCheck(clipboard, type);
    }

    private static final IAutoChecker impl = VersionDependent.getVersionImpl(SchematicSystem.getInstance());

    public interface IAutoChecker {
        AutoCheckerResult check(Clipboard clipboard, GameModeConfig<Material, String> type);
        AutoCheckerResult sizeCheck(Clipboard clipboard, GameModeConfig<Material, String> type);
    }

    @AllArgsConstructor
    @Getter
    @ToString
    public static class InventoryScanResult {
        private final Material inventoryMaterial;
        private final Map<Material, Integer> itemCounts;
    }

    @Getter
    @ToString
    public static class BlockScanResult {
        private final Map<Material, Integer> blockCounts = new EnumMap<>(Material.class);
        private final List<BlockPos> defunctNbt = new ArrayList<>();
        private final List<BlockPos> records = new ArrayList<>();
        private final Map<Material, List<BlockPos>> designBlocks = new EnumMap<>(Material.class);
        private final Map<BlockPos, InventoryScanResult> inventoryScans = new HashMap<>();
        private final Map<BlockPos, Set<Material>> forbiddenNbt = new HashMap<>();

        public Map<Material, Integer> getItemCounts() {
            return inventoryScans.values().stream()
                    .flatMap(i -> i.getItemCounts().entrySet().stream())
                    .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, Integer::sum));
        }
    }
}
