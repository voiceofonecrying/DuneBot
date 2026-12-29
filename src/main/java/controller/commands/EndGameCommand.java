package controller.commands;

import controller.DiscordGame;
import exceptions.InvalidGameStateException;
import model.Game;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

final class EndGameCommand {
    private static final Logger logger = LoggerFactory.getLogger(EndGameCommand.class);
	public static final String NAME = "end-game";
    private static final String ARCHIVE = "archive-category";
    private static final String CONFIRMATION = "are-you-sure";
    private EndGameCommand() {}

    static CommandData command() {
        return Commands.slash(NAME, "Archive front-of-shield and delete the remaining game channels, category and roles.")
                .addOption(OptionType.INTEGER, ARCHIVE, "Which Archive category to place front-of-shield?", true)
                .addOption(OptionType.STRING, CONFIRMATION, "Type YES to permanently end the game.", true);
    }

    static boolean confirmed(SlashCommandInteractionEvent event) {
        OptionMapping confirmation = event.getOption(CONFIRMATION);
        return confirmation != null && "YES".equals(confirmation.getAsString());
    }

    private static Role requireRole(Guild guild, String name) throws InvalidGameStateException {
        if (name == null || !name.startsWith("PBD"))
            throw new InvalidGameStateException("Invalid role.");
        List<Role> matches = guild.getRolesByName(name, false);
        if (matches.size() != 1 || matches.getFirst().isManaged())
            throw new InvalidGameStateException("Invalid role.");
        return matches.getFirst();
    }

    static void run(SlashCommandInteractionEvent event, DiscordGame discordGame, Game game) throws InvalidGameStateException {
        if (!confirmed(event))
            return;

        Guild guild = discordGame.getGuild();
        Category source = discordGame.getGameCategory();
        OptionMapping archiveOption = event.getOption(ARCHIVE);
        if (archiveOption == null)
            throw new InvalidGameStateException("Missing archive category number.");
        int number = archiveOption.getAsInt();
        String archiveName = number == 1 ? "Games Archive" : "Games Archive " + number;
        List<Category> archives = guild.getCategoriesByName(archiveName, false);
        if (archives.size() != 1)
            throw new InvalidGameStateException("Expected exactly one category named " + archiveName + ".");
        Category archive = archives.getFirst();
        if (source == null || source.getIdLong() == archive.getIdLong() || guild.getCategoriesByName(source.getName(), false).size() != 1)
            throw new InvalidGameStateException("Invalid or ambiguous game category.");

        Role gameRole = requireRole(guild, game.getGameRole());
        Role modRole = requireRole(guild, game.getModRole());
        String digits = gameRole.getName().replaceAll("[^0-9]", "");
        if (digits.isEmpty() || gameRole.getIdLong() == modRole.getIdLong())
            throw new InvalidGameStateException("Invalid role.");

        Member moderator = event.getMember();
        if (moderator == null || !moderator.getRoles().contains(modRole))
            throw new InvalidGameStateException("You do not have permission to use this command.");
        if (game.isOnHold())
            throw new InvalidGameStateException("The game is on hold. Please resolve the hold first.");

        List<TextChannel> shields = source.getTextChannels().stream()
                .filter(channel -> channel.getName().equals("front-of-shield")).toList();
        if (shields.size() != 1)
            throw new InvalidGameStateException("Expected exactly one front-of-shield channel in the game category.");
        TextChannel shield = shields.getFirst();
        String newName = "front-of-shield-" + digits;
        List<GuildChannel> channels = List.copyOf(source.getChannels());
        Member bot = guild.getSelfMember();
        if (!bot.hasPermission(Permission.MANAGE_ROLES) || !bot.canInteract(gameRole) || !bot.canInteract(modRole))
            throw new InvalidGameStateException("I cannot delete both game roles.");
        if (!bot.hasPermission(source, Permission.MANAGE_CHANNEL) || !bot.hasPermission(archive, Permission.MANAGE_CHANNEL)
                || channels.stream().anyMatch(channel -> !bot.hasPermission(channel, Permission.MANAGE_CHANNEL)))
            throw new InvalidGameStateException("I cannot manage all required channels and categories.");

        shield.getManager().setName(newName).setParent(archive).complete();

        try {
            event.getHook().deleteOriginal().complete();
        } catch (RuntimeException failure) {
            logger.error("Could not clear the end-game acknowledgement for {}", newName, failure);
        }
        try {
            for (GuildChannel channel : channels) {
                if (channel.getIdLong() != shield.getIdLong())
                    channel.delete().complete();
            }
            source.delete().complete();
            gameRole.delete().complete();
            modRole.delete().complete();
        } catch (RuntimeException failure) {
            logger.error("Cleanup failed after archiving {} in {}. Source category ID: {}", newName, archiveName, source.getIdLong(), failure);
        }
    }
}
