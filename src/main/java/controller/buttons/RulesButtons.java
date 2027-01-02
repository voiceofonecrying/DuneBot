package controller.buttons;

import caches.EcazAmbassadorCardsCache;
import caches.EmojiCache;
import caches.LeaderSkillCardsCache;
import caches.MoritaniTerrorTokensCache;
import constants.Emojis;
import controller.DiscordGame;
import enums.Ruleset;
import enums.Variant;
import exceptions.ChannelNotFoundException;
import model.DuneChoice;
import model.Game;
import model.Initializers;
import model.SpiceCard;
import model.TreacheryCard;
import model.factions.Faction;
import model.factions.IdualiFaction;
import model.factions.RicheseFaction;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.utils.FileUpload;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import utils.CardImages;

import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;

public final class RulesButtons implements Pressable {
    private static final Logger logger = LoggerFactory.getLogger(RulesButtons.class);
    private static final Color RULES_COLOR = new Color(0xBB813B);
    private static final Map<String, String> VARIANT_TEXT = Map.ofEntries(
            Map.entry("DUEL", "Add Duel rules here."),
            Map.entry("SPICE_HARVEST", "Add Spice Harvest rules here."),
            Map.entry("CHEAP_HERO_TRAITOR",
                "SETUP: Shuffle the Cheap Hero Traitor into the Traitor Deck before dealing Traitors.\n\n" +
                "BATTLE: If your opponent plays a Cheap Hero or Cheap Heroine, you may reveal this Traitor. Resolve the Battle as a normal Traitor call.\n\n" +
                "REPEAT USE: Keep the revealed Traitor. You may call it again, even against a different faction.\n\n" +
                "FACE DANCER: If the Tleilaxu draw this card as a Face Dancer, use the normal Face Dancer rules instead.\n"
            ),
            Map.entry("HOMEWORLDS",
                "SETUP: Put your reserves on your Homeworld token. Start with the full-art side of your Homeworld card face up. Check the card whenever the number of your reserves changes.\n\n" +
                "HIGH THRESHOLD: At or above the minimum shown, use the High Threshold side. If you fall below it, turn the card over and lose the High Threshold effect. Turn it back when you meet the minimum again.\n\n" +
                "LOW THRESHOLD: Apply the printed Low Threshold effect. Increase Free Revival by 1. When you collect CHOAM Charity, take 1 extra spice directly from the Spice Bank, not from CHOAM. On Tupile, CHOAM has a penalty at High Threshold and an advantage at Low Threshold.\n\n" +
                "RECRUITS: Double your current Free Revival, including the Low Threshold increase, up to 7. For example, the Fremen at Low Threshold have 4 Free Revivals, so Recruits gives them 7.\n\n" +
                "SHIPMENT: Ship between Homeworlds for 1 spice per Force, half price for the Spacing Guild. Shipping to a Homeworld triggers the Heighliners Tech Token. Normally you replenish your own Homeworld only through Revival. Only the Guild may ship from Arrakis to a Homeworld. This is a cross-shipment. Apply the Guild Homeworld advantage where permitted.\n\n" +
                "BATTLE: Fight any defending reserves. The native faction adds the Battle Strength shown for its current threshold to its dial. Only the native faction may call a Traitor or reveal a Face Dancer.\n\n" +
                "LASGUN AND SHIELD: Both sides lose and Leaders die as usual. All invading Forces go to the Tanks. The native faction loses only as many Forces as its Homeworld Battle Strength, regardless of its dial. For example, High Threshold Caladan loses 3 Atreides Forces. The rest stay.\n\n" +
                "OCCUPATION: If you start or end a turn occupying another Homeworld with at least 1 Force, gain its Occupied advantage. If you are ever the only faction there, you become the Occupier immediately for that turn. The native faction still applies its Low Threshold penalty.\n\n" +
                "INCOME: During Spice Collection, take any listed occupation income from the Spice Bank, even in Basic play. You may immediately share it with your ally. The Harkonnen Homeworld bonus pays 2 spice total per Spice Collection if either or both conditions are met.\n\n" +
                "KAITAIN: Apply Low Threshold and Occupied together. For a 5 spice Treachery purchase, the Emperor receives 3 and the Occupier receives 2, even when the Occupier bought the card.\n\n" +
                "ALLIANCES: You cannot ally with a faction occupying your Homeworld. You cannot ship to or occupy your ally’s Homeworld.\n\n" +
                "EMPEROR: In Basic play, use only Kaitain and treat Sardaukar as regular Forces. In Advanced play, start and revive Sardaukar on Salusa Secundus and regular Forces on Kaitain. Salusa Secundus grants no extra Free Revival or Charity. You may use your Movement to transfer Forces between the two and draw from both in one Shipment to Arrakis or another Homeworld.\n\n" +
                "FREMEN: In Basic play, use the starred tokens for your Homeworld advantage even though they fight at normal strength.\n\n" +
                "BENE GESSERIT: Advisors cannot be sent to Homeworlds. Fighters on another faction’s Homeworld cannot flip to Advisors.\n\n" +
                "RESTRICTIONS: Homeworlds are not Territories. Ecaz Occupy does not apply and Moritani cannot place Terror Tokens there. Karama cannot cancel Homeworld advantages or penalties.\n"
            ),
            Map.entry("TECH_TOKENS",
                "SETUP: Give Axlotl Tanks to the Tleilaxu, Heighliners to Ix and Spice Production to the Fremen. After the opening Storm moves, deal any remaining tokens at random in Storm Order, skipping factions that already have one. Display tokens in front of your shield.\n\n" +
                "INCOME: Each token pays once per phase when its condition is met. Place 1 spice from the Bank on that token for each Tech Token you control. Collect it at phase end. Your own actions can qualify.\n\n" +
                "SPICE PRODUCTION: A faction other than the Bene Gesserit takes CHOAM Charity. CHOAM distributing Charity does not qualify by itself. Inflation does not change this income.\n\n" +
                "AXLOTL TANKS: A faction other than the Tleilaxu uses Free Revival.\n\n" +
                "HEIGHLINERS: A faction other than the Guild ships from off-planet. Homeworld shipments count. A No-Field counts unless Richese ships its Guild ally.\n\n" +
                "BATTLE: Take one Tech Token of your choice from the defeated faction, if available. A subsequent Face Dancer reveal does not transfer it again.\n\n" +
                "VICTORY: All 3 tokens count as 1 Stronghold only if a single faction holds them. Even Ecaz cannot combine tokens with an ally.\n"
            ),
            Map.entry("DISCOVERY",
                "SETUP: Shuffle the 6 Discovery Spice Cards and Great Maker into the Spice Deck. Separate the 8 Discovery Tokens by type and mix each group face down.\n\n" +
                "DISCOVERY SPICE BLOW: Remove all spice already in the indicated Territory and send all Forces there to the Tanks. Place 6 spice, then put a random token of the indicated type face down in the Sector shown. Only a Discovery Spice Card causes this destruction.\n\n" +
                "SECRET KNOWLEDGE: Hiereg tokens appear in desert Territories. The Fremen may inspect them at any time. Smuggler tokens appear in rock Territories. The Spacing Guild may inspect them at any time. Looking does not reveal the token.\n\n" +
                "SPICE COLLECTION: If you have non-Advisor Forces in the Territory, you may privately inspect the token. Reveal it immediately or leave it face down. If it stays hidden, eligible factions may inspect it again during the next Spice Collection.\n\n" +
                "LOCATIONS: Five tokens create permanent Territories within their host Territories. Revealing one does not occupy it. At the start of the next turn, before the Storm or the Ixian Hidden Mobile Stronghold moves, each faction in the host Territory may move some or all of its non-Advisor Forces into the new location.\n\n" +
                "ENTERING A LOCATION: During normal Movement, enter the host Territory first, then move into the location. You may ship directly into a revealed location at Stronghold rates. Forces inside are safe from the Storm and Sandworms.\n\n" +
                "JACURUTU SIETCH: This location counts as a Stronghold. When you win a Battle here, gain 1 spice for each opposing undialed Force sent to the Tanks.\n\n" +
                "CISTERN: If you occupy it during Spice Collection, collect 2 spice from the Spice Bank.\n\n" +
                "ECOLOGICAL TESTING STATION: If you occupy it during the Storm Phase, you may increase or decrease Storm movement by 1 Sector. This cannot alter Weather Control.\n\n" +
                "SHRINE: While you occupy it, you may play Truthtrance as Karama or Karama as Truthtrance.\n\n" +
                "ORGIZ PROCESSING STATION: If you occupy it during Spice Collection, steal 1 spice from each Spice Blow collected.\n\n" +
                "ORNITHOPTER: Keep this token. On a later turn, spend it to move 3 Territories instead of your normal distance for one Movement action. Then remove it from the game.\n\n" +
                "TREACHERY CARD STASH: Draw 1 Treachery Card. If your hand was full, draw first and then discard any card. Remove the token from the game.\n\n" +
                "SPICE STASH: Take 7 spice from the Spice Bank and remove the token from the game.\n\n" +
                "GREAT MAKER: Resolve Shai-Hulud in the last Spice Blow Territory. Return its spice to the Bank and send non-Fremen Forces to the Tanks. In Storm Order, vote on whether to hold a Nexus. A majority must vote Yes. A tie means no Nexus.\n\n" +
                "RIDING THE GREAT MAKER: After the vote, the Fremen may ride with any number of Forces from reserves instead of riding from the board or placing the Sandworm token. Observe Storm and occupancy restrictions. Karama may destroy the Fremen in the affected Territory but cannot prevent this ride from reserves.\n"
            ),
            Map.entry("STRONGHOLD_CARDS",
                "SETUP: Use these cards in Advanced play. Leave them unclaimed until the first Mentat Pause, even if you start in a Stronghold.\n\n" +
                "CONTROL: During each Mentat Pause, give each card to the sole occupant of its Stronghold. Ignore Bene Gesserit Advisors. Set the card aside if no faction controls the Stronghold.\n\n" +
                "TIMING: Keep the card until the next Mentat Pause, even if you leave the Stronghold or flip your Fighters to Advisors. Only then check control again.\n\n" +
                "ARRAKEEN: When another faction uses this card, include the 2 spice supplied by the Bank when calculating CHOAM's share of its Battle payment. CHOAM receives half the total, rounded down.\n"
            ),
            Map.entry("LEADER_SKILLS",
                "SETUP: After stasrting Treachery cards are distributed, draw 2 skills. Keep 1, shuffle the other back and display yours beside your chosen Leader before dealing Traitors. CHOAM's Auditor is ineligible.\n\n" +
                "BEHIND THE SHIELD: When another Leader fights, keep the pair visible to use the first ability.\n\n" +
                "BATTLE: Place the skilled Leader and card together in your wheel for both applicable effects. Death negates the skill in that Battle. Otherwise display both again.\n\n" +
                "TIMING: Skills precede faction powers. Mentat may ask before Prescience and still fight.\n\n" +
                "CARD TYPES: Chemistry qualifies for Master of Assassins only when played as poison.\n\n" +
                "CAPTURE: Harkonnen takes the skill but may use only its combat effect when fielding that captive.\n\n" +
                "REVIVAL: Reshuffle a dead Leader's skill. Without a skill, you may draw 2 and assign 1 when reviving your own Leader, never a Ghola.\n\n" +
                "ZOAL: Copy printed strength, excluding skills and Kwisatz Haderach.\n\n" +
                "SMUGGLER: Richese may ship a free Force alongside a No-Field into empty Territory.\n\n" +
                "SPICE BANKER: Revival payments of 4+ spice to the Bank qualify.\n\n" +
                "RIHANI DECIPHERER: Tleilaxu use the drawn Traitor to replace an unrevealed Face Dancer only.\n"
            ),
            Map.entry("SANDTROUT",
                "SETUP: Shuffle Sandtrout into the Spice Deck.\n\n" +
                "WHEN DRAWN: Break all existing alliances. Continue drawing normally. Sandtrout waits for the next Shai-Hulud, even if it appears on a later turn. An intervening Spice Blow is not doubled.\n\n" +
                "NEXT SHAI-HULUD: Discard it without resolving the worm or holding a Nexus for it. Draw a replacement immediately.\n\n" +
                "REPLACEMENT: Double the spice if the replacement is a Spice Blow. If it is another Shai-Hulud, resolve that worm normally, including the Nexus. Sandtrout no longer applies.\n"
            ),
            Map.entry("NEXUS_CARDS",
                "DRAWING A CARD: At the end of the Spice Blow and Nexus Phase, finish forming alliances first. If a Nexus occurred and at least one alliance exists, each unallied player may draw 1 Nexus Card or discard the one they hold and draw a replacement. Keep your card secret until you play it.\n\n" +
                "ALLIANCES: You must discard your Nexus Card to join an alliance.\n\n" +
                "PLAYING A CARD: Use only the effect that matches the faction pictured on the card. Follow its timing, then discard it. You may draw again at the end of the next Nexus if you qualify. If the deck runs out when a player needs to draw, shuffle the discards to form a new deck.\n\n" +
                "BETRAYAL: Another player controls the pictured faction. When they try to use the advantage specified on the card, you may cancel it. Some cards also let you cancel an alliance advantage.\n\n" +
                "CUNNING: The card shows your own faction. Use it to improve one of your advantages. Some Cunning effects require Advanced play. In either Basic or Advanced play, whenever you draw your own faction, you may immediately discard it and draw again.\n\n" +
                "SECRET ALLY: The pictured faction is absent from the game. You may use its Secret Ally effect.\n\n" +
                "BENE GESSERIT: Play the Bene Gesserit Secret Ally effect before Atreides use Prescience.\n\n" +
                "TLEILAXU: When you use the Harkonnen Secret Ally effect, the Traitor Card you keep counts as a Face Dancer.\n"
            )
    );

    private static final Map<String, String> KARAMA_TEXT = Map.ofEntries(
		Map.entry("Atreides",
			"PRESCIENCE: You cannot look at one Treachery Card that will be next up for bid OR you do not see an element of you opponent's Battle Plan in one Battle OR your cannot look at the next Spice card.\n\n" +
			"KWISATZ HADERACH: You cannot use the Kwisatz Haderach in one Battle (must be played before Battle Plans are revealed).\n\n" +
			"ALLIANCE: You do not see an element of your ally's opponent's Battle Plan in one Battle.\n"
		),
		Map.entry("BG",
			"VOICE: Your Voice may be ignored in one Battle (must be played before Battle Plans are revealed).\n\n" +
			"SPIRITUAL ADVISORS: Prevent one of your advisors from riding with another player's Shipment once OR prevent Advisors in one Territory from flipping to Fighters at the start of the Shipment and Movement phase OR prevent Fighters from flipping to Advisors when another faction enters their Territory once.\n\n" +
			"CHARITY: You do not collect CHOAM Charity this turn unless you qualify normally.\n\n" +
			"PREDICTION: No effect.\n\n" +
			"KARAMA: One Worthless Card you attempted to play as a Karama has no effect, the card is still discarded.\n\n" +
			"ALLIANCE: Prevent you from transferring Spice to your ally until the end of the current action once (such as one card up for bid, one battle or one shipment) OR prevent you from paying to revive Forces for your ally during the current Revival phase.\n"
		),
		Map.entry("Emperor",
			"BIDDING: Prevent paying one Treachery Card payment which would normally go to you (you may use Karama yourself this way to avoid paying the Spice Bank for a card you purchase). A player may bid more Spice then they have if they have a Karama to potentially cancel payment.\n\n" +
			"SARDAUKAR: Your Sardaukar Forces in one Battle fight as normal Forces (must be played before Battle Plans are revealed).\n\n" +
			"ALLIANCE: Prevent you from transferring Spice to your ally until the end of the current action once (such as one card up for bid, one battle or one shipment) OR prevent you from paying to revive Forces for your ally during the current Revival phase.\n"
		),
		Map.entry("Fremen",
			"NATIVE: No effect\n\n" +
			"MAKER HOOKS: Prevent your Forces from 'riding the worm' once, they are devoured instead OR prevent you from placing a worm once when multiple cards appear in the same Territory.\n\n" +
			"SAND WALK: Your Forces base movement is only one Territory for one Movement action.\n\n" +
			"SPECIAL VICTORY CONDITION: No effect\n\n" +
			"STORM KNOWLEDGE: You cannot look at the top Storm card this game turn.\n\n" +
			"FEDAYKIN: Your Fedaykin in one Battle fight as normal Forces (must be played before Battle Plans are revealed).\n\n" +
			"STORM SURVIVAL: None of your Forces in one Territory survive the Storm (if it's your turn, your may reconsider ship/move).\n\n" +
			"DESERT POWER: Your Forces require Spice to fight at full strength for one Battle (played before Battle plans are revealed).\n\n" +
			"ALLIANCE: You cannot train your ally's Forces for one Battle (before Battle plan reveal) OR their forces are devoured by one worm.\n"
		),
		Map.entry("Guild",
			"THREE TYPES OF SHIPMENT: Limit you to shipping from Reserves to the Planet for one Shipment.\n\n" +
			"PAYMENT FOR SHIPPING: Allows a faction to pay only half price (Guild rates) for one shipment, and the Spice is paid to the Spice Bank instead of you.\n\n" +
			"HALF-PRICE: Force you to pay full price for a Shipment (the amount and location of the Shipment may be changed).\n\n" +
			"FOLD SPACE: Force you to take your Shipment and Movement turn in the normal Storm Order (played before your normal turn order would be skipped).\n\n" +
			"ALLIANCE: Limit your ally to shipping from Reserves to the Planet for one Shipment OR require your ally to pay full price for one Shipment (they may change the amount and destination).\n"
		),
		Map.entry("Harkonnen",
			"TRAITORS: No effect.\n\n" +
			"TREACHERY: Allows a faction to pay only half price (Guild rates) for one shipment, and the Spice is paid to the Spice Bank instead of you.\n\n" +
			"CAPTURE LEADERS: Prevent you from capturing a leader once (played when you attempt to capture, before you select a random leader).\n\n" +
			"ALLIANCE: Prevent you from intervening in one of your ally's Battles to call Traitor (must be played before Battle Plans are revealed).\n"
		),
		Map.entry("BT",
		    "FACE DANCERS: Prevent you from exchanging a Face Dancer during the Mentat Pause. Karama cannot stop a Face Dancer reveal or takeover.\n\n" +
		    "REVIVAL: Limit you to 3 Forces at full price. You cannot revive Leaders early. Revival payments go to the Spice Bank and you receive no income for Free Revival.\n\n" +
		    "GHOLAS: Prevent you from reviving another faction's Leader this turn.\n\n" +
		    "ALLIANCE: Prevent you from granting your ally half-price Revival for their Forces or Leader during the current Revival phase.\n"
		),
		Map.entry("Ix",
		    "BIDDING: Prevent you from inspecting the auction cards and removing one.\n\n" +
		    "MOVEMENT: Cyborgs do not increase your movement speed to 2 (effects one movement action).\n\n" +
		    "CYBORGS: Your Cyborgs count as regular Forces for this Battle (must be played before Battle Plans are revealed).\n\n" +
		    "SUBOIDS: Prevent you from losing Suboids in place of Cyborgs. Karama does not change Suboid strength.\n\n" +
		    "HIDDEN MOBILE STRONGHOLD: Prevent you from moving it this game turn.\n\n" +
		    "TECHNOLOGY: Prevent you from exchanging a Treachery Card this game turn.\n\n" +
		    "ALLIANCE: Prevent your ally from exchanging one newly purchased Treachery Card for the top card of the deck. This applies to Black Market purchases, but not to cards bought in a Richese auction.\n"
		),
		Map.entry("CHOAM",
		    "CHARITY: Prevent you from collecting your special payment. You may still claim normal Charity. The Spice Bank pays all other recipients.\n\n" +
		    "TREACHERY: Prevent you from discarding a card for spice or using a Worthless card's special effect that phase.\n\n" +
		    "REVIVAL: Limit you to standard 3 Forces (5 with Tleilaxu permission) at 2 spice each for one game turn.\n\n" +
		    "INFLATION: Prevent you from placing the Inflation token during the Mentat Pause. This cannot stop a flip on the following turn.\n\n" +
		    "FORCES: Prevent you from collecting spice powering up Forces from one Battle.\n\n" +
		    "AUDITOR: Cancel one Audit OR prevent the early revival of the Auditor once.\n\n" +
		    "ALLIANCE: Prevent one Treachery Card trade with your ally at the end of a phase OR prevent you from paying for your ally's Forces in one Battle.\n"
		),
		Map.entry("Richese",
		    "BIDDING: Prevent you from auctioning a Richese Treachery Card (played at the start of the Bidding Round).\n\n" +
		    "NO-FIELD: Prevent you from using a No-Field for this Shipment.\n\n" +
		    "BLACK MARKET: Prevent you from selling a card from your hand.\n\n" +
		    "ALLIANCE: Prevent you from shipping your ally's Forces with a No-Field once OR prevent you from giving your ally one Richese Treachery Card from your hand.\n"
		),
		Map.entry("Ecaz",
		    "AMBASSADORS: Prevent you from placing any Ambassadors this turn.\n\n" +
		    "OCCUPY: Before Battle Plans are made, require the fighting faction to dial only its own Forces. Its ally’s Forces contribute nothing. Your alliance can still win with 3 Strongholds.\n\n" +
		    "LOYALTY: No effect.\n\n" +
		    "COLLECTION: Prevent you from earning spice for sharing Strongholds with your ally. Your ally still collects normally.\n\n" +
		    "ALLIANCE: Prevent you from giving your ally the effect of one triggered Ambassador.\n"
		),
		Map.entry("Moritani",
		    "TERRORIZE: Prevent you from placing or moving a Terror Token.\n\n" +
		    "DUKE VIDAL: Prevent you from gaining Duke Vidal. You keep him if you already have him.\n\n" +
		    "ASSASSINATE LEADERS: No effect.\n\n" +
		    "ENEMY OF MY ENEMY: Prevent you from forming the alliance. You may still reveal the Terror Token.\n\n" +
		    "ALLIANCE: Prevent your ally from keeping a Treachery Card through your Alliance advantage after losing one Battle.\n"
		),
		Map.entry("Iduali",
			"SIETCH JACARUTU: No effect.\n\n" +
			"DEEP DESERT CAVES: Your current movement cannot use a cave. (but any other movements during the same turn can, unless also canceled)\n\n" +
			"NATIVE: No effect.\n\n" +
			"CRAFTING: You are unable to Craft or Discover an item once, choose and discard one of the cards that would be used.\n\n" +
			"WATER STEALERS: You do not collect any Spice for this Battle (played after Battle resolution, when you would steal water).\n\n" +
			"SHAI-HALUD AND STORM SURVIVAL: All your Forces in one Territory effected by a Storm or Worm are lost to the Tanks.\n\n" +
			"ALLIANCE: Your ally is unable to Craft or Discover an item once, and must choose and discard one of the cards that would be used.\n"
		),
		Map.entry("Mikarrol",
			"ALLIANCE: Prevent your ally from using your Slavers advantage once.\n"
		),
		Map.entry("Spinnette",
			"ALLIANCE: Prevent your ally from using your Alliance advantage once.\n"
		)
    );

    private RulesButtons() {}

    private record Section(String heading, List<DuneChoice> choices) {}

    private static DuneChoice choice(String id, String label, String emoji) {
        return new DuneChoice("primary", "rules-" + id, label, emoji, false);
    }

    private static List<Section> menu(Game game) {
        List<DuneChoice> general = new ArrayList<>();
        if (!game.getVariants().isEmpty())
            general.add(choice("variants", "Variants", null));
        general.add(choice("rulebook", "Rulebook", null));

        List<DuneChoice> decks = new ArrayList<>();
        decks.add(choice("treachery", "Treachery", null));
        decks.add(choice("spice", "Spice", null));
        if (game.hasLeaderSkills())
            decks.add(choice("skills", "Leader Skills", null));

        List<DuneChoice> factions = new ArrayList<>();
        factions.add(choice("factions", "Sheets", null));
        factions.add(choice("karama", "Karama Cancels", null));
        if (game.hasRicheseFaction())
            factions.add(choice("cache", "Cache Cards", Emojis.RICHESE));
        if (game.hasIdualiFaction())
            factions.add(choice("craft", "Craft Cards", Emojis.getFactionEmoji("Iduali")));
        if (game.hasMoritaniFaction())
            factions.add(choice("terror", "Terror Tokens", Emojis.MORITANI));
        if (game.hasEcazFaction())
            factions.add(choice("ambassadors", "Ambassadors", Emojis.ECAZ));
        if (game.hasCHOAMFaction())
            factions.add(choice("worthless", "Worthless", Emojis.CHOAM));

        return List.of(new Section("", general), new Section("Decks", decks), new Section("Factions", factions));
    }

    private static Button rulesButton(DuneChoice choice) {
        String id = choice.getId();
        String label = choice.getLabel();
        var emoji = choice.getEmoji() == null ? null : EmojiCache.get(choice.getEmoji());
        if (emoji == null)
            return Button.primary(id, label);
        Emoji icon = Emoji.fromFormatted(emoji.getFormatted());
        return label == null ? Button.primary(id, icon) : Button.primary(id, label).withEmoji(icon);
    }

    private static MessageCreateBuilder choices(List<DuneChoice> choices) {
        MessageCreateBuilder message = new MessageCreateBuilder();
        List<Button> buttons = choices.stream().map(RulesButtons::rulesButton).toList();
        for (int start = 0; start < buttons.size(); start += 5)
            message.addComponents(ActionRow.of(buttons.subList(start, Math.min(start + 5, buttons.size()))));
        return message;
    }

    public static void publish(DiscordGame discordGame, Game game) throws ChannelNotFoundException {
        for (Section section : menu(game)) {
            MessageCreateBuilder message = choices(section.choices());
            if (!section.heading().isEmpty())
                message.setContent("**" + section.heading() + "**");
            discordGame.queueMessage("rules", message.build());
        }
    }

    private static String title(Variant variant) {
        StringJoiner result = new StringJoiner(" ");
        for (String word : variant.name().split("_"))
            result.add(word.charAt(0) + word.substring(1).toLowerCase(Locale.ROOT));
        return result.toString();
    }

    private static String variantTitle(Variant variant) {
        return switch (variant) {
            case CHEAP_HERO_TRAITOR -> "🥷 Cheap Hero Traitor";
            case TECH_TOKENS -> Emojis.SPICE_PRODUCTION + " Tech Tokens";
            case STRONGHOLD_CARDS -> Emojis.STRONGHOLD + " Stronghold Cards";
            case SANDTROUT -> Emojis.WORM + " Sandtrout";
            case HOMEWORLDS -> "🪐 Homeworlds";
            case DISCOVERY -> "🧭 Discovery Tokens";
            case LEADER_SKILLS -> Emojis.LEADER + " Leader Skills";
            case NEXUS_CARDS -> Emojis.NEXUS + " Nexus Cards";
            default -> title(variant);
        };
    }

    private static Set<String> visibleFactions(Game game) {
        Set<String> factions = new LinkedHashSet<>();
        for (Faction faction : game.getFactions())
            factions.add(faction.getName());
        return factions;
    }

    private static String factionEmoji(String name, Faction faction) {
        return faction == null ? Emojis.getFactionEmoji(name) : faction.getEmoji();
    }

    private static Color factionColor(Faction faction) {
        return faction == null ? RULES_COLOR : faction.getColor();
    }

    private static DuneChoice factionChoice(Game game, String name, String prefix) {
        String emoji = factionEmoji(name, game.getFactionOrNull(name));
        return EmojiCache.get(emoji) == null ? choice(prefix + name, name, null) : choice(prefix + name, null, emoji);
    }

    private static void worthless(ButtonInteractionEvent event, Game game) throws IOException {
        StringJoiner effects = new StringJoiner("\n\n");
        try (var cards = Initializers.getCSVFile("cards/choam.csv")) {
            for (var card : cards)
                effects.add(effect(card.get("Card"), card.get("Description")));
        }
        reference(event, Emojis.CHOAM + " Worthless", factionColor(game.getFactionOrNull("CHOAM")), effects.toString());
    }

    static void respond(ButtonInteractionEvent event) {
        try {
            Game game = new DiscordGame(event).getGame();
            String id = event.getComponentId();
            if (id.startsWith("rules-variant-")) {
                Variant variant = game.getVariants().stream()
                        .filter(v -> id.equals("rules-variant-" + v.name())).findFirst().orElseThrow();
                reference(event, variantTitle(variant), RULES_COLOR,
                        VARIANT_TEXT.getOrDefault(variant.name(), "Rules coming soon."));
                if (variant == Variant.NEXUS_CARDS)
                    gallery(event, nexusCards(game), Gallery.NEXUS);
            } else if (id.startsWith("rules-sheet-") || id.startsWith("rules-cancel-")) {
                boolean sheet = id.startsWith("rules-sheet-");
                String prefix = sheet ? "rules-sheet-" : "rules-cancel-";
                String name = id.substring(prefix.length());
                if (!visibleFactions(game).contains(name))
                    throw new IllegalArgumentException("Unknown faction: " + name);
                Faction faction = game.getFactionOrNull(name);
                if (sheet)
                    factionSheet(event, game, name);
                else
                    reference(event, factionEmoji(name, faction) + " Karama Cancels", factionColor(faction),
                            KARAMA_TEXT.getOrDefault(name, "Karama cancel info not yet available for this faction."));
            } else {
                DuneChoice selected = menu(game).stream()
                        .flatMap(section -> section.choices().stream())
                        .filter(c -> id.equals(c.getId())).findFirst().orElseThrow();
                switch (id) {
                    case "rules-variants" -> submenu(event, selected.getLabel(), game.getVariants().stream().sorted()
                            .map(v -> choice("variant-" + v.name(), title(v), null)).toList());
                    case "rules-factions", "rules-karama" -> {
                        String prefix = id.equals("rules-factions") ? "sheet-" : "cancel-";
                        submenu(event, selected.getLabel(), visibleFactions(game).stream()
                                .map(name -> factionChoice(game, name, prefix)).toList());
                    }
                    case "rules-treachery" -> gallery(event, treachery(game), Gallery.TREACHERY);
                    case "rules-cache" -> gallery(event, RicheseFaction.startingCache(game.getRuleset())
                            .stream().map(TreacheryCard::name).toList(), Gallery.TREACHERY);
                    case "rules-craft" -> gallery(event, IdualiFaction.startingCache()
                            .stream().map(TreacheryCard::name).toList(), Gallery.TREACHERY);
                    case "rules-skills" -> {
                        List<String> skills = new ArrayList<>();
                        LeaderSkillCardsCache.getNames().forEach(name -> skills.add(LeaderSkillCardsCache.getCardInfo(name).get("Name")));
                        gallery(event, skills, Gallery.LEADER_SKILLS);
                    }
                    case "rules-ambassadors" -> {
                        StringJoiner effects = new StringJoiner("\n\n");
                        for (String ambassador : EcazAmbassadorCardsCache.getNames())
                            effects.add(effect(EcazAmbassadorCardsCache.getName(ambassador),
                                    EcazAmbassadorCardsCache.getDescription(ambassador)));
                        reference(event, Emojis.ECAZ + " Ambassadors", factionColor(game.getFactionOrNull("Ecaz")), effects.toString());
                    }
                    case "rules-terror" -> {
                        StringJoiner effects = new StringJoiner("\n\n");
                        for (String token : MoritaniTerrorTokensCache.getNames())
                            effects.add(effect(MoritaniTerrorTokensCache.getName(token), MoritaniTerrorTokensCache.getDescription(token)));
                        reference(event, Emojis.MORITANI + " Terror Tokens", factionColor(game.getFactionOrNull("Moritani")), effects.toString());
                    }
                    case "rules-worthless" -> worthless(event, game);
                    case "rules-spice" -> spice(event, game);
                    case "rules-rulebook" -> rulebook(event, game);
                    default -> text(event, "**" + selected.getLabel() + "**\nRules coming soon.");
                }
            }
        } catch (Exception exception) {
            logger.error("Could not display {}", event.getComponentId(), exception);
            event.getHook().sendMessage("This reference is unavailable.").setEphemeral(true).queue();
        }
    }

    private static void submenu(ButtonInteractionEvent event, String title, List<DuneChoice> buttons) {
        if (buttons.isEmpty())
            text(event, "No choices are available.");
        for (int start = 0; start < buttons.size(); start += 25) {
            var page = choices(buttons.subList(start, Math.min(start + 25, buttons.size())));
            page.setContent("**" + title + "**");
            event.getHook().sendMessage(page.build()).setEphemeral(true).complete();
        }
    }

    private static String effect(String name, String description) {
        return "**" + name + "**\n" + (description.isBlank() ? "Description unavailable." : description);
    }

    private static void reference(ButtonInteractionEvent event, String title, Color color, String description) {
        String body = description.strip().replaceAll("(?m)^([A-Z][A-Z0-9 &'/-]*):[ \\t]+", "**$1**\n");
        if (event.getComponentId().startsWith("rules-cancel-"))
            body = body.replace("**ALLIANCE**", "🤝 **ALLIANCE**");
        body = EmojiCache.tagEmojis(body.isBlank() ? "No information available." : body);
        while (!body.isEmpty()) {
            int end = body.length();
            if (end > 4096) {
                end = body.lastIndexOf("\n\n", 4096);
                if (end <= 0)
                    end = body.lastIndexOf('\n', 4096);
                if (end <= 0)
                    end = body.lastIndexOf(' ', 4096);
                if (end <= 0)
                    end = Character.isHighSurrogate(body.charAt(4095)) ? 4095 : 4096;
            }
            EmbedBuilder embed = new EmbedBuilder()
                    .setTitle(EmojiCache.tagEmojis(title))
                    .setColor(color)
                    .setDescription(body.substring(0, end));
            event.getHook().sendMessageEmbeds(embed.build()).setEphemeral(true).complete();
            body = body.substring(end).stripLeading();
        }
    }

    private static void text(ButtonInteractionEvent event, String message) {
        event.getHook().sendMessage(EmojiCache.tagEmojis(message)).setEphemeral(true).complete();
    }

    private static String rulesDirectory(Game game) {
        return "/Rules/" + game.getRuleset().name() + "/";
    }

    private static void rulebook(ButtonInteractionEvent event, Game game) throws IOException {
        try (InputStream rules = RulesButtons.class.getResourceAsStream(rulesDirectory(game) + "rules.pdf")) {
            if (rules == null) {
                text(event, "Rulebook not available yet for this ruleset");
                return;
            }
            MessageCreateBuilder message = new MessageCreateBuilder();
            message.addFiles(FileUpload.fromData(rules, "rules.pdf"));
            event.getHook().sendMessage(message.build()).setEphemeral(true).complete();
        }
    }

    private static void factionSheet(ButtonInteractionEvent event, Game game, String name) throws IOException {
        if (name.contains("/") || name.contains("\\"))
            throw new IOException("Invalid faction sheet name");
        String path = rulesDirectory(game) + name;
        try (InputStream first = RulesButtons.class.getResourceAsStream(path + ".jpg");
             InputStream second = RulesButtons.class.getResourceAsStream(path + "2.jpg")) {
            if (first == null) {
                text(event, "No faction sheet is available for " + name + ".");
                return;
            }
            MessageCreateBuilder message = new MessageCreateBuilder().setContent("**" + name + "**");
            message.addFiles(FileUpload.fromData(first.readAllBytes(), name + ".jpg"));
            if (second != null)
                message.addFiles(FileUpload.fromData(second.readAllBytes(), name + "2.jpg"));
            event.getHook().sendMessage(message.build()).setEphemeral(true).complete();
        }
    }

    static List<String> treachery(Game game) {
        List<TreacheryCard> cards = new ArrayList<>(game.getTreacheryDeck());
        cards.addAll(game.getTreacheryDiscard());
        for (Faction faction : game.getFactions())
            cards.addAll(faction.getTreacheryHand());
        return cards.stream().map(TreacheryCard::name).toList();
    }

    static List<String> nexusCards(Game game) {
        List<String> names = new ArrayList<>();
        game.getNexusDeck().forEach(card -> names.add(card.name()));
        for (Faction faction : game.getFactions())
            if (faction.getNexusCard() != null)
                names.add(faction.getNexusCard().name());
        return names;
    }

    private enum Gallery {
        TREACHERY,
		LEADER_SKILLS,
		NEXUS
    }

    private static void gallery(ButtonInteractionEvent event, List<String> cards, Gallery gallery) {
        if (cards.isEmpty())
            text(event, "No cards are available.");
        String emoji = switch (gallery) {
            case TREACHERY -> Emojis.TREACHERY;
            case LEADER_SKILLS -> Emojis.LEADER;
            case NEXUS -> Emojis.NEXUS;
        };
        Map<String, Integer> counts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (String name : cards)
            counts.merge(name, 1, Integer::sum);

        List<String> names = new ArrayList<>(counts.keySet());
        for (int start = 0; start < names.size(); start += 10) {
            MessageCreateBuilder page = new MessageCreateBuilder();
            StringBuilder content = new StringBuilder();
            for (int index = start; index < Math.min(start + 10, names.size()); index++) {
                String name = names.get(index);
                int count = counts.get(name);
                content.append(emoji).append(" ");
                if (count > 1)
                    content.append(count).append("x ");
                content.append(name).append("\n");
                Optional<FileUpload> image = switch (gallery) {
                    case TREACHERY -> CardImages.getTreacheryCardImage(event.getGuild(), name);
                    case LEADER_SKILLS -> CardImages.getLeaderSkillImage(event.getGuild(), name);
                    case NEXUS -> CardImages.getNexusImage(event.getGuild(), name);
                };
                if (image.isPresent()) {
                    FileUpload file = image.get();
                    page.addFiles(file.setName((index + 1) + "-" + file.getName()));
                }
            }
            page.setContent(EmojiCache.tagEmojis(content.toString()));
            event.getHook().sendMessage(page.build()).setEphemeral(true).complete();
        }
    }

    static List<String> spiceNames(Game game) {
        List<String> names = new ArrayList<>();
        if (game.getRuleset() == Ruleset.GF9_KH) {
            var cards = new ArrayList<>(game.getDoubleSpiceDeck());
            cards.addAll(game.getDoubleSpiceDiscard());
            for (var card : cards) {
                String name = card.firstTerritoryName();
                if (!name.equalsIgnoreCase("Little Maker") && !name.equalsIgnoreCase("Shai-Hulud"))
                    name += " and " + card.secondTerritoryName();
                names.add(name);
            }
        } else {
            List<SpiceCard> cards = new ArrayList<>(game.getSpiceDeck());
            cards.addAll(game.getSpiceDiscardA());
            cards.addAll(game.getSpiceDiscardB());
            cards.forEach(card -> names.add(card.name()));
        }
        Collections.shuffle(names);
        return names;
    }

    private static void spice(ButtonInteractionEvent event, Game game) {
        String header = EmojiCache.tagEmojis(Emojis.SPICE + " Deck:\n");
        StringJoiner page = new StringJoiner(", ");
        for (String name : spiceNames(game)) {
            if (header.length() + page.length() + 2 + name.length() > 2000) {
                text(event, header + page);
                page = new StringJoiner(", ");
            }
            page.add(name);
        }
        text(event, header + page);
    }
}
