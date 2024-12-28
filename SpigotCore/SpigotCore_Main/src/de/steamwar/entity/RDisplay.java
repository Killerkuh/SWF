package de.steamwar.entity;

import de.steamwar.core.BountifulWrapper;
import de.steamwar.core.Core;
import lombok.Getter;
import lombok.NonNull;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.EntityType;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class RDisplay extends REntity {

    @Getter
    private Transformation transform = new Transformation(new Vector3f(), new Quaternionf(0, 0, 0, 1), new Vector3f(1, 1, 1), new Quaternionf(0, 0, 0, 1));

    @Getter
    private int interpolationDuration = 0;

    @Getter
    private float viewRange = 1.0F;

    @Getter
    private float shadowRadius = 0.0F;

    @Getter
    private float shadowStrength = 1.0F;

    @Getter
    private float displayWidth = 0.0F;

    @Getter
    private float displayHeight = 0.0F;

    @Getter
    private int interpolationDelay = 0;

    @Getter
    private Display.Billboard billboard = Display.Billboard.FIXED;

    @Getter
    private Color glowColorOverride = null;

    @Getter
    private Display.Brightness brightness = null;

    protected RDisplay(REntityServer server, EntityType entityType, Location location) {
        super(server, entityType, location);
    }

    private static final Object translationWatcher = BountifulWrapper.impl.getDataWatcherObject(10, Vector3f.class);
    private static final Object leftRotationWatcher = BountifulWrapper.impl.getDataWatcherObject(12, Quaternionf.class);
    private static final Object scaleWatcher = BountifulWrapper.impl.getDataWatcherObject(11, Vector3f.class);
    private static final Object rightRotationWatcher = BountifulWrapper.impl.getDataWatcherObject(13, Quaternionf.class);
    public void setTransform(@NonNull Transformation transform) {
        this.transform = transform;
        if (Core.getVersion() >= 20) {
            server.updateEntity(this, getDataWatcherPacket(translationWatcher, transform.getTranslation()));
            server.updateEntity(this, getDataWatcherPacket(leftRotationWatcher, transform.getLeftRotation()));
            server.updateEntity(this, getDataWatcherPacket(scaleWatcher, transform.getScale()));
            server.updateEntity(this, getDataWatcherPacket(rightRotationWatcher, transform.getRightRotation()));
        }
    }

    private static final Object transformationInterpolationDurationWatcher = BountifulWrapper.impl.getDataWatcherObject(9, Integer.class);
    private static final Object positionOrRotationInterpolationDurationWatcher = BountifulWrapper.impl.getDataWatcherObject(10, Integer.class);
    public void setInterpolationDuration(int interpolationDuration) {
        this.interpolationDuration = interpolationDuration;
        if (Core.getVersion() >= 20) {
            server.updateEntity(this, getDataWatcherPacket(transformationInterpolationDurationWatcher, interpolationDuration));
            server.updateEntity(this, getDataWatcherPacket(positionOrRotationInterpolationDurationWatcher, interpolationDuration));
        }
    }

    private static final Object viewRangeWatcher = BountifulWrapper.impl.getDataWatcherObject(17, Float.class);
    public void setViewRange(float viewRange) {
        this.viewRange = viewRange;
        if (Core.getVersion() >= 20) {
            server.updateEntity(this, getDataWatcherPacket(viewRangeWatcher, viewRange));
        }
    }

    private static final Object shadowRadiusWatcher = BountifulWrapper.impl.getDataWatcherObject(18, Float.class);
    public void setShadowRadius(float shadowRadius) {
        this.shadowRadius = shadowRadius;
        if (Core.getVersion() >= 20) {
            server.updateEntity(this, getDataWatcherPacket(shadowRadiusWatcher, shadowRadius));
        }
    }

    private static final Object shadowStrengthWatcher = BountifulWrapper.impl.getDataWatcherObject(19, Float.class);
    public void setShadowStrength(float shadowStrength) {
        this.shadowStrength = shadowStrength;
        if (Core.getVersion() >= 20) {
            server.updateEntity(this, getDataWatcherPacket(shadowStrengthWatcher, shadowStrength));
        }
    }

    private static final Object displayWidthWatcher = BountifulWrapper.impl.getDataWatcherObject(20, Float.class);
    public void setDisplayWidth(float displayWidth) {
        this.displayWidth = displayWidth;
        if (Core.getVersion() >= 20) {
            server.updateEntity(this, getDataWatcherPacket(displayWidthWatcher, displayWidth));
        }
    }

    private static final Object displayHeightWatcher = BountifulWrapper.impl.getDataWatcherObject(21, Float.class);
    public void setDisplayHeight(float displayHeight) {
        this.displayHeight = displayHeight;
        if (Core.getVersion() >= 20) {
            server.updateEntity(this, getDataWatcherPacket(displayHeightWatcher, displayHeight));
        }
    }

    private static final Object interpolationDelayWatcher = BountifulWrapper.impl.getDataWatcherObject(22, Integer.class);
    public void setInterpolationDelay(int interpolationDelay) {
        this.interpolationDelay = interpolationDelay;
        if (Core.getVersion() >= 20) {
            server.updateEntity(this, getDataWatcherPacket(interpolationDelayWatcher, interpolationDelay));
        }
    }

    private static final Object billboardWatcher = BountifulWrapper.impl.getDataWatcherObject(15, Byte.class);
    public void setBillboard(Display.Billboard billboard) {
        this.billboard = billboard;
        if (Core.getVersion() >= 20) {
            server.updateEntity(this, getDataWatcherPacket(billboardWatcher, (byte) billboard.ordinal()));
        }
    }

    private static final Object glowColorOverrideWatcher = BountifulWrapper.impl.getDataWatcherObject(3, Integer.class);
    public void setGlowColorOverride(Color glowColorOverride) {
        this.glowColorOverride = glowColorOverride;
        if (Core.getVersion() >= 20) {
            server.updateEntity(this, getDataWatcherPacket(glowColorOverrideWatcher, glowColorOverride == null ? -1 : glowColorOverride.asARGB()));
        }
    }

    private static final Object brightnessWatcher = BountifulWrapper.impl.getDataWatcherObject(16, Integer.class);
    public void setBrightness(Display.Brightness brightness) {
        this.brightness = brightness;
        if (Core.getVersion() >= 20) {
            if (brightness == null) {
                server.updateEntity(this, getDataWatcherPacket(brightnessWatcher, -1));
            } else {
                int brightnessData = brightness.getBlockLight() << 4 | brightness.getSkyLight() << 20;
                server.updateEntity(this, getDataWatcherPacket(brightnessWatcher, brightnessData));
            }
        }
    }
}
