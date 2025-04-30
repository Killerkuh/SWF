package de.steamwar.bausystem.utils.cursor;

import de.steamwar.bausystem.utils.RayTraceUtils;
import de.steamwar.entity.REntity;
import de.steamwar.entity.REntityServer;
import de.steamwar.entity.RFallingBlockEntity;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

@Getter
public class RCursor {

    private final REntityServer targetServer;

    private final Player owner;
    private final Material highlightMaterial;
    @Setter
    private Material cursorMaterial;

    private RFallingBlockEntity cursorEntity;

    public RCursor(REntityServer targetServer, Player owner, Material highlightMaterial, Material cursorMaterial) {
        this.targetServer = targetServer;
        this.owner = owner;
        this.highlightMaterial = highlightMaterial;
        this.cursorMaterial = cursorMaterial;

        RCursorManager.getInstance().registerCursor(this);
    }

    public void render() {
        RayTraceUtils.RRayTraceResult rayTraceResult = RayTraceUtils.traceREntity(owner, owner.getLocation(), targetServer.getEntities());
        if (rayTraceResult == null) {
            cursorEntity.die();
            return;
        }

        REntity hitEntity = rayTraceResult.getHitEntity() == cursorEntity ? null : rayTraceResult.getHitEntity();


        Material activeCursorMaterial = hitEntity == null ? cursorMaterial : highlightMaterial;
        Location activeCursorLocation = hitEntity == null ? rayTraceResult.getHitPosition().toLocation(owner.getWorld())
                : new Vector(hitEntity.getX(), hitEntity.getY(), hitEntity.getZ()).toLocation(owner.getWorld());

        if (cursorEntity == null) {
            cursorEntity = new RFallingBlockEntity(targetServer, activeCursorLocation, activeCursorMaterial);
            cursorEntity.setNoGravity(true);
        } else if (cursorEntity.getMaterial() == activeCursorMaterial) {
            cursorEntity.move(activeCursorLocation);
        } else {
            cursorEntity.die();
            cursorEntity = new RFallingBlockEntity(targetServer, activeCursorLocation, activeCursorMaterial);
            cursorEntity.setNoGravity(true);
        }
    }

    public void hide() {
        if (cursorEntity != null) {
            cursorEntity.die();
        }
    }
}
