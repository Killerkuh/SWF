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

package de.steamwar.bausystem.features.techhider;

import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.features.hullhider.HullHiderCommand;
import de.steamwar.bausystem.features.xray.XrayCommand;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.utils.ScoreboardElement;
import de.steamwar.linkage.Linked;
import de.steamwar.linkage.LinkedInstance;
import org.bukkit.entity.Player;

/**
 * Shows which of /techhider, /xray and /hullhider is active, at most one of them can be per region.
 */
@Linked
public class ViewScoreboardElement implements ScoreboardElement {

    @LinkedInstance
    public TechHiderCommand techHiderCommand;

    @LinkedInstance
    public XrayCommand xrayCommand;

    @LinkedInstance
    public HullHiderCommand hullHiderCommand;

    @Override
    public ScoreboardGroup getGroup() {
        return ScoreboardGroup.OTHER;
    }

    @Override
    public int order() {
        return 0;
    }

    @Override
    public String get(Region region, Player p) {
        String view;
        if (techHiderCommand.isActive(region, p)) {
            view = "TechHider";
        } else if (xrayCommand.isActive(region, p)) {
            view = "XRay";
        } else if (hullHiderCommand.isActive(region, p)) {
            view = "HullHider";
        } else {
            return null;
        }
        return "§e" + BauSystem.MESSAGE.parse("SCOREBOARD_VIEW", p, view);
    }
}
