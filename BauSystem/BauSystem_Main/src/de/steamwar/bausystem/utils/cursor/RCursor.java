package de.steamwar.bausystem.utils.cursor;

import de.steamwar.bausystem.utils.RayTraceUtils;
import de.steamwar.entity.REntity;
import de.steamwar.entity.REntityServer;
import de.steamwar.entity.RFallingBlockEntity;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.block.Action;
import org.bukkit.util.Vector;
import yapion.hierarchy.types.YAPIONType;

import java.util.function.BiConsumer;
import java.util.function.BiFunction;

@Getter
public class RCursor {
    private final World WORLD = Bukkit.getWorlds().get(0);

    private final REntityServer targetServer;
    private final REntityServer cursorServer;

    private final Player owner;
    private final Material highlightMaterial;
    private final ClickHandler onClickHandler;

    private RFallingBlockEntity cursorEntity;

    private Location cursorLocation;
    private boolean isHittingEntity = false;

    @Setter
    private Material cursorMaterial;
    @Setter
    private CursorMode cursorMode;
    private boolean visible = true;



    public RCursor(REntityServer targetServer, Player owner, Material highlightMaterial, Material cursorMaterial, CursorMode cursorMode, ClickHandler onClickHandler) {
        this.targetServer = targetServer;
        this.owner = owner;
        this.highlightMaterial = highlightMaterial;
        this.cursorMaterial = cursorMaterial;
        this.cursorMode = cursorMode;
        this.onClickHandler = onClickHandler;

        cursorServer = new REntityServer();
        cursorServer.addPlayer(owner);

        RCursorManager.getInstance().registerCursor(this);
    }

    public void render() {
        if (!visible) return;

        RayTraceUtils.RRayTraceResult rayTraceResult = RayTraceUtils.traceREntity(owner, owner.getLocation(), targetServer.getEntities());
        if (rayTraceResult == null) {
            if(cursorEntity != null) cursorEntity.die();
            cursorEntity = null;
            return;
        }

        REntity hitEntity = rayTraceResult.getHitEntity() == cursorEntity ? null : rayTraceResult.getHitEntity();


        Material activeCursorMaterial = hitEntity == null ? cursorMaterial : highlightMaterial;
        Location activeCursorLocation = hitEntity == null ? cursorMode.positionTransform.apply(owner, rayTraceResult).toLocation(WORLD)
                : new Vector(hitEntity.getX(), hitEntity.getY(), hitEntity.getZ()).toLocation(WORLD);

        cursorLocation = activeCursorLocation;
        isHittingEntity = hitEntity != null;

        if (cursorEntity == null) {
            cursorEntity = new RFallingBlockEntity(cursorServer, activeCursorLocation, activeCursorMaterial);
            cursorEntity.setNoGravity(true);
        } if (cursorEntity.getMaterial() == activeCursorMaterial) {
            cursorEntity.move(activeCursorLocation);
        } else {
            cursorEntity.die();
            cursorEntity = new RFallingBlockEntity(cursorServer, activeCursorLocation, activeCursorMaterial);
            cursorEntity.setNoGravity(true);
            if(activeCursorMaterial == highlightMaterial) {
                cursorEntity.setGlowing(true);
            }
        }
    }

    public void hide() {
        visible = false;
        if (cursorEntity != null) {
            cursorEntity.die();
            cursorEntity = null;
        }
    }

    public void show() {
        visible = true;
    }

    void handleClick(Action action) {
        if(!visible || cursorLocation == null) return;

        onClickHandler.handle(cursorLocation, isHittingEntity, action);
    }

    public void close() {
        cursorServer.close();
        RCursorManager.getInstance().unregisterCursor(this);
    }

    @AllArgsConstructor
    public enum CursorMode {
        FREE((player, rayTraceResult) -> {
            Vector pos = rayTraceResult.getHitPosition();

            BlockFace face = rayTraceResult.getHitBlockFace();
            if (face != null) {
                switch (face) {
                    case DOWN:
                        pos.setY(pos.getY() - 0.98);
                        break;
                    case EAST:
                        pos.setX(pos.getX() + 0.49);
                        break;
                    case WEST:
                        pos.setX(pos.getX() - 0.49);
                        break;
                    case NORTH:
                        pos.setZ(pos.getZ() - 0.49);
                        break;
                    case SOUTH:
                        pos.setZ(pos.getZ() + 0.49);
                        break;
                    default:
                        break;
                }

                if (face.getModY() == 0 && player.isSneaking()) {
                    pos.setY(pos.getY() - 0.49);
                }
            }

            if (!player.isSneaking()) {
                pos.setX(pos.getBlockX() + 0.5);
                if (face == null || face.getModY() == 0)
                    pos.setY(pos.getBlockY() + 0.0);
                pos.setZ(pos.getBlockZ() + 0.5);
            }

            return pos;
        }),
        BLOCK_ALIGNED((player, rayTraceResult) -> {
            Vector pos = rayTraceResult.getHitPosition();

            BlockFace face = rayTraceResult.getHitBlockFace();
            if (face != null) {
                switch (face) {
                    case DOWN:
                        pos.setY(pos.getY() - 0.98);
                        break;
                    case EAST:
                        pos.setX(pos.getX() + 0.49);
                        break;
                    case WEST:
                        pos.setX(pos.getX() - 0.49);
                        break;
                    case NORTH:
                        pos.setZ(pos.getZ() - 0.49);
                        break;
                    case SOUTH:
                        pos.setZ(pos.getZ() + 0.49);
                        break;
                    default:
                        break;
                }
            }

            pos.setX(pos.getBlockX() + 0.5);
            if (pos.getY() - pos.getBlockY() != 0 && face == BlockFace.UP) {
                pos.setY(pos.getBlockY() + 1.0);
            } else {
                pos.setY(pos.getBlockY());
            }
            pos.setZ(pos.getBlockZ() + 0.5);
            return pos;
        });


        private final BiFunction<Player, RayTraceUtils.RRayTraceResult, Vector> positionTransform;
    }

    public interface ClickHandler{
        public void handle(Location cursorLocation, boolean didHitEntity, Action action);
    }
}
