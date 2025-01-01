package de.steamwar.entity;

import de.steamwar.core.BountifulWrapper;
import de.steamwar.core.Core;
import lombok.Getter;
import lombok.NonNull;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.EntityType;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.function.Consumer;

@Getter
public abstract class RDisplay extends REntity {

    private Transformation transform = new Transformation(new Vector3f(), new Quaternionf(0, 0, 0, 1), new Vector3f(1, 1, 1), new Quaternionf(0, 0, 0, 1));

    private int interpolationDuration = 0;

    private float viewRange = 1.0F;

    private float shadowRadius = 0.0F;

    private float shadowStrength = 1.0F;

    private float displayWidth = 0.0F;

    private float displayHeight = 0.0F;

    private int interpolationDelay = 0;

    private Display.Billboard billboard = Display.Billboard.FIXED;

    private Color glowColorOverride = null;

    private Display.Brightness brightness = null;

    protected RDisplay(REntityServer server, EntityType entityType, Location location) {
        super(server, entityType, location);
    }

    @Override
    protected void postSpawn(Consumer<Object> packetSink) {
        super.postSpawn(packetSink);
        Bukkit.getScheduler().runTaskLater(Core.getInstance(), () -> {
            sendTransform(packetSink);
            sendInterpolationDuration(packetSink);
            sendViewRange(packetSink);
            sendShadowRadius(packetSink);
            sendShadowStrength(packetSink);
            sendDisplayWidth(packetSink);
            sendDisplayHeight(packetSink);
            sendInterpolationDelay(packetSink);
            sendBillboard(packetSink);
            sendGlowColorOverride(packetSink);
            sendBrightness(packetSink);
        }, 0);
    }

    public void setTransform(@NonNull Transformation transform) {
        this.transform = transform;
        if (Core.getVersion() >= 20) {
            sendTransform(o -> server.updateEntity(this, o));
        }
    }

    private static final Object translationWatcher = BountifulWrapper.impl.getDataWatcherObject(10, Vector3f.class);
    private static final Object leftRotationWatcher = BountifulWrapper.impl.getDataWatcherObject(12, Quaternionf.class);
    private static final Object scaleWatcher = BountifulWrapper.impl.getDataWatcherObject(11, Vector3f.class);
    private static final Object rightRotationWatcher = BountifulWrapper.impl.getDataWatcherObject(13, Quaternionf.class);
    private void sendTransform(Consumer<Object> packetSink) {
        packetSink.accept(getDataWatcherPacket(translationWatcher, transform.getTranslation()));
        packetSink.accept(getDataWatcherPacket(leftRotationWatcher, transform.getLeftRotation()));
        packetSink.accept(getDataWatcherPacket(scaleWatcher, transform.getScale()));
        packetSink.accept(getDataWatcherPacket(rightRotationWatcher, transform.getRightRotation()));
    }

    public void setInterpolationDuration(int interpolationDuration) {
        this.interpolationDuration = interpolationDuration;
        if (Core.getVersion() >= 20) {
            sendInterpolationDuration(o -> server.updateEntity(this, o));
        }
    }

    private static final Object transformationInterpolationDurationWatcher = BountifulWrapper.impl.getDataWatcherObject(8, Integer.class);
    private static final Object positionOrRotationInterpolationDurationWatcher = BountifulWrapper.impl.getDataWatcherObject(9, Integer.class);
    private void sendInterpolationDuration(Consumer<Object> packetSink) {
        packetSink.accept(getDataWatcherPacket(transformationInterpolationDurationWatcher, interpolationDuration));
        packetSink.accept(getDataWatcherPacket(positionOrRotationInterpolationDurationWatcher, interpolationDuration));
    }

    public void setViewRange(float viewRange) {
        this.viewRange = viewRange;
        if (Core.getVersion() >= 20) {
            sendViewRange(o -> server.updateEntity(this, o));
        }
    }

    private static final Object viewRangeWatcher = BountifulWrapper.impl.getDataWatcherObject(16, Float.class);
    private void sendViewRange(Consumer<Object> packetSink) {
        packetSink.accept(getDataWatcherPacket(viewRangeWatcher, viewRange));
    }

    public void setShadowRadius(float shadowRadius) {
        this.shadowRadius = shadowRadius;
        if (Core.getVersion() >= 20) {
            sendShadowRadius(o -> server.updateEntity(this, o));
        }
    }

    private static final Object shadowRadiusWatcher = BountifulWrapper.impl.getDataWatcherObject(17, Float.class);
    private void sendShadowRadius(Consumer<Object> packetSink) {
        packetSink.accept(getDataWatcherPacket(shadowRadiusWatcher, shadowRadius));
    }

    public void setShadowStrength(float shadowStrength) {
        this.shadowStrength = shadowStrength;
        if (Core.getVersion() >= 20) {
            sendShadowStrength(o -> server.updateEntity(this, o));
        }
    }

    private static final Object shadowStrengthWatcher = BountifulWrapper.impl.getDataWatcherObject(18, Float.class);
    private void sendShadowStrength(Consumer<Object> packetSink) {
        packetSink.accept(getDataWatcherPacket(shadowStrengthWatcher, shadowStrength));
    }

    public void setDisplayWidth(float displayWidth) {
        this.displayWidth = displayWidth;
        if (Core.getVersion() >= 20) {
            sendDisplayWidth(o -> server.updateEntity(this, o));
        }
    }

    private static final Object displayWidthWatcher = BountifulWrapper.impl.getDataWatcherObject(19, Float.class);
    private void sendDisplayWidth(Consumer<Object> packetSink) {
        packetSink.accept(getDataWatcherPacket(displayWidthWatcher, displayWidth));
    }

    public void setDisplayHeight(float displayHeight) {
        this.displayHeight = displayHeight;
        if (Core.getVersion() >= 20) {
            sendDisplayHeight(o -> server.updateEntity(this, o));
        }
    }

    private static final Object displayHeightWatcher = BountifulWrapper.impl.getDataWatcherObject(20, Float.class);
    private void sendDisplayHeight(Consumer<Object> packetSink) {
        packetSink.accept(getDataWatcherPacket(displayHeightWatcher, displayHeight));
    }

    public void setInterpolationDelay(int interpolationDelay) {
        this.interpolationDelay = interpolationDelay;
        if (Core.getVersion() >= 20) {
            sendInterpolationDelay(o -> server.updateEntity(this, o));
        }
    }

    private static final Object interpolationDelayWatcher = BountifulWrapper.impl.getDataWatcherObject(7, Integer.class);
    private void sendInterpolationDelay(Consumer<Object> packetSink) {
        packetSink.accept(getDataWatcherPacket(interpolationDelayWatcher, interpolationDelay));
    }

    public void setBillboard(Display.Billboard billboard) {
        this.billboard = billboard;
        if (Core.getVersion() >= 20) {
            sendBillboard(o -> server.updateEntity(this, o));
        }
    }

    private static final Object billboardWatcher = BountifulWrapper.impl.getDataWatcherObject(14, Byte.class);
    private void sendBillboard(Consumer<Object> packetSink) {
        packetSink.accept(getDataWatcherPacket(billboardWatcher, (byte) billboard.ordinal()));
    }

    public void setGlowColorOverride(Color glowColorOverride) {
        this.glowColorOverride = glowColorOverride;
        if (Core.getVersion() >= 20) {
            sendGlowColorOverride(o -> server.updateEntity(this, o));
        }
    }

    private static final Object glowColorOverrideWatcher = BountifulWrapper.impl.getDataWatcherObject(21, Integer.class);
    private void sendGlowColorOverride(Consumer<Object> packetSink) {
        packetSink.accept(getDataWatcherPacket(glowColorOverrideWatcher, glowColorOverride));
    }

    public void setBrightness(Display.Brightness brightness) {
        this.brightness = brightness;
        if (Core.getVersion() >= 20) {
            sendBrightness(o -> server.updateEntity(this, o));
        }
    }

    private static final Object brightnessWatcher = BountifulWrapper.impl.getDataWatcherObject(15, Integer.class);
    private void sendBrightness(Consumer<Object> packetSink) {
        if (brightness == null) {
            packetSink.accept(getDataWatcherPacket(brightnessWatcher, -1));
        } else {
            int brightnessData = brightness.getBlockLight() << 4 | brightness.getSkyLight() << 20;
            packetSink.accept(getDataWatcherPacket(brightnessWatcher, brightnessData));
        }
    }
}
