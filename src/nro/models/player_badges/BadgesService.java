package nro.models.player_badges;

import nro.models.player.Player;

/**
 *
 * @author By Mr Blue
 * 
 */

public class BadgesService {

    public static void turnOnBadges(Player player, int id) {
        player.dataBadges.clear();
        player.badges.idBadges = -1;
    }

}
