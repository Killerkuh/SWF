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

package de.steamwar.bausystem.region.dynamic;

import com.google.gson.*;
import com.google.gson.stream.JsonWriter;
import de.steamwar.bausystem.region.*;
import de.steamwar.bausystem.region.dynamic.path.PathRegion;
import de.steamwar.bausystem.region.dynamic.path.PathRegionData;
import de.steamwar.bausystem.region.flags.Flag;
import lombok.Cleanup;
import lombok.SneakyThrows;
import lombok.experimental.UtilityClass;
import org.bukkit.Bukkit;

import java.io.*;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.UUID;
import java.util.logging.Level;

@UtilityClass
public class DynamicRegionRepository {

    // Example regions:
    // steamwar_regions/
    // \- 00000000-0000-0000-0000-000000000000/
    // |  \- flags.json
    // \- 9494bbf6-b22c-4050-b62b-4be0594ed8ba/
    //    \- meta.json
    //    \- flags.json
    //    \- backups/
    //       \- MANUAL/
    //       |  \- 2026.03.01 14:40:00/
    //       |     \- flags.json
    //       |     \- backup.schem
    //       \- AUTOMATIC/
    //          \- 2026.02.30 12:00:00/
    //          |  \- flags.json
    //          |  \- backup.schem
    //          \- 2026.02.28 19:39:00/
    //             \- flags.json
    //             \- backup.schem

    public static final File REGION_DATA_FOLDER = new File(Bukkit.getWorlds().get(0).getWorldFolder(), "steamwar_regions");

    public static final String META_FILE_NAME = "meta.json";
    public static final String META_FILE_REGION_IDENTIFIER = "region_identifier";
    @Deprecated
    private static final String META_FILE_TILE_X = "tile_x";
    @Deprecated
    private static final String META_FILE_TILE_Z = "tile_z";
    public static final String META_FILES_TILES = "tiles";

    public static final String FLAG_FILE_NAME = "flags.json";
    public static final String BACKUPS_DIR_NAME = "backups";
    public static final String BACKUP_FILE_NAME = "backup.schem";
    public static final String FLAGS_KEY = "flags";
    public static final String PROPERTIES_KEY = "properties";

    static {
        REGION_DATA_FOLDER.mkdirs();
    }

    public static void loadRegions() {
        // Loading all saved regions from the files
        File[] regions = REGION_DATA_FOLDER.listFiles();
        for (File region : regions) {
            UUID regionUUID;
            try {
                regionUUID = UUID.fromString(region.getName());
            } catch (IllegalArgumentException e) {
                RegionSystem.LOGGER.log(Level.WARNING, "Failed to resolve region id: " + region.getName());
                continue;
            }
            if (regionUUID.equals(RegionSystem.GLOBAL_REGION_ID) || regionUUID.equals(PathRegionData.PATH_REGION_ID)) {
                continue;
            }

            File metaFile = new File(region, META_FILE_NAME);
            if (!metaFile.exists() || !metaFile.isFile()) {
                RegionSystem.LOGGER.log(Level.WARNING, "Failed to resolve " + region.getName());
                continue;
            }

            JsonObject metaData;
            try {
                metaData = JsonParser.parseReader(new FileReader(metaFile)).getAsJsonObject();
            } catch (JsonIOException e) {
                RegionSystem.LOGGER.log(Level.SEVERE, "Failed to read region metadata file (unknown)");
                continue;
            } catch (JsonSyntaxException | IllegalStateException e) {
                RegionSystem.LOGGER.log(Level.SEVERE, "Failed to read region metadata file (invalid json)");
                continue;
            } catch (FileNotFoundException e) {
                RegionSystem.LOGGER.log(Level.SEVERE, "Failed to read region metadata file (not found)");
                continue;
            }

            String identifier;
            try {
                identifier = metaData.getAsJsonPrimitive(META_FILE_REGION_IDENTIFIER).getAsString();
            } catch (ClassCastException | NumberFormatException e) {
                RegionSystem.LOGGER.log(Level.SEVERE, "Failed to read region metadata file (invalid json)");
                continue;
            }

            // TODO: Maybe add static method to DynamicRegionSystem
            Class<? extends DynamicRegion> regionClass = DynamicRegionSystem.identifierDataMap.get(identifier);
            if (regionClass == null) {
                RegionSystem.LOGGER.log(Level.SEVERE, "Failed to read region metadata file (region no longer exists)");
                continue;
            }

            JsonArray tileData = metaData.getAsJsonArray(META_FILES_TILES);
            if (tileData == null) {
                RegionSystem.LOGGER.log(Level.SEVERE, "Failed to read region metadata file (tile is no longer in bounds)");
                continue;
            }
            constructRegion(regionClass, regionUUID, tileData);
        }

        // Calculate Garden State for all PathRegions
        DynamicRegionSystem.INSTANCE.getRegionsByType(RegionType.PATH)
                .forEach(region -> {
                    ((PathRegion) region).calculateGardenState();
                    ((PathRegion) region).calculateToriiState();
                });
    }

    public static DynamicRegion constructRegion(Class<? extends DynamicRegion> clazz, Tile tile) {
        Constructor<? extends DynamicRegion> regionConstructor;
        try {
            regionConstructor = clazz.getConstructor(Tile.class);
        } catch (NoSuchMethodException e) {
            RegionSystem.LOGGER.log(Level.SEVERE, "Failed to create region (region constructor not found)");
            return null;
        }

        try {
            return regionConstructor.newInstance(tile);
        } catch (InstantiationException | IllegalAccessException | IllegalArgumentException |
                 InvocationTargetException e) {
            RegionSystem.LOGGER.log(Level.SEVERE, "Failed to create region (invalid data)");
            return null;
        }
    }

    public static DynamicRegion constructRegion(Class<? extends DynamicRegion> clazz, UUID uuid, JsonArray tileData) {
        Constructor<? extends DynamicRegion> regionConstructor;
        try {
            regionConstructor = clazz.getConstructor(UUID.class, JsonArray.class);
        } catch (NoSuchMethodException e) {
            RegionSystem.LOGGER.log(Level.SEVERE, "Failed to read region metadata file (region constructor not found)");
            return null;
        }

        try {
            return regionConstructor.newInstance(uuid, tileData);
        } catch (InstantiationException | IllegalAccessException | IllegalArgumentException |
                 InvocationTargetException e) {
            e.printStackTrace();
            RegionSystem.LOGGER.log(Level.SEVERE, "Failed to read region metadata file (invalid data)");
            return null;
        }
    }

    private static File getRegionDirectory(UUID uuid) {
        return new File(REGION_DATA_FOLDER, uuid.toString());
    }

    public static File getRegionDirectory(Region region) {
        return getRegionDirectory(region.getID());
    }

    public static File getBackupsTypeDirectory(Region region, RegionBackups.BackupType backupType) {
        File regionDirectory = getRegionDirectory(region);
        File backupsDirectory = new File(regionDirectory, BACKUPS_DIR_NAME);
        return new File(backupsDirectory, backupType.name());
    }

    public static File getBackupDirectory(Region region, RegionBackups.Backup backup) {
        return new File(getBackupsTypeDirectory(region, backup.getType()), backup.getName());
    }

    public static void loadRegionData(UUID uuid, RegionData regionData) {
        File regionDirectory = getRegionDirectory(uuid);
        if (!regionDirectory.exists()) return;
        loadRegionData(regionDirectory, regionData);
    }

    public static void loadRegionData(Region region, RegionData regionData) {
        if (region.getRegionData() instanceof PathRegionData) {
            return;
        }

        File regionDirectory = getRegionDirectory(region);
        if (!regionDirectory.exists()) return;
        loadRegionData(regionDirectory, regionData);
    }

    public static void loadRegionData(Region region, RegionBackups.Backup backup, RegionData regionData) {
        File backupDirectory = getBackupDirectory(region, backup);
        if (!backupDirectory.exists()) return;
        loadRegionData(backupDirectory, regionData);
    }

    private static void loadRegionData(File regionDirectory, RegionData regionData) {
        JsonObject flagsData;
        try {
            flagsData = JsonParser.parseReader(new FileReader(new File(regionDirectory, FLAG_FILE_NAME))).getAsJsonObject();
        } catch (JsonIOException e) {
            RegionSystem.LOGGER.log(Level.SEVERE, "Failed to read region metadata file (unknown)");
            return;
        } catch (JsonSyntaxException | IllegalStateException e) {
            RegionSystem.LOGGER.log(Level.SEVERE, "Failed to read region metadata file (invalid json)");
            return;
        } catch (FileNotFoundException e) {
            RegionSystem.LOGGER.log(Level.SEVERE, "Failed to read region metadata file (not found)");
            return;
        }

        JsonObject flags = flagsData.getAsJsonObject(FLAGS_KEY);
        for (String key : flags.keySet()) {
            Flag flag;
            try {
                flag = Flag.valueOf(key);
            } catch (IllegalArgumentException e) {
                continue;
            }
            String value = flags.getAsJsonPrimitive(key).getAsString();
            Flag.Value<?> flagValue;
            try {
                flagValue = flag.valueOfValue(value);
            } catch (IllegalArgumentException e) {
                continue;
            }
            regionData.getBackedMap().put(flag, flagValue);
        }

        JsonObject properties = flagsData.getAsJsonObject(PROPERTIES_KEY);
        // TODO: Implement!
    }

    public static void saveRegion(Region region) {
        if (!(region.getType().isGlobal() || region instanceof DynamicRegion)) {
            throw new IllegalArgumentException();
        }

        File regionDirectory = getRegionDirectory(region);
        if (!regionDirectory.exists()) regionDirectory.mkdir();

        if (region instanceof DynamicRegion dynamicRegion) {
            RegionConstructorData constructorData = DynamicRegionSystem.constructorDataMap.get(region.getClass());
            writeMetaFile(regionDirectory, constructorData, dynamicRegion);
        }

        if (region.getRegionData() instanceof PathRegionData) {
            return;
        }
        writeFlagsFile(regionDirectory, region.getRegionData());
    }

    public static void saveBackup(Region region, RegionBackups.Backup backup) {
        File backupDirectory = getBackupDirectory(region, backup);
        if (!backupDirectory.exists()) {
            backupDirectory.mkdirs();
        }
        writeFlagsFile(backupDirectory, backup.getRegionData());
    }

    public static void saveData(UUID uuid, RegionData regionData) {
        File regionDirectory = getRegionDirectory(uuid);
        writeFlagsFile(regionDirectory, regionData);
    }

    @SneakyThrows
    private static void writeMetaFile(File regionDirectory, RegionConstructorData constructorData, DynamicRegion dynamicRegion) {
        @Cleanup
        JsonWriter jsonWriter = new JsonWriter(new FileWriter(new File(regionDirectory, META_FILE_NAME)));
        jsonWriter.setIndent("  ");
        jsonWriter.beginObject();
        jsonWriter.name(META_FILE_REGION_IDENTIFIER);
        jsonWriter.value(constructorData.identifier());
        jsonWriter.name(META_FILES_TILES);
        jsonWriter.beginArray();
        dynamicRegion.writeTileData(jsonWriter);
        jsonWriter.endArray();
        jsonWriter.endObject();
    }

    @SneakyThrows
    private static void writeFlagsFile(File directory, RegionData regionData) {
        JsonWriter jsonWriter = new JsonWriter(new FileWriter(new File(directory, FLAG_FILE_NAME)));
        jsonWriter.setIndent("  ");
        jsonWriter.beginObject();

        jsonWriter.name(FLAGS_KEY);
        jsonWriter.beginObject();
        for (Flag<?> flag : Flag.getFlags()) {
            if (!regionData.has(flag).isApplicable()) continue;
            jsonWriter.name(flag.name());
            jsonWriter.value(regionData.get(flag).nameWithDefault());
        }
        jsonWriter.endObject();

        jsonWriter.name(PROPERTIES_KEY);
        jsonWriter.beginObject();
        // TODO: Write out needed properties!
        jsonWriter.endObject();

        jsonWriter.endObject();
        jsonWriter.close();
    }

    public static void deleteRegion(Region region) {
        deleteDir(getRegionDirectory(region));
    }

    public static void deleteBackup(Region region, RegionBackups.Backup backup) {
        deleteDir(getBackupDirectory(region, backup));
    }

    @SneakyThrows
    private static void deleteDir(File file) {
        Files.walkFileTree(file.toPath(), new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
