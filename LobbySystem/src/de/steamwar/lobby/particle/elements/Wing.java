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

package de.steamwar.lobby.particle.elements;

import de.steamwar.lobby.particle.BodyFrame;
import de.steamwar.lobby.particle.BodyMotion;
import de.steamwar.lobby.particle.ParticleElement;
import de.steamwar.lobby.particle.ParticleTickData;
import de.steamwar.lobby.particle.WingDesign;
import org.bukkit.Location;
import org.bukkit.util.Vector;

public class Wing extends DelegatingParticleElement {

    public enum Motion {
        NONE,
        FLAP_SLOW,
        FLAP_FAST,
        // One wing beat after each jump and none otherwise; only for a reward
        JUMP_BEAT,
    }

    // Wings stand slightly open when idle and open further the faster the player moves
    private static final double IDLE_OPEN_DEGREES = 5;
    private static final double MOVING_OPEN_DEGREES = 15;
    private static final double FULL_OPEN_SPEED = 0.6;
    private static final double FLAP_DEGREES = 25;
    private static final int JUMP_BEAT_TICKS = 10;

    private double size;
    private WingDesign wingDesign;
    // Colour each point by its distance from the spine instead of by time
    private boolean colorAlongWing;
    // Share of the points shown each tick, in percent; below 100 the wing twinkles
    private int density = 100;
    private Motion motion = Motion.NONE;
    // An extra beat after each jump on top of the motion
    private boolean beatOnJump;
    private double widest;

    public Wing(ParticleElement particleElement, double size, WingDesign wingDesign) {
        super(particleElement);
        this.size = size;
        this.wingDesign = wingDesign;
    }

    public Wing(ParticleElement particleElement, double size, WingDesign wingDesign, boolean colorAlongWing, int density, Motion motion) {
        this(particleElement, size, wingDesign);
        this.colorAlongWing = colorAlongWing;
        this.density = density;
        this.motion = motion;
        for (Vector vector : wingDesign.getVectors()) {
            widest = Math.max(widest, Math.abs(vector.getX()));
        }
    }

    public Wing(ParticleElement particleElement, double size, WingDesign wingDesign, boolean colorAlongWing, int density, Motion motion, boolean beatOnJump) {
        this(particleElement, size, wingDesign, colorAlongWing, density, motion);
        this.beatOnJump = beatOnJump;
    }

    @Override
    public void tick(ParticleTickData particleTickData) {
        if (motion == Motion.JUMP_BEAT && BodyMotion.ticksSinceJump(particleTickData.getPlayer()) > JUMP_BEAT_TICKS) {
            return;
        }
        double ticks = particleTickData.getDeg() * 10;
        double open = Math.toRadians(openDegrees(particleTickData, ticks));
        double cos = Math.cos(open), sin = Math.sin(open);
        double sneak = particleTickData.getPlayer().isSneaking() ? 0.5 : 0;

        BodyFrame frame = particleTickData.getFrame();
        if (frame != null) {
            // Half a block behind the back, so the wings stay on the back even while gliding
            Location base = particleTickData.getLocation();
            for (Vector dVector : wingDesign.getVectors()) {
                if (hidden()) continue;
                double out = dVector.getX() * size;
                Vector local = frame.local(out * cos, 0.6 + dVector.getY() * size - sneak, -0.5 - Math.abs(out) * sin);
                particleElement.tick(shaded(particleTickData, dVector).withLocation(base.clone().add(local)));
            }
            return;
        }
        for (Vector dVector : wingDesign.getVectors()) {
            if (hidden()) continue;
            double out = dVector.getX() * size;
            Vector vector = new Vector(out * cos, 0.6 + dVector.getY() * size - sneak, 0.5 + Math.abs(out) * sin);
            vector.rotateAroundY(Math.toRadians(BodyMotion.yaw(particleTickData.getPlayer()) * -1));
            vector.setX(-vector.getX());
            vector.setZ(-vector.getZ());
            Location location = particleTickData.getPlayer().getLocation().clone().add(vector);
            ParticleTickData current = shaded(particleTickData, dVector).withLocation(location);
            particleElement.tick(current);
        }
    }

    // How far each half is turned back around the spine; flapping swings it back and forth
    private double openDegrees(ParticleTickData particleTickData, double ticks) {
        double speed = Math.min(1, BodyMotion.speed(particleTickData.getPlayer()) / FULL_OPEN_SPEED);
        double open = IDLE_OPEN_DEGREES + (MOVING_OPEN_DEGREES - IDLE_OPEN_DEGREES) * speed;
        if (beatOnJump) {
            open += jumpBeat(particleTickData);
        }
        return switch (motion) {
            case FLAP_SLOW -> open + FLAP_DEGREES * Math.sin(2 * Math.PI * ticks / 20);
            case FLAP_FAST -> open + FLAP_DEGREES * Math.sin(2 * Math.PI * ticks / 10);
            case JUMP_BEAT -> open + jumpBeat(particleTickData);
            default -> open;
        };
    }

    // One swing back and forth during the ticks after a jump
    private double jumpBeat(ParticleTickData particleTickData) {
        long sinceJump = BodyMotion.ticksSinceJump(particleTickData.getPlayer());
        return sinceJump > JUMP_BEAT_TICKS ? 0 : FLAP_DEGREES * Math.sin(Math.PI * sinceJump / JUMP_BEAT_TICKS);
    }

    // Full wings never draw a random number, so presets keep their exact look
    private boolean hidden() {
        return density < 100 && RANDOM.nextInt(100) >= density;
    }

    private ParticleTickData shaded(ParticleTickData particleTickData, Vector point) {
        if (!colorAlongWing || widest == 0) {
            return particleTickData;
        }
        return particleTickData.withShade(Math.abs(point.getX()) / widest);
    }
}
