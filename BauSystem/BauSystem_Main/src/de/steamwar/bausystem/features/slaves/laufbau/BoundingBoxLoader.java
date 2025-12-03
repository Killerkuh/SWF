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

import de.steamwar.bausystem.BauSystem;
import de.steamwar.core.Core;
import de.steamwar.inventory.SWItem;
import de.steamwar.linkage.Linked;
import de.steamwar.linkage.MinVersion;
import de.steamwar.linkage.api.Enable;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.*;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.VoxelShape;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.*;
import java.util.Comparator;
import java.util.logging.Level;
import java.util.stream.Collectors;

@MinVersion(20)
@Linked
public class BoundingBoxLoader implements Enable {

    private static final World world = Bukkit.getWorlds().get(0);
    private static long total = 0;
    private static List<Material> toBeCalculated = new ArrayList<>();

    public static boolean isDone() {
        return toBeCalculated.isEmpty();
    }

    @Override
    public void enable() {
        Block block = world.getBlockAt(0, 0, 0);
        BlockState blockState = block.getState();
        toBeCalculated = Arrays.stream(Material.values())
                .filter(material -> !material.isLegacy())
                .filter(material -> material.isBlock())
                .filter(material -> material.getBlastResistance() <= 9)
                .filter(material -> !(material.createBlockData() instanceof Door))
                .sorted(Comparator.comparingDouble(material -> -material.getBlastResistance()))
                .collect(Collectors.toList());
        toBeCalculated.remove(Material.PITCHER_PLANT);
        toBeCalculated.remove(Material.PITCHER_CROP);
        toBeCalculated.remove(Material.PITCHER_POD);
        toBeCalculated.remove(Material.SCAFFOLDING);
        toBeCalculated.remove(Material.CAULDRON);
        if (Core.getVersion() > 20) {
            toBeCalculated.remove(Material.CHISELED_BOOKSHELF);
        }
        total = toBeCalculated.size();

        Map<Collection<BoundingBox>, BlockData> uniqueBoundinxBoxes = new HashMap<>();
        Sink last = new Sink() {
            @Override
            protected void sink(BlockData current) {
                try {
                    if (current instanceof Cocoa) {
                        if (((Cocoa) current).getAge() != ((Cocoa) current).getMaximumAge()) return;
                    }
                    if (current instanceof Snow) {
                        if (((Snow) current).getLayers() == 2) return;
                    }
                    if (current instanceof Cake) {
                        if (((Cake) current).getBites() != 0) return;
                    }
                    if (current instanceof Wall) {
                        ((Wall) current).setUp(true);
                    }
                    block.setType(Material.AIR);
                    block.setBlockData(current, false);
                } catch (NullPointerException e) {
                    return;
                }
                VoxelShape voxelShape = block.getCollisionShape();
                if (voxelShape.getBoundingBoxes().isEmpty()) return;
                uniqueBoundinxBoxes.putIfAbsent(voxelShape.getBoundingBoxes(), current);
            }
        };

        Bukkit.getScheduler().runTaskTimer(BauSystem.getInstance(), bukkitTask -> {
            BauSystem.getInstance().getLogger().log(Level.INFO, () -> "Loading Bounding Boxes: " + (total - toBeCalculated.size()) + "/" + total);

            long time = System.currentTimeMillis();
            while (!toBeCalculated.isEmpty() && System.currentTimeMillis() - time < 40) {
                Material material = toBeCalculated.remove(0);

                BlockData blockData = material.createBlockData();
                Set<Class<? extends BlockData>> interfaces = getInterfaces(blockData.getClass());
                interfaces.remove(BlockData.class);

                List<Sink> sinks = interfaces.stream()
                        .map(this::getSetters)
                        .flatMap(Set::stream)
                        .map(method -> {
                            try {
                                return getSink(method);
                            } catch (UnsupportedOperationException e) {
                                return null;
                            }
                        })
                        .filter(Objects::nonNull)
                        .collect(Collectors.toList());
                for (int i = 1; i < sinks.size(); i++) {
                    sinks.get(i - 1).next = sinks.get(i);
                }

                if (!sinks.isEmpty()) {
                    sinks.get(sinks.size() - 1).next = last;
                    sinks.get(0).sink(blockData);
                } else {
                    last.sink(blockData);
                }
            }

            if (toBeCalculated.isEmpty()) {
                BauSystem.getInstance().getLogger().log(Level.INFO, () -> "Loading Bounding Boxes: " + (total - toBeCalculated.size()) + "/" + total);
                bukkitTask.cancel();

                uniqueBoundinxBoxes.forEach((boundingBoxes, blockData) -> {
                    List<Cuboid> cuboidList = boundingBoxes.stream()
                            .map(boundingBox -> {
                                return new Cuboid(boundingBox.getMinX(), boundingBox.getMinY(), boundingBox.getMinZ(), boundingBox.getWidthX(), boundingBox.getHeight(), boundingBox.getWidthZ());
                            })
                            .collect(Collectors.toList());
                    Material material = blockData.getMaterial();
                    if (!material.isItem()) {
                        material = blockData.getPlacementMaterial();
                    }
                    if (material.isAir() || !material.isItem()) {
                        material = Material.BARRIER;
                    }
                    new BlockBoundingBox(blockData, cuboidList, new SWItem(material, blockData.getMaterial().name()));
                });
                blockState.update(true, false);
            }
        }, 1, 1);
    }

    private Set<Class<? extends BlockData>> getInterfaces(Class<?> clazz) {
        if (clazz == null) return Collections.emptySet();
        Set<Class<? extends BlockData>> interfaces = Arrays.stream(clazz.getInterfaces())
                .filter(BlockData.class::isAssignableFrom)
                .map(aClass -> (Class<? extends BlockData>) aClass)
                .collect(Collectors.toSet());
        interfaces.addAll(getInterfaces(clazz.getSuperclass()));
        interfaces.addAll(interfaces.stream()
                .map(this::getInterfaces)
                .flatMap(Set::stream)
                .collect(Collectors.toSet()));
        return interfaces;
    }

    private Set<Method> getSetters(Class<? extends BlockData> clazz) {
        Method[] methods = clazz.getDeclaredMethods();
        Set<Method> setters = new HashSet<>();
        for (Method method : methods) {
            if (method.getName().startsWith("set")) {
                setters.add(method);
            }
        }
        return setters;
    }

    private abstract class Sink {
        protected Sink next = null;

        protected abstract void sink(BlockData current);
    }

    private Sink getSink(Method method) {
        if (method.getParameterCount() == 1) {
            Parameter parameter = method.getParameters()[0];
            Object[] values = getValues(parameter);
            return new Sink() {
                @Override
                protected void sink(BlockData current) {
                    for (Object o : values) {
                        BlockData cloned = current.clone();
                        try {
                            method.invoke(cloned, o);
                        } catch (Exception e) {
                        }
                        next.sink(cloned);
                    }
                }
            };
        } else if (method.getParameterCount() == 2) {
            Parameter firstParameter = method.getParameters()[0];
            Parameter secondParameter = method.getParameters()[1];
            Object[] firstValues = getValues(firstParameter);
            Object[] secondValues = getValues(secondParameter);
            return new Sink() {

                private Sink outerThis = this;
                private List<Sink> sinks = new ArrayList<>();

                {
                    for (int i = 0; i < firstValues.length; i++) {
                        Object first = firstValues[i];
                        boolean last = i == firstValues.length - 1;
                        Sink current = new Sink() {
                            @Override
                            protected void sink(BlockData current) {
                                for (Object second : secondValues) {
                                    BlockData cloned = current.clone();
                                    try {
                                        method.invoke(cloned, first, second);
                                    } catch (Exception e) {
                                    }
                                    if (last) {
                                        outerThis.next.sink(cloned);
                                    } else {
                                        next.sink(cloned);
                                    }
                                }
                            }
                        };
                        if (!sinks.isEmpty()) {
                            sinks.get(sinks.size() - 1).next = current;
                        }
                        sinks.add(current);
                    }
                }

                @Override
                protected void sink(BlockData current) {
                    sinks.get(0).sink(current);
                }
            };
        } else {
            throw new UnsupportedOperationException();
        }
    }

    private Object[] getValues(Parameter parameter) {
        if (parameter.getType().isEnum()) {
            if (BlockFace.class.isAssignableFrom(parameter.getType())) {
                return new BlockFace[]{
                        BlockFace.NORTH,
                        BlockFace.SOUTH,
                        BlockFace.EAST,
                        BlockFace.WEST,
                        BlockFace.UP,
                        BlockFace.DOWN
                };
            }
            return parameter.getType().getEnumConstants();
        } else if (parameter.getType() == boolean.class || parameter.getType() == Boolean.class) {
            return new Object[]{false, true};
        } else if (parameter.getType() == int.class || parameter.getType() == Integer.class) {
            return new Object[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15};
        } else {
            throw new UnsupportedOperationException();
        }
    }
}
