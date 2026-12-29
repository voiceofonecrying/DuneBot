package controller.buttons;

import controller.DiscordGame;
import controller.commands.ShowCommands;
import enums.UpdateType;
import exceptions.ChannelNotFoundException;
import exceptions.InvalidGameStateException;
import model.Game;
import model.SpiceHarvest;
import model.factions.Faction;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;

public class BiddingButtons implements Pressable {
    public static void press(ButtonInteractionEvent event, Game game, DiscordGame discordGame) throws ChannelNotFoundException, InvalidGameStateException {
        String id = event.getComponentId();
        if (id.contains(SpiceHarvest.ACCESS_SUFFIX) || (!game.isSetupFinished() && game.getSpiceHarvest() != null
                && !game.getSpiceHarvest().isPhaseComplete())) {
            accessPass(event, discordGame, game);
            return;
        }
        if (id.startsWith("bidding-auto-pass")) toggleAutoPass(event, discordGame, game);
        else if (id.startsWith("bidding-turn-pass")) toggleAutoPassTurn(event, discordGame, game);
        else if (id.startsWith("bidding-pass")) passOnce(event, discordGame, game);
        else if (id.startsWith("bidding-toggle-outbid-ally")) toggleOutbidAlly(event, discordGame, game);
        game.setUpdated(UpdateType.MISC_BACK_OF_SHIELD);
    }

    private static void accessPass(ButtonInteractionEvent event, DiscordGame discordGame, Game game) throws ChannelNotFoundException, InvalidGameStateException {
        SpiceHarvest harvest = game.getSpiceHarvest();
        if (harvest == null || game.isSetupFinished() || harvest.getStep() != SpiceHarvest.Step.AUCTION)
            throw new InvalidGameStateException("There is no active Access auction.");

        Faction faction = ButtonManager.getButtonPresser(event, game);
        if (faction == null)
            throw new InvalidGameStateException("Only participating factions can bid.");

        String id = event.getComponentId();
        String actor = faction.getName();
        int suffix = id.indexOf(SpiceHarvest.ACCESS_SUFFIX);
        String action = suffix < 0 ? id : id.substring(0, suffix);
        String reply = switch (action) {
            case "bidding-pass" -> "You chose to pass once.";
            case "bidding-auto-pass" -> harvest.passesCard(actor)
                    ? "You disabled auto-pass for this Access card." : "You enabled auto-pass for this Access card.";
            case "bidding-turn-pass" -> harvest.passesRound(actor)
                    ? "You disabled auto-pass for this round." : "You enabled auto-pass for this round.";
            default -> throw new InvalidGameStateException("Use the Access bidding buttons in your faction info channel.");
        };

        // Older panels used bare pass IDs. Preserve any existing suffix for stale-card validation.
        if (suffix < 0)
            id += harvest.panelId(actor);
        harvest.submitBid(game, faction, id, 0, true);
        discordGame.queueMessage(reply);
        discordGame.pushGame();
    }

    private static void passOnce(ButtonInteractionEvent event, DiscordGame discordGame, Game game) throws InvalidGameStateException, ChannelNotFoundException {
        Faction faction = ButtonManager.getButtonPresser(event, game);
        game.getBidding().pass(game, faction);
        discordGame.queueMessage("You will pass the next bid.");
        ShowCommands.sendBiddingActions(discordGame, game, faction, true);
        discordGame.pushGame();
    }

    private static void toggleAutoPassTurn(ButtonInteractionEvent event, DiscordGame discordGame, Game game) throws ChannelNotFoundException, InvalidGameStateException {
        Faction faction = ButtonManager.getButtonPresser(event, game);
        game.getBidding().setAutoPassEntireTurn(game, faction, !faction.isAutoBidTurn());
        if (!faction.isAutoBidTurn()) {
            discordGame.queueMessage("You will not auto-pass on every card this round.");
        } else {
            int maxBid = faction.getMaxBid();
            if (maxBid > game.getBidding().getCurrentBid())
                discordGame.queueMessage("You will auto-pass on this card if the bid gets to " + maxBid + " or higher and then auto-pass on every card this round.");
            else
                discordGame.queueMessage("You will auto-pass on every card this round.");
        }
        ShowCommands.sendBiddingActions(discordGame, game, faction, true);
        discordGame.pushGame();
    }

    private static void toggleAutoPass(ButtonInteractionEvent event, DiscordGame discordGame, Game game) throws ChannelNotFoundException, InvalidGameStateException {
        Faction faction = ButtonManager.getButtonPresser(event, game);
        game.getBidding().setAutoPass(game, faction, !faction.isAutoBid());
        if (!faction.isAutoBid()) {
            discordGame.queueMessage("You will not auto-pass on this card.");
        } else {
            int maxBid = faction.getMaxBid();
            if (maxBid > game.getBidding().getCurrentBid())
                discordGame.queueMessage("You will auto-pass on this card if the bid gets to " + maxBid + " or higher.");
            else
                discordGame.queueMessage("You will auto-pass on this card.");
        }
        ShowCommands.sendBiddingActions(discordGame, game, faction, true);
        discordGame.pushGame();
    }

    private static void toggleOutbidAlly(ButtonInteractionEvent event, DiscordGame discordGame, Game game) throws ChannelNotFoundException, InvalidGameStateException {
        Faction faction = ButtonManager.getButtonPresser(event, game);
        faction.setOutbidAlly(!faction.isOutbidAlly());
        if (!faction.isOutbidAlly()) {
            discordGame.queueMessage("You will not outbid your ally.");
        } else {
            discordGame.queueMessage("You will have the chance to outbid your ally.");
        }
        ShowCommands.sendBiddingActions(discordGame, game, faction, true);
        discordGame.pushGame();
    }
}
