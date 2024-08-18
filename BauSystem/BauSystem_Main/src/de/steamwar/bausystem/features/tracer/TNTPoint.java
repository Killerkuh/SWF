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

package de.steamwar.bausystem.features.tracer;

import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.region.utils.RegionExtensionType;
import de.steamwar.bausystem.region.utils.RegionType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.util.Vector;

import java.io.Externalizable;
import java.io.IOException;
import java.io.ObjectInput;
import java.io.ObjectOutput;
import java.util.List;
import java.util.Optional;

/**
 * Recording of a tnt at a specific tick
 */
@Getter
public class TNTPoint implements Externalizable {
    /**
     * Unique number to identify records being of the same tnt
     */
    private int tntId;

    /**
     * Whether this is a record of a tnt explosion or an entity
     */
    private boolean explosion;

    /**
     * Whether this is a record of a tnt that was in water
     */
    private boolean inWater;

    /**
     * Whether this record was taken after the first tnt exploded
     */
    private boolean afterFirstExplosion;

    /**
     * Whether this record has destroyed blocks in build area
     */
    private boolean destroyedBuildArea;

    /**
     * Whether this record has destroyed blocks in testblock area
     */
    private boolean destroyedTestBlock;

    /**
     * Tick offset, from this record being taken to the start of the trace
     */
    private long ticksSinceStart;

    /**
     * Fuse ticks of the recorded tnt (0 if this is an explosion)
     */
    private int fuse;

    /**
     * Location of the recorded tnt
     */
    private Location location;

    /**
     * Velocity of the recorded tnt
     */
    private Vector velocity;

    /**
     * List of all tnt records, that are represent the same tnt
     */
    private List<TNTPoint> history;

    /**
     * Constructor for deserialization only !! Do not Call !!
     */
    protected TNTPoint(int tntId, boolean explosion,
                       boolean inWater,
                       boolean afterFirstExplosion,
                       boolean destroyedBuildArea,
                       boolean destroyedTestBlock,
                       long ticksSinceStart,
                       int fuse,
                       Location location,
                       Vector velocity) {
        this.tntId = tntId;
        this.explosion = explosion;
        this.inWater = inWater;
        this.afterFirstExplosion = afterFirstExplosion;
        this.destroyedBuildArea = destroyedBuildArea;
        this.destroyedTestBlock = destroyedTestBlock;
        this.ticksSinceStart = ticksSinceStart;
        this.fuse = fuse;
        this.location = location;
        this.velocity = velocity;
    }

    /**
     *
     */
    public TNTPoint(int tntId, TNTPrimed tnt, boolean explosion, boolean afterFirstExplosion, long ticksSinceStart,
                    List<TNTPoint> history, List<Block> destroyedBlocks) {
        this.tntId = tntId;
        this.explosion = explosion;
        this.inWater = tnt.isInWater();
        this.afterFirstExplosion = afterFirstExplosion;
        this.ticksSinceStart = ticksSinceStart;
        fuse = tnt.getFuseTicks();
        location = tnt.getLocation();
        velocity = tnt.getVelocity();
        this.history = history;

        boolean buildDestroy = false;
        boolean testblockDestroy = false;
        for (Block destroyedBlock : destroyedBlocks) {
            if (Region.getRegion(destroyedBlock.getLocation()).inRegion(destroyedBlock.getLocation(), RegionType.BUILD,
                    RegionExtensionType.EXTENSION)) {
                buildDestroy = true;
            }
            if (Region.getRegion(destroyedBlock.getLocation()).inRegion(destroyedBlock.getLocation(),
                    RegionType.TESTBLOCK, RegionExtensionType.EXTENSION)) {
                testblockDestroy = true;
            }
        }

        destroyedBuildArea = buildDestroy;
        destroyedTestBlock = testblockDestroy;
    }

    /**
     * Method for getting the next record of the tnt represented by this record
     *
     * @return the next record
     */
    public Optional<TNTPoint> getNext() {
        int index = history.indexOf(this);
        return index == history.size() - 1 ? Optional.empty() : Optional.of(history.get(index + 1));
    }

    /**
     * Method for getting the previous record of the tnt represented by this record
     *
     * @return the previous record
     */
    public Optional<TNTPoint> getPrevious() {
        int index = history.indexOf(this);
        return index == 0 ? Optional.empty() : Optional.of(history.get(index - 1));
    }

    /**
     * Internal methode for setting the history of this record
     * during deserialization.
     *
     * @param history
     */
    void setHistory(List<TNTPoint> history) {
        this.history = history;
    }

    @Override
    public void writeExternal(ObjectOutput objectOutput) throws IOException {
        objectOutput.writeInt(tntId);
        objectOutput.writeBoolean(explosion);
        objectOutput.writeBoolean(inWater);
        objectOutput.writeBoolean(afterFirstExplosion);
        objectOutput.writeBoolean(destroyedBuildArea);
        objectOutput.writeBoolean(destroyedTestBlock);
        objectOutput.writeLong(ticksSinceStart);
        objectOutput.writeInt(fuse);
        objectOutput.writeDouble(location.getX());
        objectOutput.writeDouble(location.getY());
        objectOutput.writeDouble(location.getZ());
        objectOutput.writeDouble(velocity.getX());
        objectOutput.writeDouble(velocity.getY());
        objectOutput.writeDouble(velocity.getZ());
    }

    @Override
    public void readExternal(ObjectInput objectInput) throws IOException {
        tntId = objectInput.readInt();
        explosion = objectInput.readBoolean();
        inWater = objectInput.readBoolean();
        afterFirstExplosion = objectInput.readBoolean();
        destroyedBuildArea = objectInput.readBoolean();
        destroyedTestBlock = objectInput.readBoolean();
        ticksSinceStart = objectInput.readLong();
        fuse = objectInput.readInt();
        double locX = objectInput.readDouble();
        double locY = objectInput.readDouble();
        double locZ = objectInput.readDouble();
        location = new Location(Bukkit.getWorlds().get(0), locX, locY, locZ);
        double velX = objectInput.readDouble();
        double velY = objectInput.readDouble();
        double velZ = objectInput.readDouble();
        velocity = new Vector(velX, velY, velZ);
    }

    @Override
    public String toString() {
        return "TNTPoint{" +
                "tntId=" + tntId +
                ", explosion=" + explosion +
                ", inWater=" + inWater +
                ", afterFirstExplosion=" + afterFirstExplosion +
                ", destroyedBuildArea=" + destroyedBuildArea +
                ", destroyedTestBlock=" + destroyedTestBlock +
                ", ticksSinceStart=" + ticksSinceStart +
                ", fuse=" + fuse +
                ", location=" + location +
                ", velocity=" + velocity +
                '}';
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof TNTPoint)) return false;
        TNTPoint record = (TNTPoint) obj;
        if (record.getTntId() != tntId) return false;
        if (record.getFuse() != fuse) return false;
        if (record.getTicksSinceStart() != ticksSinceStart) return false;
        if (record.isExplosion() != explosion) return false;
        if (!record.getLocation().equals(location)) return false;
        if (!record.getVelocity().equals(velocity)) return false;
        return true;
    }
}
