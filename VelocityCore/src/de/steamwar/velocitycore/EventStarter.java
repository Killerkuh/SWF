/* 
    This file is a part of the SteamWar software.
    
    Copyright (C) 2020  SteamWar.de-Serverteam

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU Affero General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
    GNU Affero General Public License for more details.

    You should have received a copy of the GNU Affero General Public License
    along with this program.  If not, see <https://www.gnu.org/licenses/>.
*/

package de.steamwar.velocitycore;

import de.steamwar.messages.Chatter;
import de.steamwar.messages.Message;
import de.steamwar.persistent.Subserver;
import de.steamwar.sql.EventFight;
import de.steamwar.sql.Team;
import de.steamwar.velocitycore.commands.EventCommand;
import net.kyori.adventure.text.event.ClickEvent;

import java.sql.Timestamp;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.TimeUnit;

import static de.steamwar.persistent.Storage.eventServer;

public class EventStarter {

    private static final Map<Integer, String> spectatePorts = new HashMap<>();

    public static void addSpectateServer(int port, String command) {
        spectatePorts.put(port, command);
    }

    private static final Map<String, Integer> VOTES = new HashMap<>();
    private static final Map<Integer, String> VOTES_REVERSE = new HashMap<>();

    static {
        VOTES.put("MissileWars", 0);
        VOTES.put("TowerRun", 1);
        VOTES.put("TNTLeague", 2);

        VOTES_REVERSE.put(0, "MissileWars");
        VOTES_REVERSE.put(1, "TowerRun");
        VOTES_REVERSE.put(2, "TNTLeague");
    }

    public EventStarter() {
        EventFight.loadAllComingFights();
        VelocityCore.schedule(this::run).repeat(10, TimeUnit.SECONDS).schedule();
    }

    public static Map<Integer, Subserver> getEventServer() {
        return eventServer;
    }

    private void run() {
        eventServer.entrySet().removeIf(entry -> Subserver.getSubserver(entry.getValue().getServer()) == null);
        Queue<EventFight> fights = EventFight.getFights();

        EventFight next;
        while((next = nextFight(fights)) != null){
            Team blue = Team.get(next.getTeamBlue());
            Team red = Team.get(next.getTeamRed());

            //Don't start EventServer if not the event bungee
            String command;
            if(VelocityCore.get().getConfig().isEventmode() || next.getSpectatePort() == null) {
                ArenaMode blueVote = ArenaMode.getByChat(EventCommand.TEAM_VOTES.getOrDefault(blue.getTeamId(), "TowerRun"));
                ArenaMode redVote = ArenaMode.getByChat(EventCommand.TEAM_VOTES.getOrDefault(red.getTeamId(), "TowerRun"));

                ArenaMode mode = blueVote;

                if (!blueVote.getInternalName().equals(redVote.getInternalName())) {
                    mode = ArenaMode.getByChat(VOTES_REVERSE.get(Math.abs(3 - VOTES.get(blueVote.getInternalName()) - VOTES.get(redVote.getInternalName()))));
                }

                next.update(
                        next.getStartTime(),
                        mode.getInternalName(),
                        mode.getRandomMap(),
                        next.getTeamBlue(),
                        next.getTeamRed(),
                        next.getSpectatePort()
                );

                ServerStarter starter = new ServerStarter().event(next);

                starter.callback(subserver -> {
                    eventServer.put(blue.getTeamId(), subserver);
                    eventServer.put(red.getTeamId(), subserver);
                }).start();

                command = "/event " + blue.getTeamKuerzel();
            } else {
                command = "/" + spectatePorts.get(next.getSpectatePort());
            }
            Chatter.broadcast().system("EVENT_FIGHT_BROADCAST", new Message("EVENT_FIGHT_BROADCAST_HOVER"), ClickEvent.runCommand(command), blue.getTeamColor(), blue.getTeamName(), red.getTeamColor(), red.getTeamName());
        }
    }

    private EventFight nextFight(Queue<EventFight> fights){
        EventFight next = fights.peek();
        if(next == null)
            return null;

        if(!next.getStartTime().before(new Timestamp(System.currentTimeMillis())))
            return null;

        return fights.poll();
    }
}
