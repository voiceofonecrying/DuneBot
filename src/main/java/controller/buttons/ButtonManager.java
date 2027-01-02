package controller.buttons;

import controller.CommandCompletionGuard;
import controller.Queue;
import controller.commands.ShowCommands;
import exceptions.InvalidGameStateException;
import controller.DiscordGame;
import helpers.ExceptionHandler;
import helpers.MessageHelper;
import model.Game;
import model.factions.Faction;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static controller.commands.ShowCommands.refreshChangedInfo;

public class ButtonManager extends ListenerAdapter {
    private static final Logger logger = LoggerFactory.getLogger(ButtonManager.class);

    static boolean allowModButtonPress = false;
    static Set<Long> buttonMessageIds = ConcurrentHashMap.newKeySet();
    private static boolean runSynchronously = false;

    public static void setRunSynchronously(boolean synchronous) {
        runSynchronously = synchronous;
    }

    public static void setAllowModButtonPress() {
        allowModButtonPress = true;
    }

    public static Faction getButtonPresser(GenericComponentInteractionCreateEvent event, Game game) {
        try {
            if (allowModButtonPress) {
                String channelName = event.getChannel() instanceof ThreadChannel ?
                        event.getChannel().asThreadChannel().getParentMessageChannel().getName() :
                        event.getChannel().getName();

                return game.getFactions().stream()
                        .filter(f -> (f.getInfoChannelPrefix() + "-info").equals(channelName))
                        .findAny()
                        .orElseThrow();
            } else {
                return game.getFactions().stream()
                        .filter(f -> f.getPlayer().contains(Objects.requireNonNull(event.getMember()).getUser().getId()))
                        .findAny()
                        .orElseThrow();
            }
        } catch (Exception e) {
            logger.error("Failed to identify button presser. User ID: {}", Objects.requireNonNull(event.getMember()).getUser().getId());
            for (Faction faction : game.getFactions()) {
                logger.error("Faction player: {}", faction.getPlayer());
            }
            throw e;
        }
    }

    public static void deleteAllButtonsInChannel(MessageChannel channel) {
        List<Message> messages = channel.getHistoryAround(channel.getLatestMessageId(), 100).complete().getRetrievedHistory();
        for (Message message : messages) {
            if (!MessageHelper.getButtons(message).isEmpty()) {
                try {
                    message.delete().complete();
                } catch (Exception ignore) {}
            }
        }
    }

    @Override
    public void onButtonInteraction(@NotNull ButtonInteractionEvent event) {
        if (event.getComponentId().startsWith("rules-")) {
            event.deferReply(true).queue(hook -> {
                if (runSynchronously)
                    RulesButtons.respond(event);
                else
                    java.util.concurrent.CompletableFuture.runAsync(() -> RulesButtons.respond(event));
            });
            return;
        }
        Long messageId = event.getMessageIdLong();
        if (buttonMessageIds.contains(messageId)) {
            event.reply("You already pressed a button! Please grab a chairdog, pour spice coffee, and wait for me to finish").queue();
            return;
        }
        buttonMessageIds.add(messageId);
        CommandCompletionGuard.incrementCommandCount();
        event.deferReply().queue();

        if (runSynchronously) {
            // Run synchronously for tests
            try {
                runButtonCommand(event);
            } finally {
                buttonMessageIds.remove(messageId);
                CommandCompletionGuard.decrementCommandCount();
            }
        } else {
            String categoryName = Objects.requireNonNull(DiscordGame.categoryFromEvent(event)).getName();
            Queue.submit(categoryName,
                    () -> runButtonCommand(event),
                    () -> buttonMessageIds.remove(messageId),
                    CommandCompletionGuard::decrementCommandCount);
        }
    }

    private void runButtonCommand(@NotNull ButtonInteractionEvent event) {
        try {
            DiscordGame discordGame = new DiscordGame(event);
            Game game = discordGame.getGame();
//            System.out.println(event.getComponentId());
            if (event.getComponentId().startsWith("ambassador"))
                AmbassadorButtons.press(event, discordGame);
            else if (event.getComponentId().startsWith("atreides"))
                AtreidesButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("bg"))
                BGButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("bt"))
                BTButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("choam"))
                ChoamButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("emperor"))
                EmperorButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("ecaz"))
                EcazButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("fremen"))
                FremenButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("harkonnen"))
                HarkonnenButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("iduali"))
                IdualiButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("ix"))
                IxButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("richese")) {
                RicheseButtons.press(event, game, discordGame);
                ShipmentAndMovementButtons.press(event, game, discordGame);
            } else if (event.getComponentId().startsWith("mikarrol"))
                MikarrolButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("moritani"))
                MoritaniButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("storm"))
                StormButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("spiceblow"))
                SpiceBlowButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("spiceharvest"))
                SpiceHarvestButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("bidding"))
                BiddingButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("revival"))
                RevivalButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("battle"))
                BattleButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("spicecollection"))
                SpiceCollectionButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("traitor"))
                TraitorButtons.press(event, game, discordGame);
            else if (event.getComponentId().startsWith("faction"))
                FactionButtons.press(event, game, discordGame);
            else {
                switch (event.getComponentId()) {
                    case "graphic" -> {
                        getButtonPresser(event, game).setGraphicDisplay(true);
                        discordGame.queueMessage("Graphic mode active");
                        discordGame.pushGame();
                        ShowCommands.drawFactionInfo(discordGame, game, getButtonPresser(event, game).getName());
                    }
                    case "text" -> {
                        getButtonPresser(event, game).setGraphicDisplay(false);
                        discordGame.queueMessage("Text mode active");
                        discordGame.pushGame();
                        ShowCommands.writeFactionInfo(discordGame, getButtonPresser(event, game));
                    }
                    case "charity-accept" -> {
                        getButtonPresser(event, game).setDecliningCharity(false);
                        discordGame.pushGame();
                        ShowCommands.sendCharityAction(discordGame, getButtonPresser(event, game), true);
                    }
                    case "charity-decline" -> {
                        getButtonPresser(event, game).setDecliningCharity(true);
                        discordGame.pushGame();
                        ShowCommands.sendCharityAction(discordGame, getButtonPresser(event, game), true);
                    }
                    default -> {
                        if (!ShipmentAndMovementButtons.press(event, game, discordGame))
                            // Button not recognized by any handler
                            throw new RuntimeException("Button not found: " + event.getComponentId());
                    }
                }
            }

            refreshChangedInfo(discordGame);
            discordGame.sendAllMessages();
            try {
                event.getMessage().delete().complete();
            } catch (Exception ignored) {}
        } catch (InvalidGameStateException e) {
            replyWithError(event, e);
        } catch (Exception e) {
            replyWithError(event, e);
            logger.error("Button interaction failed: {}", event.getComponentId(), e);
            Category category = DiscordGame.categoryFromEvent(event);
            if (category != null) {
                try {
                    ExceptionHandler.sendExceptionToModInfo(category, e, "Button press: " + event.getComponentId(), event.getUser());
                } catch (Exception reportFailure) {
                    logger.error("Failed to report button exception to mod-info", reportFailure);
                }
            }
        }
    }

    private static void replyWithError(ButtonInteractionEvent event, Throwable e) {
        String content = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
        try {
            event.getHook().editOriginal(content).queue(null, err ->
                    logger.error("Failed to send error reply to button interaction", err));
        } catch (Exception replyFailure) {
            logger.error("Failed to build error reply for button interaction", replyFailure);
        }
    }
}
