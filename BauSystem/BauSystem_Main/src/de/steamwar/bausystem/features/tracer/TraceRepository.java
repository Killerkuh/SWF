package de.steamwar.bausystem.features.tracer;

import de.steamwar.bausystem.region.Region;
import lombok.Cleanup;
import lombok.SneakyThrows;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.util.Vector;

import java.io.*;
import java.util.*;

public class TraceRepository {

    /**
     * Increment this when changing serialisation format
     */
    public static final int SERIALISATION_VERSION = 1;
    public static File tracesFolder = new File(Bukkit.getWorlds().get(0).getWorldFolder(), "traces");

    @SneakyThrows
    protected static int getVersion(File metadataFile) {
        @Cleanup
        ObjectInputStream reader = new ObjectInputStream(new FileInputStream(metadataFile));
        reader.readUTF();
        reader.readUTF();
        reader.readObject();
        try {
            int version = reader.readInt();
            return version;
        } catch (EOFException e) {
            return 0;
        }
    }

    @SneakyThrows
    public static Trace readTrace(File recordsFile) {
        @Cleanup
        ObjectInputStream reader = new ObjectInputStream(new FileInputStream(recordsFile));
        UUID uuid = UUID.fromString(reader.readUTF());
        Region region = Region.getREGION_MAP().get(reader.readUTF());
        Date date = (Date) reader.readObject();
        int serialisationVersion = reader.readInt();
        int recordsCount = reader.readInt();

        return new Trace(uuid, region, date, recordsFile, recordsFile, recordsCount);
    }

    @SneakyThrows
    protected static void writeTrace(Trace trace, List<TNTPoint> records) {
        ObjectOutputStream outputStream = new ObjectOutputStream(new FileOutputStream(trace.getMetadataSaveFile()));
        outputStream.writeUTF(trace.getUuid().toString());
        outputStream.writeUTF(trace.getRegion().getName());
        outputStream.writeObject(trace.getDate());
        outputStream.writeInt(SERIALISATION_VERSION + 1);
        outputStream.writeInt(records.size());

        Map<Integer, List<TNTPoint>> pointsByTNTId = new HashMap<>();
        records.forEach(tntPoint -> {
            pointsByTNTId.computeIfAbsent(tntPoint.getTntId(), integer -> new ArrayList<>()).add(tntPoint);
        });

        for (Map.Entry<Integer, List<TNTPoint>> entry : pointsByTNTId.entrySet()) {
            outputStream.writeInt(entry.getKey());
            outputStream.write(entry.getValue().size());

            for (int i = 0; i < entry.getValue().size(); i++) {
                TNTPoint current = entry.getValue().get(i);
                if (i == 0) {
                    writeTNTPoint(outputStream, current, true);
                    continue;
                }

                TNTPoint last = entry.getValue().get(i - 1);

                boolean writeTickData = true;
                if (last.getTicksSinceStart() + 1 == current.getTicksSinceStart() && last.getFuse() - 1 == current.getFuse()) {
                    writeTickData = false;
                }

                writeTNTPoint(outputStream, current, writeTickData);
            }
        }

        outputStream.flush();
        outputStream.close();
    }

    @SneakyThrows
    private static void writeTNTPoint(ObjectOutputStream outputStream, TNTPoint tntPoint, boolean writeTickData) {
        byte data = 0;
        if (writeTickData) data |= 0x01;
        if (tntPoint.isExplosion()) data |= 0x02;
        if (tntPoint.isInWater()) data |= 0x04;
        if (tntPoint.isAfterFirstExplosion()) data |= 0x08;
        if (tntPoint.isDestroyedBuildArea()) data |= 0x10;
        if (tntPoint.isDestroyedTestBlock()) data |= 0x20;
        outputStream.write(data);

        if (writeTickData) {
            outputStream.writeLong(tntPoint.getTicksSinceStart());
            outputStream.writeInt(tntPoint.getFuse());
        }

        Location location = tntPoint.getLocation();
        outputStream.writeDouble(location.getX());
        outputStream.writeDouble(location.getY());
        outputStream.writeDouble(location.getZ());

        Vector velocity = tntPoint.getVelocity();
        outputStream.writeDouble(velocity.getX());
        outputStream.writeDouble(velocity.getY());
        outputStream.writeDouble(velocity.getZ());
    }

    @SneakyThrows
    protected static TNTPoint readTraceRecord(DataInputStream objectInput) {

        int tntId = objectInput.readInt();
        boolean explosion = objectInput.readBoolean();
        boolean inWater = objectInput.readBoolean();
        boolean afterFirstExplosion = objectInput.readBoolean();
        boolean destroyedBuildArea = objectInput.readBoolean();
        boolean destroyedTestBlock = objectInput.readBoolean();
        long ticksSinceStart = objectInput.readLong();
        int fuse = objectInput.readInt();

        double locX = objectInput.readDouble();
        double locY = objectInput.readDouble();
        double locZ = objectInput.readDouble();
        Location location = new Location(Bukkit.getWorlds().get(0), locX, locY, locZ);

        double velX = objectInput.readDouble();
        double velY = objectInput.readDouble();
        double velZ = objectInput.readDouble();
        Vector velocity = new Vector(velX, velY, velZ);

        return new TNTPoint(tntId, explosion, inWater, afterFirstExplosion, destroyedBuildArea, destroyedTestBlock, ticksSinceStart, fuse, location, velocity, Collections.emptyList());
    }

    @SneakyThrows
    protected static List<TNTPoint> readTraceRecords(Trace trace) {
        File recordsFile = trace.getRecordsSaveFile();
        @Cleanup
        DataInputStream inputStream = new DataInputStream(new FileInputStream(recordsFile));

        List<TNTPoint> records = new ArrayList<>();
        for (int i = 0; i < trace.getRecordsCount(); i++) {
            records.add(readTraceRecord(inputStream));
        }

        Map<Integer, List<TNTPoint>> histories = new HashMap<>();
        for (TNTPoint record : records) {
            int tntId = record.getTntId();
            List<TNTPoint> history = histories.computeIfAbsent(tntId, id -> new ArrayList<>());
            history.add(record);
            record.setHistory(history);
        }

        return records;
    }
}
