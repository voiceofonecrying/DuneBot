package model.factions;

import constants.Emojis;
import model.Game;
import model.Territory;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;

public class GuildFaction extends Faction {
    private boolean allySpiceForShipping;

    public GuildFaction(String player, String userName) throws IOException {
        super("Guild", player, userName);

        this.spice = 5;
        this.freeRevival = 1;
        this.emoji = Emojis.GUILD;
        this.forceEmoji = Emojis.GUILD_TROOP;
        this.highThreshold = 5;
        this.lowThreshold = 4;
        this.occupiedIncome = 2;
        this.homeworld = "Junction";
        allySpiceForShipping = false;
    }

    @Override
    public void joinGame(@NotNull Game game) {
        super.joinGame(game);
        Territory junction = game.getTerritories().addHomeworld(game, homeworld, name);
        if (!game.hasSpiceHarvest()) {
            game.getTerritories().get("Tuek's Sietch").addForces("Guild", 5);
            junction.addForces(name, 15);
        } else {
            junction.addForces(name, 20);
        }
        game.getHomeworlds().put(name, homeworld);
    }

    public boolean isAllySpiceForShipping() {
        return allySpiceForShipping;
    }

    public void setAllySpiceForShipping(boolean allySpiceForShipping) {
        this.allySpiceForShipping = allySpiceForShipping;
    }

    @Override
    public int getShippingSupport() {
        return allySpiceForShipping ? getSpiceForAlly() : 0;
    }

    @Override
    public String getSpiceSupportPhasesString() {
        return allySpiceForShipping ? " for bidding and shipping!" : " for bidding only!";
    }
}
