package de.steamwar.bausystem.features.world;

import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.region.GlobalRegion;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.region.flags.Flag;
import de.steamwar.bausystem.shared.Pair;
import de.steamwar.bausystem.utils.ScoreboardElement;
import de.steamwar.linkage.Linked;
import de.steamwar.scoreboard.SWScoreboard;
import de.steamwar.scoreboard.ScoreboardCallback;
import org.apache.commons.lang3.tuple.MutableTriple;
import org.apache.commons.lang3.tuple.Triple;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.*;

@Linked
public class BauScoreboard implements Listener {

    private static final Map<ScoreboardElement.ScoreboardGroup, List<ScoreboardElement>> ELEMENTS = new HashMap<>();
    private static final Map<Player, Map<String, MutableTriple<ScoreboardElement.ScoreboardGroup, Integer, String>>> ADDITIONAL_SCOREBOARD_LINES = new HashMap<>();

    public static void addElement(ScoreboardElement scoreboardElement) {
        List<ScoreboardElement> elements = ELEMENTS.computeIfAbsent(scoreboardElement.getGroup(), scoreboardGroup -> new ArrayList<>());
        elements.add(scoreboardElement);
        elements.sort(Comparator.comparingInt(ScoreboardElement::order));
    }

    public static void setAdditionalElement(Player player, String key, ScoreboardElement.ScoreboardGroup group, int priority, String value) {
        Map<String, MutableTriple<ScoreboardElement.ScoreboardGroup, Integer, String>> playerElements = ADDITIONAL_SCOREBOARD_LINES.computeIfAbsent(player, player1 -> new HashMap<>());
        if (value == null || value.isBlank()) {
            playerElements.remove(key);
            return;
        }
        MutableTriple<ScoreboardElement.ScoreboardGroup, Integer, String> element = playerElements.computeIfAbsent(key, s -> new MutableTriple<>(null, null, null));
        element.setLeft(group);
        element.setMiddle(priority);
        element.setRight(value);
    }

    @EventHandler
    public void handlePlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        SWScoreboard.createScoreboard(player, new ScoreboardCallback() {
            @Override
            public HashMap<String, Integer> getData() {
                Region region = Region.getRegion(player.getLocation());

                List<String> elements = new ArrayList<>();
                calcGroup(elements, null, region, ScoreboardElement.ScoreboardGroup.HEADER);
                calcGroup(elements, "§1", region, ScoreboardElement.ScoreboardGroup.REGION);
                calcGroup(elements, "§2", region, ScoreboardElement.ScoreboardGroup.OTHER);
                calcGroup(elements, "§3", region, ScoreboardElement.ScoreboardGroup.FOOTER);

                int i = elements.size();
                HashMap<String, Integer> result = new HashMap<>();
                for (String s : elements) {
                    result.put(s, i--);
                }
                return result;
            }

            private void calcGroup(List<String> elements, String separator, Region region, ScoreboardElement.ScoreboardGroup group) {
                List<String> groupElements = new ArrayList<>();
                if (ELEMENTS.containsKey(group)) {
                    for (ScoreboardElement element : ELEMENTS.get(group)) {
                        groupElements.add(element.get(region, player));
                    }
                }
                if (ADDITIONAL_SCOREBOARD_LINES.containsKey(player)) {
                    ADDITIONAL_SCOREBOARD_LINES.get(player).values()
                            .stream()
                            .filter(triple -> triple.getLeft() == group)
                            .sorted(Comparator.comparing(MutableTriple::getMiddle))
                            .forEach(triple -> {
                                groupElements.add(triple.getRight());
                            });
                }
                groupElements.removeIf(Objects::isNull);
                if (!groupElements.isEmpty()) {
                    if (separator != null) elements.add(separator);
                    elements.addAll(groupElements);
                }
            }

            @Override
            public String getTitle() {
                Region region = Region.getRegion(player.getLocation());
                if (GlobalRegion.getInstance() == region) return "§eSteam§8War";
                String colorCode = BauSystem.MESSAGE.parse(region.get(Flag.COLOR).getChatValue(), player).substring(0, 2);
                return colorCode + "■ §eSteam§8War " + colorCode + "■"; // ■
            }
        });
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        ADDITIONAL_SCOREBOARD_LINES.remove(event.getPlayer());
    }
}
