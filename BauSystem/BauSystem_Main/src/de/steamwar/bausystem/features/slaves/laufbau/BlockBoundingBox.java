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

package de.steamwar.bausystem.features.slaves.laufbau;

import com.sk89q.worldedit.blocks.SkullBlock;
import com.sk89q.worldedit.world.block.BaseBlock;
import de.steamwar.inventory.SWItem;
import lombok.Getter;
import lombok.ToString;
import org.bukkit.block.data.BlockData;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

@ToString
@Getter
public class BlockBoundingBox {

    private static List<String> randomPlayerHead = new ArrayList<>();
    private static Random random = new Random();

    static {
        randomPlayerHead.add("zOnlyKroks");
        randomPlayerHead.add("YoyoNow");
        randomPlayerHead.add("Konstruktix");
        randomPlayerHead.add("Merling03");
        randomPlayerHead.add("Lord_Loading");
        /*
        randomPlayerHead.add(UUID.fromString("1623d4b1-b21c-41d3-93c2-eee2845b8497"));
        randomPlayerHead.add(UUID.fromString("f75632be-e3ec-4069-9bec-d13ac6891177"));
        randomPlayerHead.add(UUID.fromString("80382970-424b-4299-9296-d956beab9e7b"));
        randomPlayerHead.add(UUID.fromString("f395ce89-096d-48e9-b796-a2d88722c22b"));
        randomPlayerHead.add(UUID.fromString("db516394-d999-4b77-8d13-73cceec77dfe"));
         */
    }

    public static List<BlockBoundingBox> elements = new ArrayList<>();

    public BlockData blockData;
    public List<Cuboid> cuboidList;
    private double volume;
    public SWItem swItem;

    public Consumer<BaseBlock> blockConsumer = null;

    public BlockBoundingBox(BlockData blockData, List<Cuboid> cuboidList, SWItem swItem) {
        this.blockData = blockData;
        this.cuboidList = cuboidList;
        this.swItem = swItem;
        volume = cuboidList.stream().mapToDouble(Cuboid::volume).sum();
        elements.add(this);
    }

    public BlockBoundingBox(BlockData blockData, List<Cuboid> cuboidList, SWItem swItem, Consumer<BaseBlock> blockConsumer) {
        this.blockData = blockData;
        this.cuboidList = cuboidList;
        this.swItem = swItem;
        volume = cuboidList.stream().mapToDouble(Cuboid::volume).sum();
        elements.add(this);
        this.blockConsumer = blockConsumer;
    }

    public double volume() {
        return volume;
    }

    @SuppressWarnings("deprecation")
    private static void randomPlayerHead(BaseBlock block) {
        if (block instanceof SkullBlock) {
            SkullBlock skullBlock = (SkullBlock) block;
            skullBlock.setOwner(randomPlayerHead.get(random.nextInt(randomPlayerHead.size())).toString());
        }
    }
}
