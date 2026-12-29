package controller.buttons;

import controller.DiscordGame;
import exceptions.ChannelNotFoundException;
import exceptions.InvalidGameStateException;
import model.Game;
import model.SpiceHarvest;
import model.factions.Faction;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;

import java.io.IOException;

public class SpiceHarvestButtons implements Pressable {
    // Buttons handled by this class must begin with "spiceharvest"
    // And any button that begins with "spiceharvest" must be handled by this class
    public static void press(ButtonInteractionEvent event, Game game, DiscordGame discordGame) throws ChannelNotFoundException, InvalidGameStateException, IOException {
        String id = event.getComponentId();
        if (!id.startsWith(SpiceHarvest.PREFIX))
            return;

        SpiceHarvest harvest = game.getSpiceHarvest();
        if (harvest == null || harvest.isPhaseComplete())
            throw new InvalidGameStateException("There is no active Spice Harvest.");

        Faction actor = ButtonManager.getButtonPresser(event, game);
        if (actor == null)
            throw new InvalidGameStateException("Only participating factions can make this choice.");

        int separator = id.lastIndexOf(':');
        if (separator <= SpiceHarvest.PREFIX.length())
            throw new InvalidGameStateException("Invalid Spice Harvest button.");
        String token = id.substring(SpiceHarvest.PREFIX.length(), separator);
        int index;
        try {
            index = Integer.parseInt(id.substring(separator + 1));
        } catch (NumberFormatException invalid) {
            throw new InvalidGameStateException("Invalid Spice Harvest button index.");
        }

        String reply = harvest.choose(game, actor.getName(), token, index);
        discordGame.queueMessage(reply);
        if (harvest.nextStep(game)) {
            game.getModInfo().publish("Spice Harvest has ended. Setup advance to continue.");
        }
        discordGame.pushGame();
    }
}
