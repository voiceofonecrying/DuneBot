package model;

import caches.LeaderSkillCardsCache;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import constants.Emojis;
import enums.GameOption;
import enums.Variant;
import enums.MoveType;
import enums.Ruleset;
import enums.SetupStep;
import enums.UpdateType;
import exceptions.InvalidGameStateException;
import helpers.Exclude;
import model.Battle;
import model.Battles;
import model.Bidding;
import model.DoubleSpiceCard;
import model.DuneChoice;
import model.Force;
import model.IdualiTerritory;
import model.Leader;
import model.LeaderSkillCard;
import model.MentatPause;
import model.NexusCard;
import model.Revival;
import model.SpiceBlowAndNexus;
import model.SpiceCard;
import model.StrongholdCard;
import model.TechToken;
import model.Territories;
import model.Territory;
import model.TleilaxuTanks;
import model.TraitorCard;
import model.TreacheryCard;
import model.Battle;
import model.Battles;
import model.Bidding;
import model.DoubleSpiceCard;
import model.DuneChoice;
import model.Force;
import model.IdualiTerritory;
import model.Leader;
import model.LeaderSkillCard;
import model.MentatPause;
import model.NexusCard;
import model.Revival;
import model.SpiceBlowAndNexus;
import model.SpiceCard;
import model.StrongholdCard;
import model.TechToken;
import model.Territories;
import model.Territory;
import model.TleilaxuTanks;
import model.TraitorCard;
import model.TreacheryCard;
import model.factions.*;
import model.topics.DuneTopic;
import net.dv8tion.jda.internal.utils.tuple.ImmutablePair;
import net.dv8tion.jda.internal.utils.tuple.Pair;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.text.MessageFormat;
import java.util.*;
import java.util.stream.Collectors;

import static model.Initializers.getCSVFile;
import static model.Initializers.getJSONString;

public class Game {
    private String gameRole;
    private int turn;
    private int phase;
    private int subPhase;
    private int phaseForTracker;
    private int playerCount;
    private String modRole;
    private Ruleset ruleset;
    private SpiceBlowAndNexus spiceBlowAndNexus;
    private SpiceHarvest spiceHarvest;
    private boolean spiceHarvestApplied;
    private Bidding bidding;
    private Revival revival;
    private Battles battles;
    private MentatPause mentatPause;
    private List<String> bribesThisTurn;
    private final Deque<String> turnOrder;
    private final List<Faction> factions;
    private final HashMap<String, String> forceEmojis;
    private final Territories territories;
    private final LinkedList<SpiceCard> spiceDeck;
    private final LinkedList<SpiceCard> spiceDiscardA;
    private final LinkedList<SpiceCard> spiceDiscardB;
    private final LinkedList<DoubleSpiceCard> doubleSpiceDeck;
    private final LinkedList<DoubleSpiceCard> doubleSpiceDiscard;
    private String littleMakerPlacement;
    private SpiceCard discardATopBeforeReshuffle;
    private final LinkedList<TraitorCard> traitorDeck;
    private final LinkedList<LeaderSkillCard> leaderSkillDeck;
    private final HashMap<String, String> homebrewLeaderSkillDescriptions;
    private final HashMap<String, String> homebrewLeaderSkillInBattleDescriptions;
    private final LinkedList<NexusCard> nexusDeck;
    private final LinkedList<NexusCard> nexusDiscard;
    private final TleilaxuTanks tleilaxuTanks;
    private final LinkedList<Leader> leaderTanks;
    private Leader dukeVidal;
    private transient final HashMap<String, List<String>> adjacencyList;
    private final HashMap<String, String> homeworlds;
    private final HashMap<String, String> idualiLocations;
    private final List<String> hieregTokens;
    private final List<String> smugglerTokens;
    private final LinkedList<TreacheryCard> treacheryDeck;
    private final LinkedList<TreacheryCard> treacheryDiscard;
    private boolean robberyDiscardOutstanding;
    private int hmsRotation = 0;
    private boolean ixHMSActionRequired;
    private HashMap<Integer, List<String>> quotes;
    private Boolean mute;
    private String phaseForWhispers;
    private Set<GameOption> gameOptions;
    private Set<Variant> variants;
    private String mod;
    private final HashMap<String, Integer> modCommandExecutions;
    private boolean teamMod = false;
    private String modRoleMention;
    private String gameRoleMention;
    private boolean shieldWallDestroyed;
    private boolean sandtroutInPlay;
    private List<SetupStep> setupSteps;
    private boolean setupStarted;
    private boolean setupFinished;
    private int storm;
    private Integer dial1;
    private Integer dial2;
    private int stormMovement;
    private boolean onHold;

    @Exclude
    private Set<UpdateType> updateTypes;
    @Exclude
    private DuneTopic turnSummary;
    @Exclude
    private DuneTopic whispers;
    private boolean whispersTagged = false;
    @Exclude
    private DuneTopic gameActions;
    @Exclude
    private DuneTopic modInfo;
    @Exclude
    private DuneTopic modLedger;
    @Exclude
    private DuneTopic biddingPhase;
    @Exclude
    private DuneTopic bribes;

    public Game() throws IOException {
        this(6);
    }

    public Game(int playerCount) throws IOException {
        super();

        this.turn = 0;
        this.phase = 0;
        this.subPhase = 0;
        this.phaseForTracker = 0;
        this.bidding = null;
        revival = null;
        turnOrder = new LinkedList<>();
        factions = new LinkedList<>();
        forceEmojis = new HashMap<>();
        territories = new Territories();
        CSVParser csvParser = getCSVFile("Territories.csv");
        for (CSVRecord csvRecord : csvParser) {
            territories.put(csvRecord.get(0), new Territory(csvRecord.get(0), Integer.parseInt(csvRecord.get(1)), Boolean.parseBoolean(csvRecord.get(2)), Boolean.parseBoolean(csvRecord.get(3)), false, Boolean.parseBoolean(csvRecord.get(4)), Boolean.parseBoolean(csvRecord.get(5))));
        }

        this.gameOptions = new HashSet<>();
        this.variants = new HashSet<>();
        this.playerCount = playerCount;
        this.ruleset = Ruleset.GF9_CLASSIC;
        this.spiceDeck = new LinkedList<>();
        this.traitorDeck = new LinkedList<>();
        this.leaderSkillDeck = new LinkedList<>();
        this.doubleSpiceDeck = new LinkedList<>();
        this.homebrewLeaderSkillDescriptions = new HashMap<>();
        this.homebrewLeaderSkillInBattleDescriptions = new HashMap<>();
        this.spiceDiscardA = new LinkedList<>();
        this.spiceDiscardB = new LinkedList<>();
        this.doubleSpiceDiscard = new LinkedList<>();
        this.tleilaxuTanks = new TleilaxuTanks();
        this.leaderTanks = new LinkedList<>();
        this.dukeVidal = null;
        this.nexusDeck = new LinkedList<>();
        this.nexusDiscard = new LinkedList<>();
        this.homeworlds = new HashMap<>();
        this.idualiLocations = new HashMap<>();
        this.hieregTokens = new LinkedList<>();
        this.smugglerTokens = new LinkedList<>();
        this.treacheryDeck = new LinkedList<>();
        this.treacheryDiscard = new LinkedList<>();
        this.robberyDiscardOutstanding = false;
        this.ixHMSActionRequired = false;
        this.shieldWallDestroyed = false;
        this.phaseForWhispers = "";
        this.mod = "";
        this.modCommandExecutions = new HashMap<>();
        this.gameRoleMention = "";
        this.storm = 18;
        this.stormMovement = 0;
        this.onHold = false;
        this.quotes = new HashMap<>();

        csvParser = getCSVFile("TreacheryCards.csv");
        for (CSVRecord csvRecord : csvParser) {
            treacheryDeck.add(new TreacheryCard(csvRecord.get(0)));
        }

        csvParser = getCSVFile("SpiceCards.csv");
        for (CSVRecord csvRecord : csvParser) {
            spiceDeck.add(new SpiceCard(csvRecord.get(0), Integer.parseInt(csvRecord.get(1)), Integer.parseInt(csvRecord.get(2)), null, null));
        }

        csvParser = getCSVFile("DoubleSpiceCards.csv");
        for (CSVRecord csvRecord : csvParser) {
            doubleSpiceDeck.add(new DoubleSpiceCard(csvRecord.get(0), Integer.parseInt(csvRecord.get(1)), Integer.parseInt(csvRecord.get(2)), csvRecord.get(3), Integer.parseInt(csvRecord.get(4)), Integer.parseInt(csvRecord.get(5))));
        }

        LeaderSkillCardsCache.getNames().forEach(name -> leaderSkillDeck.add(new LeaderSkillCard(LeaderSkillCardsCache.getCardInfo(name).get("Name"))));

        csvParser = getCSVFile("NexusCards.csv");
        for (CSVRecord csvRecord : csvParser) {
            nexusDeck.add(new NexusCard(csvRecord.get(0)));
        }

        csvParser = getCSVFile("quotes.csv");
        for (CSVRecord csvRecord : csvParser) {
            quotes.computeIfAbsent(Integer.valueOf(csvRecord.get(0)), _ -> new LinkedList<>());
            quotes.get(Integer.valueOf(csvRecord.get(0))).add(csvRecord.get(1));
        }

        smugglerTokens.add("Orgiz Processing Station");
        smugglerTokens.add("Treachery Card Stash");
        smugglerTokens.add("Spice Stash");
        smugglerTokens.add("Ornithopter");

        hieregTokens.add("Jacurutu Sietch");
        hieregTokens.add("Cistern");
        hieregTokens.add("Ecological Testing Station");
        hieregTokens.add("Shrine");

        Collections.shuffle(nexusDeck);
        Collections.shuffle(smugglerTokens);
        Collections.shuffle(hieregTokens);

        String json = getJSONString("AdjacencyList.json");
        this.adjacencyList = new HashMap<>();
        JsonObject jsonObject = JsonParser.parseString(json).getAsJsonObject();
        for (Map.Entry<String, JsonElement> territory : jsonObject.entrySet()) {
            List<String> adjacent = new LinkedList<>();
            for (JsonElement adj : territory.getValue().getAsJsonArray().asList()) {
                adjacent.add(adj.getAsString());
            }
            adjacencyList.put(territory.getKey(), adjacent);
        }

        this.sandtroutInPlay = false;
    }

    public Bidding startBidding() {
        bidding = new Bidding(this);
        setUpdated(UpdateType.MAP);
        return bidding;
    }

    public void endBidding() {
        bidding = null;
    }

    public void startRevival() throws InvalidGameStateException {
        revival = new Revival(this);
    }

    public boolean isRecruitsInPlay() {
        if (revival == null)
            return false;
        else
            return revival.isRecruitsInPlay();
    }

    public boolean endRevival(Game game) throws InvalidGameStateException {
        String factionsStillToRevive = String.join(", ", factions.stream().filter(Faction::isPaidRevivalTBD).map(Faction::getName).toList());
        if (!factionsStillToRevive.isEmpty())
            throw new InvalidGameStateException(factionsStillToRevive + " must decide on paid revivals before the game can advance.");
        if (revival.isEcazAmbassadorsToBePlaced())
            throw new InvalidGameStateException("Ecaz must finish placing ambassadors before the game can advance.");
        BTFaction bt = game.getBTFactionOrNull();
        if (bt != null && bt.isBtHTActive())
            throw new InvalidGameStateException("BT must decide on High Threshold free revival placement before the game can advance.");
        if (!revival.isEcazAskedAboutAmbassadors() && revival.ecazAmbassadorPlacement(game))
            return false;
        revival = null;
        return true;
    }

    public Set<Variant> getVariants() {
        return variants;
    }

    public boolean hasVariant(Variant variant) {
        return getVariants().contains(variant);
    }

    public void addVariant(Variant variant) throws InvalidGameStateException {
        if (this.variants == null) {
            this.variants = new HashSet<>();
        }
        this.variants.add(variant);

        if(variant == Variant.HOMEWORLDS && (playerCount > 7 || (playerCount == 7 && hasEmperorFaction())))
            throw new InvalidGameStateException("Reduce the player count to enable homeworlds");
    }

    public void resetVariants() {
        this.variants.clear();
    }

    public void removeVariant(Variant variant) {
        this.variants.remove(variant);
    }

    public Set<GameOption> getGameOptions() {
        return gameOptions;
    }

    public boolean hasGameOption(GameOption gameOption) {
        return getGameOptions().contains(gameOption);
    }

    public void addGameOption(GameOption gameOption) throws InvalidGameStateException {
        if (this.gameOptions == null) {
            this.gameOptions = new HashSet<>();
        }
        this.gameOptions.add(gameOption);

        if (gameOption == GameOption.DISCOVERY_CARDS_IN_TOP_HALF)
            this.gameOptions.add(GameOption.DISCOVERY_TOKENS);
        else if(gameOption == GameOption.HOMEWORLDS && (playerCount > 7 || (playerCount == 7 && hasEmperorFaction())))
            throw new InvalidGameStateException("Reduce the player count to enable homeworlds");

        if (gameOption == GameOption.DISCOVERY_TOKENS && hasGameOption(GameOption.REPLACE_SHAI_HULUD_WITH_MAKER))
            modInfo.publish("The game already has REPLACE_SHAI_HULUD_WITH_MAKER. The " + Emojis.SPICE + " deck will have 5 Shai-Huluds and 2 Great Makers.");
        else if (gameOption == GameOption.REPLACE_SHAI_HULUD_WITH_MAKER && hasGameOption(GameOption.DISCOVERY_TOKENS))
            modInfo.publish("The game already has DISCOVERY_TOKENS. The " + Emojis.SPICE + " deck will have 5 Shai-Huluds and 2 Great Makers.");
    }

    public void removeGameOption(GameOption gameOption) {
        this.gameOptions.remove(gameOption);
    }

    public List<SetupStep> getSetupSteps() {
        return setupSteps;
    }

    public void setSetupSteps(List<SetupStep> setupSteps) {
        this.setupSteps = setupSteps;
    }

    public boolean isSetupStarted() {
        return setupStarted;
    }

    public void setSetupStarted(boolean setupStarted) {
        this.setupStarted = setupStarted;
    }

    public boolean isSetupFinished() {
        return setupFinished;
    }

    public void setSetupFinished(boolean setupFinished) {
        this.setupFinished = setupFinished;
        this.getFactions().forEach(f -> f.setUpdated(UpdateType.MISC_FRONT_OF_SHIELD));
    }

    public void setDotPosition(String factionName, int dotPosition) throws InvalidGameStateException {
        if (setupFinished && mentatPause == null)
            throw new InvalidGameStateException("Faction positions can only be changed during Setup or in Mentat Pause.");
        Faction faction = getFaction(factionName);
        int newPosition = dotPosition - 1;
        String orderBefore = String.join(" ", factions.stream().map(Faction::getEmoji).toList());
        int currentPosition = factions.indexOf(faction);
        factions.set(currentPosition, factions.get(newPosition));
        factions.set(newPosition, faction);
        String orderAfter = String.join(" ", factions.stream().map(Faction::getEmoji).toList());
        modInfo.publish("Moving " + Emojis.getFactionEmoji(factionName) + " to position " + dotPosition + ".\n"
                + "Order before: " + orderBefore + "\n" + "Order after: " + orderAfter);
        setUpdated(UpdateType.MAP);
    }

    public void setUpdated(UpdateType updateType) {
        if (this.updateTypes == null) this.updateTypes = new HashSet<>();
        this.updateTypes.add(updateType);
    }

    public Set<UpdateType> getUpdateTypes() {
        if (this.updateTypes == null) this.updateTypes = new HashSet<>();
        return this.updateTypes;
    }

    public void triggerExtortionToken() {
        if (mentatPause == null)
            mentatPause = new MentatPause();
        mentatPause.triggerExtortionToken();
    }

    public boolean isRobberyDiscardOutstanding() {
        return robberyDiscardOutstanding;
    }

    public void setRobberyDiscardOutstanding(boolean robberyDiscardOutstanding) {
        this.robberyDiscardOutstanding = robberyDiscardOutstanding;
    }

    public void rotateHMS90degrees() {
        hmsRotation = (hmsRotation + 90) % 360;
        setUpdated(UpdateType.MAP);
    }

    public int getHmsRotation() {
        return hmsRotation;
    }

    public boolean isIxHMSActionRequired() {
        return ixHMSActionRequired;
    }

    public void setIxHMSActionRequired(boolean ixHMSActionRequired) {
        this.ixHMSActionRequired = ixHMSActionRequired;
    }

    public boolean isOnHold() {
        return onHold;
    }

    public void setOnHold(boolean onHold) {
        this.onHold = onHold;
    }

    public void choamCharity() {
        turnSummary.publish("**Turn " + turn + " CHOAM Charity Phase**");
        setPhaseForWhispers("Turn " + turn + " CHOAM Charity Phase\n");
        int multiplier = 1;

        int choamGiven = 0;
        ChoamFaction choam = getCHOAMFactionOrNull();
        if (choam != null) {
            multiplier = choam.getChoamMultiplier(turn);
            if (multiplier == 0) {
                turnSummary.publish("CHOAM Charity is cancelled!");
                return;
            } else if (multiplier == 2) {
                turnSummary.publish("CHOAM charity is doubled! No bribes may be made while the Inflation token is Double side up.");
            }
            int choamSpiceReceived = 2 * factions.size() * multiplier;
            choam.addSpice(choamSpiceReceived, "CHOAM Charity");
            turnSummary.publish(Emojis.CHOAM + " receives " + choamSpiceReceived + " " + Emojis.SPICE + " in dividends from their many investments.");
        }
        for (Faction faction : factions) {
            if (faction instanceof ChoamFaction)
                continue;
            if (faction.isDecliningCharity()) {
                faction.getLedger().publish("Charity was declined.");
                continue;
            }
            int spice = faction instanceof BGFaction ? 0 : faction.getSpice();
            if (spice < 2) {
                int charity = multiplier * (2 - spice);
                choamGiven += charity;
                if (hasHomeworlds() && !faction.isHighThreshold())
                    charity++;
                turnSummary.publish(faction.getEmoji() + " have received " + charity + " " + Emojis.SPICE + " in CHOAM Charity.");
                if (hasTechTokens() && !hasGameOption(GameOption.ALTERNATE_SPICE_PRODUCTION) && !(faction instanceof BGFaction))
                    TechToken.addSpice(this, TechToken.SPICE_PRODUCTION);
                faction.addSpice(charity, "CHOAM Charity");
            }
        }
        if (choam != null) {
            turnSummary.publish(Emojis.CHOAM + " has paid " + choamGiven + " " + Emojis.SPICE + " to factions in need.");
            choam.subtractSpice(choamGiven, "CHOAM Charity given");
        }
        if (hasTechTokens() && !hasGameOption(GameOption.ALTERNATE_SPICE_PRODUCTION))
            TechToken.collectSpice(this, TechToken.SPICE_PRODUCTION);
    }

    public boolean isInBiddingPhase() {
        return bidding != null;
    }

    public Bidding getBidding() throws InvalidGameStateException {
        if (bidding == null) throw new InvalidGameStateException("Game is not in bidding phase.");
        return bidding;
    }

    public Revival getRevival() throws InvalidGameStateException {
        if (revival == null) throw new InvalidGameStateException("Game is not in revival phase.");
        return revival;
    }

    public Battles getBattles() throws InvalidGameStateException {
        if (battles == null) throw new InvalidGameStateException("Game is not in battle phase.");
        return battles;
    }

    public List<Faction> getFactions() {
        return factions;
    }

    public Territories getTerritories() {
        return territories;
    }

    /**
     * Returns the territory with the given name.
     *
     * @param name The territory's name.
     * @return The territory with the given name.
     */
    public Territory getTerritory(String name) {
        Territory territory = territories.get(name);
        if (territory == null) {
            throw new IllegalArgumentException("No territory with name " + name);
        }
        return territory;
    }

    public String getGameRole() {
        return gameRole;
    }

    public void setGameRole(String gameRole) {
        this.gameRole = gameRole;
    }

    public String getModRole() {
        return modRole;
    }

    public void setModRole(String modRole) {
        this.modRole = modRole;
    }

    public boolean isTeamMod() {
        return teamMod;
    }

    public void setTeamMod(boolean teamMod) {
        this.teamMod = teamMod;
    }

    public void modExecutedACommand(String modAsMention) {
        Integer numCalls = modCommandExecutions.get(modAsMention);
        if (numCalls == null)
            numCalls = 0;
        modCommandExecutions.put(modAsMention, ++numCalls);
    }

    public HashMap<String, Integer> getModCommandExecutions() {
        return modCommandExecutions;
    }

    public String getMod() {
        return mod;
    }

    public void setMod(String mod) {
        this.mod = mod;
    }

    public String getModRoleMention() {
        return modRoleMention;
    }

    public void setModRoleMention(String modRoleMention) {
        this.modRoleMention = modRoleMention;
    }

    public String getModOrRoleMention() {
        return teamMod ? modRoleMention : mod;
    }

    public String getGameRoleMention() {
        return gameRoleMention;
    }

    public void setGameRoleMention(String gameRoleMention) {
        this.gameRoleMention = gameRoleMention;
    }

    public void setPhaseForWhispers(String phaseForWhispers) {
        this.phaseForWhispers = phaseForWhispers;
    }

    public void publishWhisper(String whisper) {
        whispers.publish(phaseForWhispers + whisper);
        phaseForWhispers = "";
    }

    public Boolean getMute() {
        return mute;
    }

    public void setMute(Boolean mute) {
        this.mute = mute;
    }

    private Optional<Faction> findFaction(String name) {
        return factions.stream()
                .filter(f -> f.getName().equalsIgnoreCase(name))
                .findFirst();
    }

    /**
     * Get the named faction object
     *
     * @return the Faction object if the faction is in the game
     * @throws IllegalArgumentException if the faction is not in the game
     */
    public Faction getFaction(String name) {
        return findFaction(name).orElseThrow(() -> new IllegalArgumentException("No faction with name " + name));
    }

    /**
     * Get the named faction object
     *
     * @return the Faction object if the faction is in the game, null if not in the game
     */
    public Faction getFactionOrNull(String name) {
        return factions.stream().filter(f -> f.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    /**
     * Get the Atreides faction object
     *
     * @return the AtreidesFaction object if Atreides is in the game
     * @throws IllegalArgumentException if Atreides is not in the game
     */
    public AtreidesFaction getAtreidesFaction() {
        return (AtreidesFaction) getFaction("Atreides");
    }

    /**
     * Get the Atreides faction object
     *
     * @return the AtreidesFaction object if Atreides is in the game or null if Atreides is not in the game
     */
    public AtreidesFaction getAtreidesFactionOrNull() {
        return (AtreidesFaction) getFactionOrNull("Atreides");
    }

    /**
     * Get the BG faction object
     *
     * @return the BGFaction object if BG is in the game
     * @throws IllegalArgumentException if BG is not in the game
     */
    public BGFaction getBGFaction() {
        return (BGFaction) getFaction("BG");
    }

    /**
     * Get the BG faction object
     *
     * @return the BGFaction object if BG is in the game or null if BG is not in the game
     */
    public BGFaction getBGFactionOrNull() {
        return (BGFaction) getFactionOrNull("BG");
    }

    /**
     * Get the Emperor faction object
     *
     * @return the EmperorFaction object if Emperor is in the game
     * @throws IllegalArgumentException if Emperor is not in the game
     */
    public EmperorFaction getEmperorFaction() {
        return (EmperorFaction) getFaction("Emperor");
    }

    /**
     * Get the Emperor faction object
     *
     * @return the EmperorFaction object if Emperor is in the game or null if Emperor is not in the game
     */
    public EmperorFaction getEmperorFactionOrNull() {
        return (EmperorFaction) getFactionOrNull("Emperor");
    }

    /**
     * Get the Fremen faction object
     *
     * @return the FremenFaction object if Fremen is in the game
     * @throws IllegalArgumentException if Fremen is not in the game
     */
    public FremenFaction getFremenFaction() {
        return (FremenFaction) getFaction("Fremen");
    }

    /**
     * Get the Fremen faction object
     *
     * @return the FremenFaction object if Fremen is in the game or null if Fremen is not in the game
     */
    public FremenFaction getFremenFactionOrNull() {
        return (FremenFaction) getFactionOrNull("Fremen");
    }

    /**
     * Get the Guild faction object
     *
     * @return the GuildFaction object if Guild is in the game
     * @throws IllegalArgumentException if Guild is not in the game
     */
    public GuildFaction getGuildFaction() {
        return (GuildFaction) getFaction("Guild");
    }

    /**
     * Get the Guild faction object
     *
     * @return the GuildFaction object if Guild is in the game or null if Guild is not in the game
     */
    public GuildFaction getGuildFactionOrNull() {
        return (GuildFaction) getFactionOrNull("Guild");
    }

    /**
     * Get the Harkonnen faction object
     *
     * @return the HarkonnenFaction object if Harkonnen is in the game
     * @throws IllegalArgumentException if Harkonnen is not in the game
     */
    public HarkonnenFaction getHarkonnenFaction() {
        return (HarkonnenFaction) getFaction("Harkonnen");
    }

    /**
     * Get the Harkonnen faction object
     *
     * @return the HarkonnenFaction object if Harkonnen is in the game or null if Harkonnen is not in the game
     */
    public HarkonnenFaction getHarkonnenFactionOrNull() {
        return (HarkonnenFaction) getFactionOrNull("Harkonnen");
    }

    /**
     * Get the BT faction object
     *
     * @return the BTFaction object if BT is in the game
     * @throws IllegalArgumentException if BT is not in the game
     */
    public BTFaction getBTFaction() {
        return (BTFaction) getFaction("BT");
    }

    /**
     * Get the BT faction object
     *
     * @return the BTFaction object if BT is in the game or null if BT is not in the game
     */
    public BTFaction getBTFactionOrNull() {
        return (BTFaction) getFactionOrNull("BT");
    }

    /**
     * Get the Ix faction object
     *
     * @return the IxFaction object if Ix is in the game
     * @throws IllegalArgumentException if Ix is not in the game
     */
    public IxFaction getIxFaction() {
        return (IxFaction) getFaction("Ix");
    }

    /**
     * Get the CHOAM faction object
     *
     * @return the ChoamFaction object if CHOAM is in the game
     * @throws IllegalArgumentException if CHOAM is not in the game
     */
    public ChoamFaction getCHOAMFaction() {
        return (ChoamFaction) getFaction("CHOAM");
    }

    /**
     * Get the CHOAM faction object
     *
     * @return the ChoamFaction object if CHOAM is in the game or null if CHOAM is not in the game
     */
    public ChoamFaction getCHOAMFactionOrNull() {
        return (ChoamFaction) getFactionOrNull("CHOAM");
    }

    /**
     * Get the Richese faction object
     *
     * @return the RicheseFaction object if Richese is in the game
     * @throws IllegalArgumentException if Richese is not in the game
     */
    public RicheseFaction getRicheseFaction() {
        return (RicheseFaction) getFaction("Richese");
    }

    /**
     * Get the Richese faction object
     *
     * @return the RicheseFaction object if Richese is in the game or null if Richese is not in the game
     */
    public RicheseFaction getRicheseFactionOrNull() {
        return (RicheseFaction) getFactionOrNull("Richese");
    }

    /**
     * Get the Ecaz faction object
     *
     * @return the EcazFaction object if Ecaz is in the game
     * @throws IllegalArgumentException if Ecaz is not in the game
     */
    public EcazFaction getEcazFaction() {
        return (EcazFaction) getFaction("Ecaz");
    }

    /**
     * Get the Ecaz faction object
     *
     * @return the EcazFaction object if Ecaz is in the game or null if Ecaz is not in the game
     */
    public EcazFaction getEcazFactionOrNull() {
        return (EcazFaction) getFactionOrNull("Ecaz");
    }

    /**
     * Get the Moritani faction object
     *
     * @return the MoritaniFaction object if Moritani is in the game
     * @throws IllegalArgumentException if Moritani is not in the game
     */
    public MoritaniFaction getMoritaniFaction() {
        return (MoritaniFaction) getFaction("Moritani");
    }

    /**
     * Get the Moritani faction object
     *
     * @return the MoritaniFaction object if Moritani is in the game or null if Moritani is not in the game
     */
    public MoritaniFaction getMoritaniFactionOrNull() {
        return (MoritaniFaction) getFactionOrNull("Moritani");
    }

    /**
     * Get the Mikarrol faction object
     *
     * @return the MikarrolFaction object if Mikarrol is in the game
     * @throws IllegalArgumentException if Mikarrol is not in the game
     */
    public MikarrolFaction getMikarrolFaction() {
        return (MikarrolFaction) getFaction("Mikarrol");
    }

    /**
     * Get the Mikarrol faction object
     *
     * @return the MikarrolFaction object if Mikarrol is in the game or null if Mikarrol is not in the game
     */
    public MikarrolFaction getMikarrolFactionOrNull() {
        return (MikarrolFaction) getFactionOrNull("Mikarrol");
    }

    /**
     * Get the Iduali faction object
     *
     * @return the IdualiFaction object if Iduali is in the game
     * @throws IllegalArgumentException if Iduali is not in the game
     */
    public IdualiFaction getIdualiFaction() {
        return (IdualiFaction) getFaction("Iduali");
    }

    /**
     * Get the Iduali faction object
     *
     * @return the IdualiFaction object if Iduali is in the game or null if Iduali is not in the game
     */
    public IdualiFaction getIdualiFactionOrNull() {
        return (IdualiFaction) getFactionOrNull("Iduali");
    }

    public boolean hasFaction(String name) {
        return findFaction(name).isPresent();
    }

    public boolean hasBGFaction() {
        return hasFaction("BG");
    }

    public boolean hasEmperorFaction() {
        return hasFaction("Emperor");
    }

    public boolean hasFremenFaction() {
        return hasFaction("Fremen");
    }

    public boolean hasGuildFaction() {
        return hasFaction("Guild");
    }

    public boolean hasHarkonnenFaction() {
        return hasFaction("Harkonnen");
    }

    public boolean hasBTFaction() {
        return hasFaction("BT");
    }

    public boolean hasIxFaction() {
        return hasFaction("Ix");
    }

    public boolean hasCHOAMFaction() {
        return hasFaction("CHOAM");
    }

    public boolean hasRicheseFaction() {
        return hasFaction("Richese");
    }

    public boolean hasEcazFaction() {
        return hasFaction("Ecaz");
    }

    public boolean hasMoritaniFaction() {
        return hasFaction("Moritani");
    }

    public boolean hasMikarrolFaction() {
        return hasFaction("Mikarrol");
    }

    public boolean hasIdualiFaction() {
        return hasFaction("Iduali");
    }

    public void addFaction(Faction faction) {
        if (faction == null)
            throw new IllegalArgumentException("Cannot add a null faction");
        faction.joinGame(this);
        factions.add(faction);
        forceEmojis.put(faction.getName(), faction.getForceEmoji());
        if (faction.getSpecialForceEmoji() != null)
            forceEmojis.put(faction.getName() + "*", faction.getSpecialForceEmoji());
    }

    public String getForceEmoji(String forceName) {
        switch (forceName) {
            case "Advisor" -> {
                return Emojis.BG_ADVISOR;
            }
            case "NoField" -> {
                return Emojis.NO_FIELD;
            }
        }
        return forceEmojis.get(forceName);
    }

    public LinkedList<TreacheryCard> getTreacheryDeck() {
        return treacheryDeck;
    }

    public LinkedList<SpiceCard> getSpiceDeck() {
        return spiceDeck;
    }

    public LinkedList<DoubleSpiceCard> getDoubleSpiceDeck() {
        return doubleSpiceDeck;
    }

    public LinkedList<TraitorCard> getTraitorDeck() {
        return traitorDeck;
    }

    public int getSpiceDeckSize() {
        return ruleset != Ruleset.GF9_KH ? spiceDeck.size() : doubleSpiceDeck.size();
    }

    public LinkedList<LeaderSkillCard> getLeaderSkillDeck() {
        return leaderSkillDeck;
    }

    public void addHomebrewLeaderSkill(String leaderSkillName, String leaderSkillInFront, String leaderSkillInBattle) {
        homebrewLeaderSkillDescriptions.put(leaderSkillName, leaderSkillInFront);
        homebrewLeaderSkillInBattleDescriptions.put(leaderSkillName, leaderSkillInBattle);
        leaderSkillDeck.add(new LeaderSkillCard(leaderSkillName));
    }

    public String getHomebrewLeaderSkillDescription(String leaderSkillName) {
        String description = homebrewLeaderSkillDescriptions.get(leaderSkillName);
        return description == null ? "" : description;
    }

    public String getHomebrewLeaderSkillInBattleDescription(String leaderSkillName) {
        String description = homebrewLeaderSkillInBattleDescriptions.get(leaderSkillName);
        return description == null ? "" : description;
    }

    public LinkedList<TreacheryCard> getTreacheryDiscard() {
        return treacheryDiscard;
    }

    public LinkedList<SpiceCard> getSpiceDiscardA() {
        return spiceDiscardA;
    }

    public LinkedList<SpiceCard> getSpiceDiscardB() {
        return spiceDiscardB;
    }

    public LinkedList<DoubleSpiceCard> getDoubleSpiceDiscard() {
        return doubleSpiceDiscard;
    }

    public int getTurn() {
        return turn;
    }

    public void setTurn(int turn) {
        this.turn = turn;
    }

    public int getPlayerCount() {
        return playerCount;
    }

    public void setPlayerCount(int playerCount) throws InvalidGameStateException {
        if (isSetupFinished())
            throw new InvalidGameStateException("The game has already begun");
        this.playerCount = playerCount;
    }

    public boolean isFull() {
       return getFactions().size() >= playerCount;
    }

    public Ruleset getRuleset() {
        return ruleset;
    }

    public void setRuleset(Ruleset ruleset) throws IOException {
        this.ruleset = ruleset;
        if (!isSetupFinished() && hasRicheseFaction())
            getRicheseFaction().resetStartingCache(ruleset);
        treacheryDeck.clear();
        treacheryDiscard.clear();
        CSVParser csvParser = getCSVFile("TreacheryCards.csv");
        for (CSVRecord csvRecord : csvParser) {
            treacheryDeck.add(new TreacheryCard(csvRecord.get(0)));
        }

        switch(ruleset) {
            case Ruleset.GF9_KH -> {
                treacheryDeck.add(new TreacheryCard("Solaris"));
                treacheryDeck.add(new TreacheryCard("Solaris"));
                modInfo.publish("The ruleset has been changed to 2026 GF9 variant. Treachery deck reset and 2 Solaris added.");
            }
            case Ruleset.KISS -> {
                treacheryDiscard.add(new TreacheryCard("Karama"));
                treacheryDiscard.add(new TreacheryCard("Hunter Seeker"));
                treacheryDiscard.add(new TreacheryCard("Basilia Weapon"));
                treacheryDiscard.add(new TreacheryCard("Snooper"));
                treacheryDiscard.add(new TreacheryCard("Shield"));

                modInfo.publish("The ruleset has been changed to KISS, treachery deck reset and 5 cards have been added to discard");
            }
            // case Ruleset.DREAMS -> {
            //     CSVParser csvParser = getCSVFile("DreamsTreacheryCards.csv");
            //     for (CSVRecord csvRecord : csvParser) {
            //         treacheryDeck.add(new TreacheryCard(csvRecord.get(0)));
            //     }
            //     modInfo.publish("The ruleset has been changed to Dream Rules, treachery deck reset");
            // }
            default -> {
                modInfo.publish("The ruleset has been changed. Treachery deck reset");
            }
        }
    }

    public int getPhase() {
        return phase;
    }

    public int getPhaseForTracker() {
        if (phaseForTracker == 0) return phase;
        return phaseForTracker;
    }

    public void setPhase(int phase) {
        this.phase = phase;
    }

    public int getSubPhase() {
        return subPhase;
    }

    public int getStorm() {
        return storm;
    }

    public void setStorm(int storm) {
        this.storm = ((storm - 1) % 18) + 1;
    }

    public boolean setStormDial(Faction faction, int dial) {
        Faction beforeFaction = factions.getLast();
        Faction afterFaction = factions.getFirst();
        if (beforeFaction.getName().equals(faction.getName()))
            dial1 = dial;
        else if (afterFaction.getName().equals(faction.getName()))
            dial2 = dial;
        if (dial1 != null && dial2 != null) {
            turnSummary.publish(beforeFaction.getEmoji() + " dials " + dial1 + ", " + afterFaction.getEmoji() + " dials " + dial2);
            setInitialStorm(dial1, dial2);
            return true;
        }
        return false;
    }

    public int getSigilSector(int playerNumber) {
        return switch (playerCount) {
            case 4 -> switch (playerNumber) {
                case 1 -> 4;
                case 2 -> 8;
                case 3 -> 13;
                case 4 -> 17;
                default -> 1;
            };
            case 5 -> switch (playerNumber) {
                case 2 -> 4;
                case 3 -> 8;
                case 4 -> 12;
                case 5 -> 16;
                default -> 1;
            };
            case 6 -> switch (playerNumber) {
                case 2 -> 4;
                case 3 -> 7;
                case 4 -> 10;
                case 5 -> 13;
                case 6 -> 16;
                default -> 1;
            };
            case 7 -> switch (playerNumber) {
                case 1 -> 2;
                case 2 -> 5;
                case 3 -> 8;
                case 4 -> 10;
                case 5 -> 13;
                case 6 -> 16;
                case 7 -> 18;
                default -> 1;
            };
            case 8 -> switch (playerNumber) {
                case 2 -> 4;
                case 3 -> 6;
                case 4 -> 8;
                case 5 -> 10;
                case 6 -> 13;
                case 7 -> 15;
                case 8 -> 17;
                default -> 1;
            };
            case 9 -> switch (playerNumber) {
                case 1 -> 2;
                case 2 -> 4;
                case 3 -> 6;
                case 4 -> 8;
                case 5 -> 10;
                case 6 -> 12;
                case 7 -> 14;
                case 8 -> 16;
                case 9 -> 18;
                default -> 1;
            };
            case 10 -> switch (playerNumber) {
                case 1 -> 2;
                case 2 -> 4;
                case 3 -> 5;
                case 4 -> 7;
                case 5 -> 9;
                case 6 -> 11;
                case 7 -> 13;
                case 8 -> 14;
                case 9 -> 16;
                case 10 -> 18;
                default -> 1;
            };
            case 11 -> switch (playerNumber) {
                case 1 -> 2;
                case 2 -> 4;
                case 3 -> 5;
                case 4 -> 7;
                case 5 -> 9;
                case 6 -> 10;
                case 7 -> 12;
                case 8 -> 13;
                case 9 -> 15;
                case 10 -> 17;
                case 11 -> 18;
                default -> 1;
            };
            case 12 -> switch (playerNumber) {
                case 2 -> 3;
                case 3 -> 4;
                case 4 -> 6;
                case 5 -> 7;
                case 6 -> 9;
                case 7 -> 10;
                case 8 -> 12;
                case 9 -> 13;
                case 10 -> 15;
                case 11 -> 16;
                case 12 -> 18;
                default -> 1;
            };
            default -> 1;
        };
    }

    public TleilaxuTanks getTleilaxuTanks() {
        return tleilaxuTanks;
    }

    public LinkedList<Leader> getLeaderTanks() {
        return leaderTanks;
    }

    public Leader findLeaderInTanks(String name) {
        return leaderTanks.stream()
                .filter(l -> l.getName().equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(name + " is not in the tanks."));
    }

    public Leader removeLeaderFromTanks(String name) {
        Leader leader = findLeaderInTanks(name);
        leaderTanks.remove(leader);
        return leader;
    }

    public void refreshDukeVidal() {
        Optional<Leader> optVidal;
        optVidal = leaderTanks.stream().filter(l -> l.getName().equals("Duke Vidal")).findFirst();
        if (optVidal.isPresent()) {
            dukeVidal = optVidal.get();
        } else {
            for (Faction f : factions) {
                optVidal = f.getLeader("Duke Vidal");
                if (optVidal.isPresent()) {
                    dukeVidal = optVidal.get();
                    break;
                }
            }
        }
    }

    public void createDukeVidal() {
        if (dukeVidal == null)
            dukeVidal = new Leader("Duke Vidal", 6, "Ecaz", null, false);
    }

    public Leader getDukeVidal() {
        // Conditional creation can be removed after games 83, 86, and 88 have created Duke Vidal
        // Really should be created only when Ecaz or Moritani are added to the game
        if (dukeVidal == null)
            createDukeVidal();
        return dukeVidal;
    }

    public void assignDukeVidalToAFaction(String factionName) {
        releaseDukeVidal(false);
        Faction faction = getFaction(factionName);
        faction.addLeader(dukeVidal);
        faction.getChat().publish("Duke Vidal has come to fight for you!");
        turnSummary.publish("Duke Vidal now works for " + faction.getEmoji());
    }

    public void releaseDukeVidal(boolean justRevivedByEcaz) {
        Faction faction = factions.stream().filter(f -> f.getLeader("Duke Vidal").isPresent()).findFirst().orElse(null);
        if (faction != null) {
            dukeVidal = faction.removeLeader("Duke Vidal");
            turnSummary.publish("Duke Vidal is no longer in service to " + faction.getEmoji() + (justRevivedByEcaz ? " - what a rotten scoundrel!" : ""));
        }
    }

    public void advanceTurn() {
        turn++;
        phase = 1;
        phaseForTracker = 1;
        subPhase = 1;
        bribesThisTurn = null;
        setUpdated(UpdateType.MAP);
    }

    public void advancePhase() {
        phaseForTracker = phase;
        phase++;
        subPhase = 1;
        if (turn >= 1 && phase > 1)
            this.getFactions().forEach(Faction::performEndOfPhaseActions);
        if (turn >= 1 && phase > 10) {
            advanceTurn();
        }
    }

    public void advanceSubPhase() {
        phaseForTracker = phase;
        subPhase++;
    }

    public void advanceStorm(int movement) {
        setStorm(getStorm() + movement);
    }

    public void destroyShieldWall() throws InvalidGameStateException {
        Faction factionWithAtomics = getFirstFactionWithAtomics();
        if (factionWithAtomics == null)
            throw new InvalidGameStateException("No faction holds Family Atomics.");
        if (!factionWithAtomics.isNearShieldWall())
            throw new InvalidGameStateException(factionWithAtomics.getEmoji() + " is not in position to use Family Atomics.");

        shieldWallDestroyed = true;
        territories.get("Carthag").setRock(false);
        territories.get("Imperial Basin (Center Sector)").setRock(false);
        territories.get("Imperial Basin (East Sector)").setRock(false);
        territories.get("Imperial Basin (West Sector)").setRock(false);
        territories.get("Arrakeen").setRock(false);

        if (factionWithAtomics.hasAtomicsToken()) {
            factionWithAtomics.setAtomicsToken(false);
            turnSummary.publish("The Shield Wall has been destroyed!");
        } else {
            factionWithAtomics.removeTreacheryCardWithoutDiscard("Family Atomics");
            turnSummary.publish(factionWithAtomics.getEmoji() + " plays Family Atomics.");
            turnSummary.publish("The Shield Wall has been destroyed!\nFamily Atomics has been removed from the game.");
        }

        String message = getTerritory("Shield Wall (North Sector)").shieldWallRemoveTroops(this) +
                getTerritory("Shield Wall (South Sector)").shieldWallRemoveTroops(this);
        turnSummary.publish(message);
        setUpdated(UpdateType.MAP);
    }

    public boolean isShieldWallDestroyed() {
        return shieldWallDestroyed;
    }

    public int getStormMovement() {
        return stormMovement;
    }

    public void setStormMovement(int stormMovement) {
        this.stormMovement = stormMovement;
    }

    public void placeStorm(int sector) {
        storm = sector;
        turnSummary.publish("The storm has been placed over sector " + storm);
        setUpdated(UpdateType.MAP);
        setUpdated(UpdateType.MAP_ALSO_IN_TURN_SUMMARY);
    }

    public boolean hasStrongholdSkills() {
        return hasVariant(Variant.STRONGHOLD_CARDS) || hasGameOption(GameOption.STRONGHOLD_SKILLS);
    }

    public boolean hasTechTokens() {
        return hasGameOption(GameOption.TECH_TOKENS) || hasVariant(Variant.TECH_TOKENS);
    }

    public boolean hasDiscoveryTokens() {
        return hasGameOption(GameOption.DISCOVERY_TOKENS) || ruleset == Ruleset.KISS || hasVariant(Variant.DISCOVERY);
    }

    public boolean hasHomeworlds() {
        return hasGameOption(GameOption.HOMEWORLDS) || hasVariant(Variant.HOMEWORLDS);
    }

    public boolean hasLeaderSkills() {
        return hasGameOption(GameOption.LEADER_SKILLS) || hasVariant(Variant.LEADER_SKILLS);
    }

    public boolean hasCheapHeroTraitor() {
        return hasGameOption(GameOption.CHEAP_HERO_TRAITOR) || hasVariant(Variant.CHEAP_HERO_TRAITOR);
    }

    public boolean hasSandtrout() {
        return hasGameOption(GameOption.SANDTROUT) || hasVariant(Variant.SANDTROUT);
    }

    public boolean hasDuel() {
        return hasVariant(Variant.DUEL);
    }

    public boolean hasSpiceHarvest() {
        return hasVariant(Variant.SPICE_HARVEST);
    }

    public boolean drawTreacheryCard(String factionName, boolean publishToLedger, boolean publishToTurnSummary) {
        boolean deckReplenished = false;
        if (treacheryDeck.isEmpty()) {
            deckReplenished = true;
            treacheryDeck.addAll(treacheryDiscard);
            treacheryDiscard.clear();
        }
        Faction faction = getFaction(factionName);
        faction.addTreacheryCard(treacheryDeck.pollLast());
        if (publishToLedger)
            faction.getLedger().publish(faction.getTreacheryHand().getLast().name() + " drawn from deck.");
        if (publishToTurnSummary)
            turnSummary.publish(faction.getEmoji() + " draws a card from the " + Emojis.TREACHERY + " deck.");
        return deckReplenished;
    }

    public void drawTraitorCard(String factionName) {
        Faction faction = getFaction(factionName);
        TraitorCard traitor = getTraitorDeck().pollLast();
        assert traitor != null;

        faction.addTraitorCard(traitor);
        faction.getLedger().publish(traitor.getEmojiNameAndStrengthString() + " drawn from traitor deck.");
        turnSummary.publish(faction.getEmoji() + " draws a card from the traitor deck." );
    }

    public void drawCard(String deckName, String faction) {
        switch (deckName) {
            case "traitor deck" -> getFaction(faction).addTraitorCard(getTraitorDeck().pollLast());
            case "leader skills deck" -> getFaction(faction).getLeaderSkillsHand().add(getLeaderSkillDeck().pollLast());
        }
    }

    public void removeTreacheryCard(String cardName) {
        TreacheryCard cardToRemove = treacheryDeck.stream().filter(c -> c.name().equals(cardName)).findFirst().orElseThrow();
        treacheryDeck.remove(cardToRemove);
        turnSummary.publish(cardName + " was permanently removed from the " + Emojis.TREACHERY + " deck.");
        setUpdated(UpdateType.MISC_FRONT_OF_SHIELD);
    }

    public void transferTreacheryCardFromDiscard(Faction receiver, String cardName) throws InvalidGameStateException {
        TreacheryCard card = treacheryDiscard.stream()
                .filter(c -> c.name().equalsIgnoreCase(cardName))
                .findFirst()
                .orElseThrow(() -> new InvalidGameStateException("Card not found in discard pile."));
        receiver.addTreacheryCard(card);
        treacheryDiscard.remove(card);
        receiver.getLedger().publish("Received " + cardName + " from discard.");
    }

    public void moritaniAllyRetainDiscard(Faction ally, String cardName) throws InvalidGameStateException {
        if (cardName.equals("None")) {
            ally.getChat().reply("You will not retain any discarded " + Emojis.TREACHERY + " as " + Emojis.MORITANI + " ally.");
            turnSummary.publish(ally.getEmoji() + " does not retain any discarded " + Emojis.TREACHERY + " as " + Emojis.MORITANI + " ally.");
        } else {
            ally.getChat().reply("You retained " + cardName + " as " + Emojis.MORITANI + " ally.");
            transferTreacheryCardFromDiscard(ally, cardName);
            turnSummary.publish(ally.getEmoji() + " retains " + cardName + " as " + Emojis.MORITANI + " ally.");
        }
    }

    public void shuffleTreacheryDeck() {
        Collections.shuffle(getTreacheryDeck());
    }

    public void shuffleTraitorDeck() {
        Collections.shuffle(getTraitorDeck());
    }

    public HashMap<String, List<String>> getAdjacencyList() {
        return adjacencyList;
    }

    protected Deque<String> getTurnOrder() {
        return turnOrder;
    }

    public LinkedList<NexusCard> getNexusDeck() {
        return nexusDeck;
    }

    public LinkedList<NexusCard> getNexusDiscard() {
        return nexusDiscard;
    }

    public void discardNexusCard(Faction faction) {
        NexusCard nexusCard = faction.getNexusCard();
        turnSummary.publish(faction.getEmoji() + " has discarded the " + Emojis.getFactionEmoji(nexusCard.name()) + " Nexus Card.");
        nexusDiscard.add(nexusCard);
        faction.setNexusCard(null);
        faction.setUpdated(UpdateType.MISC_BACK_OF_SHIELD);
    }

    public HashMap<String, String> getHomeworlds() {
        return homeworlds;
    }

    public HashMap<String, String> getIdualiLocations() {
        return idualiLocations;
    }

    public HashMap<Integer, List<String>> getQuotes() throws IOException {
        if (quotes == null) {
            this.quotes = new HashMap<>();
            CSVParser csvParser = getCSVFile("quotes.csv");
            for (CSVRecord csvRecord : csvParser) {
                quotes.computeIfAbsent(Integer.valueOf(csvRecord.get(0)), _ -> new LinkedList<>());
                quotes.get(Integer.valueOf(csvRecord.get(0))).add(csvRecord.get(1));
            }
        }
        return quotes;
    }

    public void transferCard(Faction giver, Faction receiver, TreacheryCard card) {
        receiver.addTreacheryCard(giver.removeTreacheryCardWithoutDiscard(card));
        receiver.getLedger().publish("Received " + card.name() + " from " + giver.getEmoji());
        giver.getLedger().publish("Sent " + card.name() + " to " + receiver.getEmoji());
    }

    public void transferCard(String giverName, String receiverName, String cardName) {
        Faction giver = getFaction(giverName);
        Faction receiver = getFaction(receiverName);
        transferCard(giver, receiver, giver.getTreacheryCard(cardName));
    }

    public DuneTopic getTurnSummary() {
        return turnSummary;
    }

    public void setTurnSummary(DuneTopic turnSummary) {
        this.turnSummary = turnSummary;
    }

    public DuneTopic getWhispers() {
        return whispers;
    }

    public void setWhispers(DuneTopic whispers) {
        this.whispers = whispers;
    }

    public boolean isWhispersTagged() {
        return whispersTagged;
    }

    // This can be eliminated after games 42, 63, 65, 66, and 67 have finished
    public void setWhispersTagged(boolean whispersTagged) {
        this.whispersTagged = whispersTagged;
    }

    public DuneTopic getGameActions() {
        return gameActions;
    }

    public void setGameActions(DuneTopic gameActions) {
        this.gameActions = gameActions;
    }

    public DuneTopic getModInfo() {
        return modInfo;
    }

    public void setModInfo(DuneTopic modInfo) {
        this.modInfo = modInfo;
    }

    public DuneTopic getModLedger() {
        return modLedger;
    }

    public void setModLedger(DuneTopic modLedger) {
        this.modLedger = modLedger;
    }

    public DuneTopic getBiddingPhase() {
        return biddingPhase;
    }

    public void setBiddingPhase(DuneTopic biddingPhase) {
        this.biddingPhase = biddingPhase;
    }

    public DuneTopic getBribes() {
        return bribes;
    }

    public void setBribes(DuneTopic bribes) {
        this.bribes = bribes;
    }

    public List<Faction> getFactionsWithTreacheryCard(String cardName) {
        return factions.stream().filter(f -> f.hasTreacheryCard(cardName))
                .collect(Collectors.toList());
    }

    public Faction getFirstFactionWithTreacheryCard(String cardName) {
        Faction faction = null;
        List<Faction> factions = getFactionsWithTreacheryCard(cardName);
        if (!factions.isEmpty())
            faction = factions.getFirst();
        return faction;
    }

    public Faction getFirstFactionWithAtomics() {
        return factions.stream()
            .filter(f -> f.hasAtomicsToken() || f.hasTreacheryCard("Family Atomics"))
            .findFirst()
            .orElse(null);
    }

    public List<Faction> getFactionsInStormOrder() {
        if (factions.isEmpty()) return new ArrayList<>();
        int passedSigils = 0;
        for (int i = 0; i < playerCount; i++) {
            if (getSigilSector(i + 1) <= storm)
                passedSigils++;
        }
        int firstFactionIndex = passedSigils % factions.size();
        List<Faction> stormOrderFactions = new ArrayList<>();
        stormOrderFactions.addAll(factions.subList(firstFactionIndex, factions.size()));
        stormOrderFactions.addAll(factions.subList(0, firstFactionIndex));
        return stormOrderFactions;
    }

    public void setInitialStorm(int stormDialOne, int stormDialTwo) {
        advanceStorm(stormDialOne + stormDialTwo);
        dial1 = stormDialOne;
        dial2 = stormDialTwo;
        publishInitialStormMessage();
        if (hasTechTokens() && !spiceHarvestApplied) {
            List<TechToken> techTokens = new LinkedList<>();
            Map<String, TechToken> defaultAssignments = Map.of(
                    "BT", new TechToken(TechToken.AXLOTL_TANKS),
                    "Ix", new TechToken(TechToken.HEIGHLINERS),
                    "Fremen", new TechToken(TechToken.SPICE_PRODUCTION)
            );
            defaultAssignments.forEach((k, v) -> {
                try {
                    getFaction(k).getTechTokens().add(v);
                } catch (IllegalArgumentException e) {
                    techTokens.add(v);
                }
            });
            Collections.shuffle(techTokens);
            for (TechToken techToken : techTokens) {
                getFactionsInStormOrder().stream()
                        .filter(f -> f.getTechTokens().isEmpty()).findFirst()
                        .ifPresent(faction -> faction.getTechTokens().add(techToken));
            }
        }
        setUpdated(UpdateType.MAP);
        setUpdated(UpdateType.MAP_ALSO_IN_TURN_SUMMARY);
    }

    public void publishInitialStormMessage() {
        String message = "The storm has been initialized to sector " + storm;
        if (dial1 != null && dial2 != null)
            message += ": " + factions.getLast().getEmoji() + " " + dial1 + " + " + factions.getFirst().getEmoji() + " " + dial2 + ".";
        turnSummary.publish(message);
    }

    public boolean ixCanMoveHMS() {
        Territory hms = territories.get("Hidden Mobile Stronghold");
        if (hms != null) {
            int cyborgsInHMS = hms.getForceStrength("Ix*");
            int suboidsInHMS = hms.getForceStrength("Ix");
            return (cyborgsInHMS + suboidsInHMS > 0);
        }
        return false;
    }

    public SpiceHarvest getSpiceHarvest() {
        return spiceHarvest;
    }

    public void startSpiceHarvest() {
        if (spiceHarvest == null)
            spiceHarvest = new SpiceHarvest(this);
        spiceHarvest.nextStep(this);
    }

    public List<SpiceCard> spiceHarvestDiscoveryCards() {
        if (!hasDiscoveryTokens())
            return List.of();

        if (spiceDeck.stream().anyMatch(c -> c.discoveryToken() != null))
            return spiceDeck.stream().filter(c -> c.discoveryToken() != null).toList();

        List<SpiceCard> discoveryCards = new ArrayList<>();
        try (CSVParser parser = getCSVFile("DiscoverySpiceCards.csv")) {
            for (CSVRecord row : parser)
                discoveryCards.add(new SpiceCard(row.get(0), Integer.parseInt(row.get(1)), Integer.parseInt(row.get(2)), row.get(3), row.get(4)));
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot load Spice Harvest discovery locations.", exception);
        }
        return discoveryCards;
    }

    public boolean advanceSpiceHarvest() throws InvalidGameStateException {
        if (spiceHarvestApplied)
            return true;
        if (spiceHarvest == null)
            startSpiceHarvest();
        else
            spiceHarvest.nextStep(this);

        if (!spiceHarvest.isPhaseComplete())
            return false;

        SpiceHarvest.Opening opening = spiceHarvest.getOpening();
        Set<String> sites = new HashSet<>();
        if (hasDiscoveryTokens()) {
            for (SpiceHarvest.Discovery discovery : opening.discoveries()) {
                getTerritory(discovery.location());
                if (discovery.token() != null)
                    sites.add(discovery.token());
            }
        }
        Map<String,Integer> regular = new HashMap<>();
        Map<String,Integer> starred = new HashMap<>(opening.starredTanks());
        opening.tanks().forEach((name, count) -> regular.put(name, count - starred.getOrDefault(name, 0)));
        for (SpiceHarvest.Placement placement : opening.placements()) {
            String name = spiceHarvest.boardLocation(placement.location());
            if (!sites.contains(name))
                getTerritory(name);
            regular.merge(placement.faction(), placement.regular(), Integer::sum);
            starred.merge(placement.faction(), placement.starred(), Integer::sum);
        }
        for (Faction faction : factions) {
            String name = faction.getName();
            int special = starred.getOrDefault(name, 0);
            if (regular.getOrDefault(name, 0) > faction.getReservesStrength() || (special > 0 && special > faction.getSpecialReservesStrength()))
                throw new InvalidGameStateException("Insufficient reserves for " + name + "'s Spice Harvest placement.");
        }

        if (hasDiscoveryTokens()) {
            for (SpiceHarvest.Discovery discovery : opening.discoveries()) {
                Territory host = getTerritory(discovery.location());
                List<String> pool = discovery.kind().equals("Hiereg") ? hieregTokens : smugglerTokens;
                String token = discovery.token();
                if (token == null) {
                    host.setDiscoveryToken(pool.removeFirst());
                    host.setDiscovered(false);
                } else {
                    pool.remove(token);
                    host.setDiscoveryToken(token);
                    Territory site = territories.addDiscoveryToken(token, token.equals("Jacurutu Sietch"));
                    putTerritoryInAnotherTerritory(site, host);
                    host.setDiscovered(true);
                    site.setJustDiscovered(false);
                }
            }
        }
        for (Faction faction : factions) {
            String name = faction.getName();
            int troops = regular.getOrDefault(name, 0);
            int special = starred.getOrDefault(name, 0);
            if (troops > 0)
                faction.removeReserves(troops);
            if (special > 0)
                faction.removeSpecialReserves(special);
            int specialLost = opening.starredTanks().getOrDefault(name, 0);
            int regularLost = opening.tanks().getOrDefault(name, 0) - specialLost;
            if (regularLost > 0)
                getTleilaxuTanks().addForces(name, regularLost);
            if (specialLost > 0)
                getTleilaxuTanks().addForces(name + "*", specialLost);
        }
        for (SpiceHarvest.Placement placement : opening.placements()) {
            Territory site = getTerritory(spiceHarvest.boardLocation(placement.location()));
            if (placement.regular() > 0)
                site.addForces(placement.faction(), placement.regular());
            if (placement.starred() > 0)
                site.addForces(placement.faction() + "*", placement.starred());
        }
        if (hasTechTokens())
            opening.techOwners().forEach((token, name) -> getFaction(name).getTechTokens().add(new TechToken(token)));
        if (opening.ecazAlly() != null) {
            getFaction("Ecaz").setAlly(opening.ecazAlly());
            getFaction(opening.ecazAlly()).setAlly("Ecaz");
        }

        spiceHarvestApplied = true;
        setUpdated(UpdateType.MAP);
        setUpdated(UpdateType.MISC_FRONT_OF_SHIELD);
        return true;
    }

    public void startStormPhase() {
        turnSummary.publish("**Turn " + turn + " Storm Phase**");
        phaseForWhispers = "Turn " + turn + " Storm Phase\n";
        territories.flipAdvisorsIfAlone(this);

        for (Territory newDiscovery : territories.values().stream().filter(Territory::isJustDiscovered).toList()) {
            for (String aggregateTerritoryName : territories.getDistinctAggregateTerritoryNames()) {
                List<List<Territory>> aggregateTerritoryList = territories.getAggregateTerritoryList(aggregateTerritoryName, storm, true);
                List<Territory> aggTerritoryWithDiscovery = null;
                for (List<Territory> aggTerritory : aggregateTerritoryList) {
                    for (Territory t : aggTerritory) {
                        String d = t.getDiscoveryToken();
                        if (d != null && d.equals(newDiscovery.getTerritoryName())) {
                            aggTerritoryWithDiscovery = aggTerritory;
                            break;
                        }
                    }
                }
                if (aggTerritoryWithDiscovery != null)
                    for (Territory t : aggTerritoryWithDiscovery)
                        for (Faction f : t.getActiveFactions(this)) {
                            turnSummary.publish(f.getEmoji() + " may move into " + newDiscovery.getTerritoryName() + " from " + t.getTerritoryName() + ".");
                            f.getMovement().setMovingFrom(t.getTerritoryName());
                            List<DuneChoice> choices = new ArrayList<>();
                            choices.add(new DuneChoice("move-sector-enter-discovery-token-" + newDiscovery.getTerritoryName(), "Yes"));
                            choices.add(new DuneChoice("danger", "pass-movement-enter-discovery-token", "No"));
                            f.getChat().publish("Would you like to move into " + newDiscovery.getTerritoryName() + " from " + t.getTerritoryName() + "? " + f.getPlayer(), choices);
                        }
            }
            newDiscovery.setJustDiscovered(false);
        }

        Faction factionWithAtomics = getFirstFactionWithAtomics();
        if (factionWithAtomics != null && factionWithAtomics.isNearShieldWall())
            factionWithAtomics.getChat().publish(factionWithAtomics.getPlayer() + " will you play Family Atomics?");

        Faction factionWithWeatherControl = getFirstFactionWithTreacheryCard("Weather Control");
        if (factionWithWeatherControl != null && turn != 1)
            factionWithWeatherControl.getChat().publish(factionWithWeatherControl.getPlayer() + " will you play Weather Control?");

        boolean atomicsEligible = factions.stream().anyMatch(Faction::isNearShieldWall);
        if (atomicsEligible && factionWithAtomics == null) {
            boolean atomicsInDeck = treacheryDeck.stream().anyMatch(c -> c.name().equals("Family Atomics"));
            boolean atomicsInDiscard = treacheryDiscard.stream().anyMatch(c -> c.name().equals("Family Atomics"));
            if (!atomicsInDeck && !atomicsInDiscard) atomicsEligible = false;
        }
        if (turn != 1) {
            turnSummary.publish(
                    MessageFormat.format(
                            "The storm would move {0} sectors this turn. Weather Control {1}may be played at this time.",
                            stormMovement, (atomicsEligible ? "and Family Atomics " : ""))
            );
            if (atomicsEligible && storm >= 5 && storm <= 9) {
                turnSummary.publish("(Check if storm position prevents use of Family Atomics.)");
            }
        }

        if (territories.get("Ecological Testing Station") != null && getTerritory("Ecological Testing Station").countActiveFactions() == 1) {
            Faction faction = getTerritory("Ecological Testing Station").getActiveFactions(this).getFirst();
            faction.getChat().publish("What have the ecologists at the testing station discovered about the storm movement? " + faction.getPlayer(),
                    List.of(new DuneChoice("storm-1", "-1"), new DuneChoice("secondary", "storm0", "0"), new DuneChoice("storm1", "+1")));
        }
    }

    public void endStormPhase() throws IOException {
        if (turn == 1) {
            publishInitialStormMessage();
            dial1 = null;
            dial2 = null;
        } else {
            turnSummary.publish("The storm moves " + stormMovement + " sectors this turn.");
            territories.moveStorm(this);
        }
        turnSummary.showMap(this);
        stormMovement = List.of(Ruleset.CLASSIC_PLUS, Ruleset.KISS).contains(ruleset) ? new Random().nextInt(5) + 2 : new Random().nextInt(6) + 1;
        FremenFaction fremen = getFremenFactionOrNull();
        if (fremen != null)
            fremen.getChat().publish("The storm will move " + stormMovement + " sectors on turn " + (turn + 1) + ".");
    }

    public SpiceBlowAndNexus startSpiceBlowPhase() throws InvalidGameStateException, IOException {
        if (spiceBlowAndNexus != null)
            throw new InvalidGameStateException("Spice Blow and Nexus Phase is already in progress.");
        spiceBlowAndNexus = new SpiceBlowAndNexus(this);
        spiceBlowAndNexus.nextStep(this);
        return spiceBlowAndNexus;
    }

    public SpiceBlowAndNexus getSpiceBlowAndNexus() {
        return spiceBlowAndNexus;
    }

    /**
     * Draws spice blows, announces Nexus, gives Fremen buttons for riding worms
     *
     * @return true if the Spice Blow and NexusPhase has ended
     */
    public boolean spiceBlowPhaseNextStep() throws InvalidGameStateException, IOException {
        if (spiceBlowAndNexus == null)
            throw new InvalidGameStateException("Spice Blow and Nexus Phase has not started.");
        FremenFaction fremen = getFremenFactionOrNull();
        if (fremen != null && fremen.getWormsToPlace() > 0)
            throw new InvalidGameStateException("Fremen must place " + fremen.getWormsToPlace() + " worms before the game can advance.");
        if (fremen != null && fremen.isWormRideActive())
            throw new InvalidGameStateException("Fremen must decide whether to ride the worm before the game can advance.");
        if (spiceBlowAndNexus.isHarvesterActive())
            throw new InvalidGameStateException(getFirstFactionWithTreacheryCard("Harvester").getName() + " must decide if they will play Harvester before the game can advance.");
        if (spiceBlowAndNexus.isThumperActive())
            throw new InvalidGameStateException(getFirstFactionWithTreacheryCard("Thumper").getName() + " must decide if they will play Thumper before the game can advance.");
        if (spiceBlowAndNexus.isMiningLaserActive())
            throw new InvalidGameStateException(getFirstFactionWithTreacheryCard("Mining Laser").getName() + " must decide if they will play Mining Laser before the game can advance.");
        if (spiceBlowAndNexus.isSpiceHeistActive())
            throw new InvalidGameStateException(getFirstFactionWithTreacheryCard("Spice Heist").getName() + " must decide if they will play Spice Heist before the game can advance.");
        if (spiceBlowAndNexus.isLittleMakerActive())
            throw new InvalidGameStateException(getFactionsInStormOrder().getLast().getName() + " must must decide where to place Little Maker spice before the game can advance.");

       if (spiceBlowAndNexus.nextStep(this))
            spiceBlowAndNexus = null;
        return spiceBlowAndNexus == null;
    }

    public void removeHieregToken(String tokenName) {
        hieregTokens.removeIf(token -> token.equals(tokenName));
    }

    public Pair<SpiceCard, Integer> drawSpiceBlow(String spiceBlowDeckName) {
        return drawSpiceBlow(spiceBlowDeckName, false);
    }

    public Pair<SpiceCard, Integer> drawSpiceBlow(String spiceBlowDeckName, boolean afterThumper) {
        LinkedList<SpiceCard> discard = spiceBlowDeckName.equalsIgnoreCase("A") ?
                spiceDiscardA : spiceDiscardB;
        SpiceCard lastCard = null;
        if (!discard.isEmpty())
            lastCard = discard.getLast();
        if (lastCard == null && spiceBlowDeckName.equals("A")) {
            lastCard = discardATopBeforeReshuffle;
            discardATopBeforeReshuffle = null;
        }
        LinkedList<SpiceCard> wormsToReshuffle = new LinkedList<>();

        StringBuilder message = new StringBuilder();

        SpiceCard drawn;

        message.append("**Spice Deck ").append(spiceBlowDeckName).append("**\n");

        boolean shaiHuludSpotted = false;
        boolean nexus = false;
        boolean greatMaker = false;
        int spiceMultiplier = 1;

        do {
            if (spiceDeck.isEmpty()) {
                discardATopBeforeReshuffle = spiceDiscardA.getLast();
                spiceDeck.addAll(spiceDiscardA);
                spiceDeck.addAll(spiceDiscardB);
                Collections.shuffle(spiceDeck);
                spiceDiscardA.clear();
                spiceDiscardB.clear();
                message.append("The Spice Deck is empty, and will be recreated from the Discard piles.\n");
            }

            String spotted = "spotted";
            if (afterThumper) {
                drawn = new SpiceCard("Shai-Hulud", 0, 0, null, null);
                spotted = "summoned";
            } else
                drawn = spiceDeck.pop();
            boolean saveWormForReshuffle = false;
            boolean cardIsGreatMaker = drawn.name().equalsIgnoreCase("Great Maker");
            if (drawn.name().equalsIgnoreCase("Shai-Hulud") || cardIsGreatMaker) {
                if (turn <= 1) {
                    saveWormForReshuffle = true;
                    message.append(drawn.name())
                            .append(" will be reshuffled back into deck.\n");
                } else if (sandtroutInPlay) {
                    sandtroutInPlay = false;
                    nexus = false;
                    greatMaker = false;
                    spiceMultiplier = 2;
                    message.append(Emojis.WORM).append(" ").append(drawn.name()).append(" has been ").append(spotted).append("! The next Shai-Hulud will cause a Nexus!\n");
                } else if (!shaiHuludSpotted) {
                    spiceMultiplier = 1;
                    shaiHuludSpotted = true;
                    message.append(getTerritory(Objects.requireNonNull(lastCard).name()).shaiHuludAppears(this, drawn.name(), true));
                    nexus = true;
                    if (cardIsGreatMaker)
                        greatMaker = true;
                } else {
                    spiceMultiplier = 1;
                    message.append(Emojis.WORM).append(" ").append(drawn.name()).append(" has been ").append(spotted).append("!");
                    nexus = true;
                    if (cardIsGreatMaker)
                        greatMaker = true;
                    FremenFaction fremen = getFremenFactionOrNull();
                    if (fremen != null) {
                        message.append(" " + Emojis.FREMEN + " may place it in any sand territory.");
                        fremen.addWormToPlace(Objects.requireNonNull(lastCard).name(), drawn.name());
                    }
                    message.append("\n");
                }
            } else if (drawn.name().equalsIgnoreCase("Sandtrout")) {
                message.append("Sandtrout has been spotted, and all alliances have ended!\n");
                factions.forEach(this::removeAlliance);
                sandtroutInPlay = true;
            } else {
                String spiceMessage = drawn.spice() * spiceMultiplier + " " + Emojis.SPICE + " has been spotted in " + drawn.name();
                message.append(spiceMessage);
                message.append(drawn.sector() == storm ? " - blown away by the storm" : "").append("!\n");
                if (greatMaker)
                    gameActions.publish(gameRoleMention + " Please vote whether you want a Nexus. A majority is required to have one.");
                else if (nexus)
                    gameActions.publish(gameRoleMention + " We have a Nexus! Create your alliances, reaffirm, backstab, or go solo here.");
            }
            if (saveWormForReshuffle) {
                wormsToReshuffle.add(drawn);
            } else if (!afterThumper && !drawn.name().equalsIgnoreCase("Sandtrout")) {
                discard.add(drawn);
            }
            afterThumper = false;
        } while (drawn.name().equalsIgnoreCase("Shai-Hulud") ||
                drawn.name().equalsIgnoreCase("Great Maker") ||
                drawn.name().equalsIgnoreCase("Sandtrout"));

        while (!wormsToReshuffle.isEmpty()) {
            spiceDeck.add(wormsToReshuffle.pop());
            if (wormsToReshuffle.isEmpty()) {
                Collections.shuffle(spiceDeck);
            }
        }

        if (drawn.discoveryToken() == null) territories.get(drawn.name()).addSpice(this, drawn.spice() * spiceMultiplier);
        else {
            getTerritory(drawn.name()).setSpice(6 * spiceMultiplier);
            if (getTerritory(drawn.name()).countFactions() > 0) {
                message.append("All forces in the territory were killed in the spice blow!\n");
                List<Force> forcesToRemove = new ArrayList<>(getTerritory(drawn.name()).getForces());
                for (Force force : forcesToRemove) {
                    // Is this removing Advisors and No-Fields?
                    // Test for those and that KH counter does not increase
                    removeForces(drawn.name(), getFaction(force.getFactionName()), force.getStrength(), force.getName().contains("*"), true);
                }
            }
            message.append(drawn.discoveryToken()).append(" has been placed in ").append(drawn.tokenLocation()).append("\n");
            if (drawn.discoveryToken().equals("Hiereg"))
                getTerritory(drawn.tokenLocation()).setDiscoveryToken(hieregTokens.removeFirst());
            else getTerritory(drawn.tokenLocation()).setDiscoveryToken(smugglerTokens.removeFirst());
            getTerritory(drawn.tokenLocation()).setDiscovered(false);
            GuildFaction guild = getGuildFactionOrNull();
            if (guild != null && drawn.discoveryToken().equals("Smuggler"))
                guild.getChat().publish("The Smuggler Token in " + drawn.tokenLocation() + " is " + getTerritory(drawn.tokenLocation()).getDiscoveryToken() + ".");
            FremenFaction fremen = getFremenFactionOrNull();
            if (fremen != null && drawn.discoveryToken().equals("Hiereg"))
                fremen.getChat().publish("The Hiereg Token in " + drawn.tokenLocation() + " is " + getTerritory(drawn.tokenLocation()).getDiscoveryToken() + ".");
            IdualiFaction iduali = getIdualiFactionOrNull();
            if (iduali != null && drawn.discoveryToken().equals("Hiereg"))
                iduali.getChat().publish("The Hiereg Token in " + drawn.tokenLocation() + " is " + getTerritory(drawn.tokenLocation()).getDiscoveryToken() + ".");
        }
        if (storm == drawn.sector()) getTerritory(drawn.name()).setSpice(0);

        turnSummary.publish(message.toString());
        setUpdated(UpdateType.MAP);
        return ImmutablePair.of(drawn, spiceMultiplier);
    }

    public void setLittleMakerPlacement(String littleMakerPlacement) {
        this.littleMakerPlacement = littleMakerPlacement;
    }

    public Pair<DoubleSpiceCard, Integer> drawDoubleSpiceBlow(boolean afterThumper) {
        DoubleSpiceCard lastCard = null;
        if (!doubleSpiceDiscard.isEmpty())
            lastCard = doubleSpiceDiscard.getLast();
        LinkedList<DoubleSpiceCard> wormsToReshuffle = new LinkedList<>();
        StringBuilder message = new StringBuilder();
        DoubleSpiceCard drawn;
        message.append("**Double Spice Deck**\n");

        boolean shaiHuludSpotted = false;
        boolean nexus = false;
        boolean greatMaker = false;
        boolean littleMaker;
        int spiceMultiplier = 1;

        do {
            String spotted = "spotted";
            if (afterThumper) {
                drawn = new DoubleSpiceCard("Shai-Hulud", 0, 0, null, 0, 0);
                spotted = "summoned";
            } else
                drawn = doubleSpiceDeck.pop();
            boolean saveWormForReshuffle = false;
            boolean cardIsGreatMaker = drawn.firstTerritoryName().equalsIgnoreCase("Great Maker");
            littleMaker = drawn.firstTerritoryName().equalsIgnoreCase("Little Maker");
            if (drawn.firstTerritoryName().equalsIgnoreCase("Shai-Hulud") || cardIsGreatMaker) {
                if (turn <= 1) {
                    saveWormForReshuffle = true;
                    message.append(drawn.firstTerritoryName())
                            .append(" will be reshuffled back into deck.\n");
                } else if (!shaiHuludSpotted) {
                    shaiHuludSpotted = true;
                    String firstTerritoryName = Objects.requireNonNull(lastCard).firstTerritoryName();
                    if ("Little Maker".equals(firstTerritoryName))
                        firstTerritoryName = littleMakerPlacement;
                    message.append(getTerritory(firstTerritoryName).shaiHuludAppears(this, drawn.firstTerritoryName(), true));
                    if (!"Little Maker".equals(firstTerritoryName))
                        message.append(getTerritory(Objects.requireNonNull(lastCard).secondTerritoryName()).shaiHuludAppears(this, drawn.firstTerritoryName(), true));
                    nexus = true;
                    if (cardIsGreatMaker)
                        greatMaker = true;
                } else {
                    message.append(Emojis.WORM).append(" ").append(drawn.firstTerritoryName()).append(" has been ").append(spotted).append("!");
                    nexus = true;
                    if (cardIsGreatMaker)
                        greatMaker = true;
                    FremenFaction fremen = getFremenFactionOrNull();
                    if (fremen != null) {
                        message.append(" " + Emojis.FREMEN + " may place it in any sand territory.");
                        fremen.addWormToPlace(Objects.requireNonNull(lastCard).firstTerritoryName(), drawn.firstTerritoryName());
                    }
                    message.append("\n");
                }
            } else {
                if (littleMaker) {
                    Faction lastFaction = getFactionsInStormOrder().getLast();
                    nexus = turn > 1;
                    String littleMakerMessage = "Little Maker has been spotted! " + lastFaction.getEmoji() + " must choose a Spice Blow Territory for a 10 " + Emojis.SPICE + " blow to appear.";
                    message.append(littleMakerMessage);
                    spiceBlowAndNexus.presentLittleMakerChoices(lastFaction);
                }
                else {
                    String spiceMultiplierMessage = drawn.firstSpice() * spiceMultiplier + " " + Emojis.SPICE + " has been spotted in " + drawn.firstTerritoryName();
                    message.append(spiceMultiplierMessage);
                    message.append(drawn.firstSector() == storm ? " - blown away by the storm" : "").append("!\n");
                    spiceMultiplierMessage = drawn.secondSpice() * spiceMultiplier + " " + Emojis.SPICE + " has been spotted in " + drawn.secondTerritoryName();
                    message.append(spiceMultiplierMessage);
                    message.append(drawn.secondSector() == storm ? " - blown away by the storm" : "").append("!\n");
                }

                if (greatMaker)
                    gameActions.publish(gameRoleMention + " Please vote whether you want a Nexus. A majority is required to have one.");
                else if (nexus)
                    gameActions.publish(gameRoleMention + " We have a Nexus! Create your alliances, reaffirm, backstab, or go solo here.");
            }

            if (saveWormForReshuffle)
                wormsToReshuffle.add(drawn);
            else if (!afterThumper)
                doubleSpiceDiscard.add(drawn);
            afterThumper = false;
        } while (drawn.firstTerritoryName().equalsIgnoreCase("Shai-Hulud") || drawn.firstTerritoryName().equalsIgnoreCase("Great Maker"));

        while (!wormsToReshuffle.isEmpty()) {
            doubleSpiceDeck.add(wormsToReshuffle.pop());
            if (wormsToReshuffle.isEmpty()) {
                Collections.shuffle(doubleSpiceDeck);
            }
        }

        if (storm != drawn.firstSector() && !littleMaker)
            getTerritory(drawn.firstTerritoryName()).addSpice(this, drawn.firstSpice() * spiceMultiplier);
        if (storm != drawn.secondSector() && !littleMaker)
            getTerritory(drawn.secondTerritoryName()).addSpice(this, drawn.secondSpice() * spiceMultiplier);

        turnSummary.publish(message.toString());
        setUpdated(UpdateType.MAP);
        return ImmutablePair.of(drawn, spiceMultiplier);
    }

    public void placeShaiHulud(String territoryName, String wormName, boolean firstWorm, boolean leftWhereItAppeared) {
        String message = wormName;
        message += leftWhereItAppeared ? " remains in " : " has been placed in ";
        message += territoryName + ".\n";
        message += getTerritory(territoryName).shaiHuludAppears(this, wormName, firstWorm);
        turnSummary.publish(message);
    }

    public void startShipmentPhase() {
        if (hasGameOption(GameOption.TECH_TOKENS)) TechToken.collectSpice(this, TechToken.AXLOTL_TANKS);

        turnSummary.publish("**Turn " + turn + " Shipment and Movement Phase**");
        setPhaseForWhispers("Turn " + turn + " Shipment and Movement Phase\n");
        for (Faction faction : factions) {
            faction.getShipment().clear();
            faction.getMovement().clear();
            faction.getShipment().setShipped(false);
        }
        turnOrder.clear();
        turnOrder.addAll(getFactionsInStormOrder().stream().map(Faction::getName).toList());
        boolean hasGuild = hasGuildFaction();
        if (hasGuild) {
            turnOrder.remove("Guild");
            turnOrder.addFirst("AskGuild");
        }
        List<Faction> factions = getFactionsWithTreacheryCard("Juice of Sapho");
        Faction saphoFaction = null;
        if (!factions.isEmpty()) {
            saphoFaction = factions.getFirst();
            saphoFaction.getShipment().setMayPlaySapho(true);
        }
        if (saphoFaction != null &&
                (!turnOrder.getFirst().equals(factions.getFirst().getName()) || hasGuild)) {
            String message = "Will you play Juice of Sapho to ship and move first? " + saphoFaction.getPlayer();
            if (!turnOrder.getLast().equals(saphoFaction.getName()))
                message += "\nIf not, you will have the option to play it to go last on your turn.";
            else if (hasGuild)
                message += "\nIf not, you will have the option to play it to go last if " + Emojis.GUILD + " defers to you.";
            List<DuneChoice> choices = List.of(
                    new DuneChoice("juice-of-sapho-first", "Yes, go first"),
                    new DuneChoice("secondary", "juice-of-sapho-don't-play", "No"));
            saphoFaction.getChat().publish(message, choices);
        } else if (hasGuild) {
            promptGuildShippingDecision();
        } else
            promptNextFactionToShip();

        AtreidesFaction atreides = getAtreidesFactionOrNull();
        if (atreides != null)
            atreides.giveSpiceDeckPrescience();
        BGFaction bgFaction = getBGFactionOrNull();
        if (bgFaction != null) {
            String bgPlayer = bgFaction.getPlayer();
            territories.flipAdvisorsIfAlone(this);
            for (Territory territory : territories.values()) {
                if (territory.getTerritoryName().equals("Polar Sink")) continue;
                if (territory.getForceStrength("Advisor") > 0) {
                    String bgAllyName = bgFaction.getAlly();
                    if (!bgAllyName.isEmpty()) {
                        Faction bgAlly = getFaction(bgAllyName);
                        if (territory.getTotalForceCount(bgAlly) > 0 && !bgAllyName.equals("Ecaz"))
                            continue;
                    }
                    if (territory.getSector() == storm) {
                        bgFaction.getChat().publish(territory.getTerritoryName() + " is under the storm. Ask the mod to flip for you if the game allows it. " + bgPlayer);
                        continue;
                    }
                    turnSummary.publish(bgFaction.getEmoji() + " to decide whether to flip their advisors in " + territory.getTerritoryName());
                    List<DuneChoice> choices = List.of(
                            new DuneChoice("bg-flip-" + territory.getTerritoryName(), "Flip"),
                            new DuneChoice("secondary", "bg-dont-flip-" + territory.getTerritoryName(), "Don't flip")
                    );
                    bgFaction.getChat().publish("Will you flip to fighters in " + territory.getTerritoryName() + "? " + bgPlayer, choices);
                }
            }
        }
        setUpdated(UpdateType.MAP_ALSO_IN_TURN_SUMMARY);
    }

    public int numFactionsLeftToMove() {
        int factionsLeftToGo = turnOrder.size();
        if (isGuildNeedsToShip())
            factionsLeftToGo++;
        return factionsLeftToGo;
    }

    public void promptGuildShippingDecision() {
        if (turnOrder.size() == 1) {
            guildTakeTurn();
            return;
        }
        turnOrder.pollFirst();
        String nextToShip = turnOrder.peekFirst();
        turnOrder.addFirst("AskGuild");
        DuneChoice takeTurn = new DuneChoice("guild-take-turn", "Take turn now.");
        DuneChoice defer = new DuneChoice("guild-defer", "Defer to " + nextToShip + ".");
        DuneChoice select = new DuneChoice("guild-select", "Defer to another faction.");
        DuneChoice last = new DuneChoice("guild-wait-last", "Take turn last.");
        if (turnOrder.getLast().equals("juice-of-sapho-last")) {
            last.setDisabled(true);
            defer.setDisabled(turnOrder.size() == 3);
            select.setDisabled(turnOrder.size() == 3);
        } else
            select.setDisabled(turnOrder.size() == 2);
        Faction guild = getGuildFaction();
        guild.getChat().publish("Would you like to ship now or take your turn out of order. " + guild.getPlayer(), List.of(takeTurn, defer, select, last));
    }

    public void promptGuildToSelectFactionToDeferTo() {
        List<String> factionsToShip = new ArrayList<>(turnOrder);
        factionsToShip.removeFirst();
        boolean juiceOfSaphoLast = false;
        if (factionsToShip.getLast().equals("juice-of-sapho-last")) {
            factionsToShip.removeLast();
            juiceOfSaphoLast = true;
        }
        List<DuneChoice> choices = new ArrayList<>(factionsToShip.stream().map(f -> new DuneChoice("primary", "guild-defer-to-" + f, null, getFaction(f).getEmoji(), false)).toList());
        if (juiceOfSaphoLast)
            choices.getLast().setDisabled(true);
        choices.add(new DuneChoice("secondary", "guild-take-turn", "Take turn next."));
        Faction guild = getGuildFaction();
        guild.getChat().reply("Which faction would you like to defer to? " + guild.getPlayer(), choices);
    }

    public void guildDefer() throws InvalidGameStateException {
        turnOrder.pollFirst();
        String factionToDeferTo = turnOrder.pollFirst();
        if (factionToDeferTo == null)
            throw new InvalidGameStateException("There is no faction to defer to.");
        turnOrder.addFirst("AskGuild");
        turnOrder.addFirst(factionToDeferTo);
        turnSummary.publish(Emojis.GUILD + " does not ship at this time.");
        promptNextFactionToShip();
        getGuildFaction().getChat().reply("You will defer to " + Emojis.getFactionEmoji(factionToDeferTo));
    }

    public void guildDeferUntilAfter(String factionToDeferTo) throws InvalidGameStateException {
        turnOrder.pollFirst();
        Deque<String> earlyFactions = new LinkedList<>();
        boolean notFound = true;
        while (notFound && !turnOrder.isEmpty()) {
            String nextFaction = turnOrder.pollFirst();
            earlyFactions.addLast(nextFaction);
            notFound = !nextFaction.equals(factionToDeferTo);
        }
        if (notFound)
            throw new InvalidGameStateException("Faction to defer to not found.");
        turnOrder.addFirst("AskGuild");
        while (!earlyFactions.isEmpty())
            turnOrder.addFirst(earlyFactions.pollLast());
        turnSummary.publish(Emojis.GUILD + " does not ship at this time.");
        promptNextFactionToShip();
        getGuildFaction().getChat().reply("You will defer to " + Emojis.getFactionEmoji(factionToDeferTo));
    }

    public void guildWaitLast() {
        turnOrder.addLast("Guild");
        turnSummary.publish(Emojis.GUILD + " does not ship at this time.");
        turnOrder.pollFirst();
        promptNextFactionToShip();
        getGuildFaction().getChat().reply("You will take your turn last.");
    }

    public void guildTakeTurn() {
        turnOrder.pollFirst();
        turnOrder.addFirst("Guild");
        promptNextFactionToShip();
        getTurnSummary().publish(Emojis.GUILD + " will take their turn next.");
        getGuildFaction().getChat().reply("You will take your turn now.");
    }

    public void juiceOfSaphoDontPlay(Faction faction) throws InvalidGameStateException {
        if (faction.getTreacheryHand().stream().noneMatch(treacheryCard -> treacheryCard.name().equals("Juice of Sapho")))
            throw new InvalidGameStateException("You do not have Juice of Sapho.");
        faction.getShipment().setMayPlaySapho(true);
        if (!turnOrder.isEmpty() && turnOrder.peekFirst().equals("AskGuild"))
            promptGuildShippingDecision();
        else
            promptNextFactionToShip();
    }

    public void playJuiceOfSapho(Faction faction, boolean last) throws InvalidGameStateException {
        if (faction.getTreacheryHand().stream().noneMatch(treacheryCard -> treacheryCard.name().equals("Juice of Sapho")))
            throw new InvalidGameStateException("You do not have Juice of Sapho.");
        faction.getShipment().setMayPlaySapho(false);
        turnOrder.remove(faction.getName());
        if (last) {
            turnOrder.addLast(faction.getName());
            turnOrder.addLast("juice-of-sapho-last");
        } else {
            turnOrder.addFirst(faction.getName());
        }
        faction.discard("Juice of Sapho", "to ship and move " + (last ? "last" : "first") + " this turn");
        if (last && !turnOrder.isEmpty() && turnOrder.peekFirst().equals("AskGuild"))
            promptGuildShippingDecision();
        else
            promptNextFactionToShip();
    }

    public boolean isGuildNeedsToShip() {
        GuildFaction guild = getGuildFactionOrNull();
        return guild != null && !guild.getShipment().hasShipped() && !turnOrder.contains("Guild");
    }

    public void promptNextFactionToShip() {
        String factionName = turnOrder.peekFirst();
        Faction faction = getFaction(factionName);
        if (faction.getReservesStrength() == 0 && faction.getSpecialReservesStrength() == 0 && !(faction instanceof RicheseFaction) && !faction.getAlly().equals("Richese") && !(faction instanceof GuildFaction) && !faction.getAlly().equals("Guild")) {
            faction.getChat().publish("You have no troops in reserves to ship.", List.of(new DuneChoice("danger", "pass-shipment", "Pass shipment")));
            return;
        }
        List<DuneChoice> choices = new ArrayList<>();
        choices.add(new DuneChoice("shipment", "Begin a ship action"));
        choices.add(new DuneChoice("danger", "pass-shipment", "Pass shipment"));
        boolean lastFaction = turnOrder.size() == 1 && !isGuildNeedsToShip();
        if (faction.getShipment().isMayPlaySapho()) {
            DuneChoice choice = new DuneChoice("secondary", "juice-of-sapho-last", "Play Juice of Sapho to go last");
            choice.setDisabled(lastFaction);
            choices.add(choice);
        }
        faction.getChat().publish("Use buttons to perform Shipment and Movement actions on your turn." + " " + faction.getPlayer(), choices);
    }

    public void completeCurrentFactionMovement() {
        turnOrder.pollFirst();
        if (turnOrder.size() == 1 && turnOrder.getFirst().equals("juice-of-sapho-last"))
            turnOrder.removeFirst();

        if (!turnOrder.isEmpty() && turnOrder.peekFirst().equals("AskGuild"))
            promptGuildShippingDecision();
        else if (!turnOrder.isEmpty())
            promptNextFactionToShip();

        if (!turnOrder.isEmpty() && Objects.requireNonNull(turnOrder.peekLast()).equals("Guild") && turnOrder.size() > 1)
            turnSummary.publish(Emojis.GUILD + " does not ship at this time");
    }

    public boolean allFactionsHaveMoved() {
        BGFaction bg = getBGFactionOrNull();
        if (bg != null && bg.hasIntrudedTerritoriesDecisions())
            return false;
        return turnOrder.isEmpty();
    }

    public void moveForces(Faction faction, String movingFrom, String movingTo, String secondMovingFrom, int force, int specialForce, int secondForce, int secondSpecialForce, boolean noFieldWasMoved) {
        Territory toTerritory = getTerritory(movingTo);
        if (force != 0 || specialForce != 0)
            moveForces(faction, getTerritory(movingFrom), toTerritory, force, specialForce, false);
        if (secondForce != 0 || secondSpecialForce != 0) {
            turnSummary.publish(faction.getEmoji() + " use Planetologist to move another group to " + movingTo);
            moveForces(faction, getTerritory(secondMovingFrom), toTerritory, secondForce, secondSpecialForce, false);
        }
        checkForTriggers(toTerritory, faction, force + specialForce + secondForce + secondSpecialForce + (noFieldWasMoved ? 1 : 0));
    }

    public void moveForces(Faction targetFaction, Territory from, Territory to, int amountValue, int starredAmountValue, boolean canTrigger) {
        if (to.factionMayNotEnter(this, targetFaction, false, false))
            throw new IllegalArgumentException("You cannot move into this territory.");

        String movementMethod = targetFaction.getMovement().getMoveType() == MoveType.IDUALI_CAVE ? " through Deep Desert Caves" : "";
        turnSummary.publish(targetFaction.getEmoji() + ": " + targetFaction.forcesString(amountValue, starredAmountValue) + " moved from " + from.getPublicName() + " to " + to.getPublicName() + movementMethod + ".");

        if (amountValue > 0) {
            String forceName = targetFaction.getName();
            String targetForceName = targetFaction.getName();
            if (targetFaction instanceof BGFaction && from.hasForce("Advisor")) {
                forceName = "Advisor";
                if (to.hasForce("Advisor")) targetForceName = "Advisor";
            }
            from.removeForces(this, forceName, amountValue);
            to.addForces(targetForceName, amountValue);
        }
        if (starredAmountValue > 0) {
            from.removeForces(this, targetFaction.getName() + "*", starredAmountValue);
            to.addForces(targetFaction.getName() + "*", starredAmountValue);
        }
        targetFaction.checkForHighThreshold();
        targetFaction.checkForLowThreshold();

        if (to.hasActiveFaction("BG") && !(targetFaction instanceof BGFaction))
            getBGFaction().presentFlipMessage(this, to.getTerritoryName());
        if (canTrigger)
            checkForTriggers(to, targetFaction, amountValue + starredAmountValue);
        setUpdated(UpdateType.MAP);
    }

    public void checkForTriggers(Territory territory, Faction faction, int numForces) {
        checkForAmbassadorTrigger(territory, faction);
        checkForTerrorTrigger(territory, faction, numForces);
    }

    public void checkForAmbassadorTrigger(Territory territory, Faction faction) {
        if (hasEcazFaction())
            getEcazFaction().checkForAmbassadorTrigger(territory, faction);
    }

    public void checkForTerrorTrigger(Territory territory, Faction faction, int numForces) {
        if (hasMoritaniFaction())
            getMoritaniFaction().checkForTerrorTrigger(territory, faction, numForces);
    }

    public void endShipmentMovement() {
        List<String> messages = new ArrayList<>();
        messages.add("Shipment and Movement has been forced to end. " + getModOrRoleMention());
        if (!turnOrder.isEmpty()) {
            messages.add(Emojis.getFactionEmoji(turnOrder.peekFirst()) + " was queued to ship/move.");
            turnOrder.clear();
        }
        BGFaction bg = getBGFactionOrNull();
        if (bg != null && bg.hasIntrudedTerritoriesDecisions()) {
            messages.add(Emojis.BG + " had flip decisions in " + bg.getIntrudedTerritoriesString() + ".");
            bg.clearIntrudedTerritories();
        }
        if (messages.size() == 1)
            messages.add("There were no Shipment and Movement actions remaining.");
        modInfo.publish(String.join("\n", messages));
    }

    public void removeForces(String territoryName, Faction targetFaction, int amountValue, boolean special, boolean isToTanks) {
        removeForces(territoryName, targetFaction, (special ? 0 : amountValue), (special ? amountValue : 0), isToTanks);
    }

    public void removeForces(String territoryName, Faction targetFaction, int amountValue, int specialAmount, boolean isToTanks) {
        targetFaction.removeForces(territoryName, amountValue, false, isToTanks);
        if (specialAmount > 0)
            targetFaction.removeForces(territoryName, specialAmount, true, isToTanks);
        targetFaction.checkForHighThreshold();
        targetFaction.checkForLowThreshold();
        setUpdated(UpdateType.MAP);
    }

    public void removeForcesAndReportToTurnSummary(String territoryName, Faction targetFaction, int amountValue, int specialAmount, boolean isToTanks, boolean killedInBattle) {
        removeForces(territoryName, targetFaction, amountValue, specialAmount, isToTanks);
        String publicTerritoryName = getTerritory(territoryName).getPublicName();
        turnSummary.publish(targetFaction.forcesString(amountValue, specialAmount) + " in " + publicTerritoryName + " were sent to " + (isToTanks ? "the tanks." : "reserves."));
        if (killedInBattle && targetFaction instanceof AtreidesFaction atreides)
            atreides.addForceLost(amountValue);
        targetFaction.checkForHighThreshold();
    }

    public void removeAdvisorsAndReportToTurnSummary(String territoryName, Faction targetFaction, int amountValue, boolean isToTanks) {
        removeForces(territoryName, targetFaction, amountValue, 0, isToTanks);
        turnSummary.publish(amountValue + " " + Emojis.BG_ADVISOR + " in " + territoryName + " were sent to " + (isToTanks ? "the tanks." : "reserves."));
        targetFaction.checkForHighThreshold();
    }

    public void killLeader(Faction targetFaction, String leaderName, boolean faceDown) {
        Leader leader = leaderTanks.stream().filter(l -> l.getName().equals(leaderName)).findFirst().orElse(null);
        if (leader != null) {
            leader.setFaceDown(faceDown);
            turnSummary. publish(leaderName + " has been placed face " + (faceDown ? "down" : "up") + " in the tanks.");
        } else {
            leader = targetFaction.removeLeader(leaderName);
            if (leader.getSkillCard() != null) {
                leaderSkillDeck.add(leader.getSkillCard());
                leader.removeSkillCard();
            }
            leader.setFaceDown(faceDown);
            leaderTanks.add(leader);
            BTFaction bt = getBTFactionOrNull();
            if (bt != null && faceDown) {
                bt.setUpdated(UpdateType.MISC_BACK_OF_SHIELD);
                bt.getChat().publish(leader.getEmoiNameAndValueString() + " is face down in the tanks.");
            }
            String message = leaderName + " was sent to the tanks" + (faceDown ? " face down." : ".");
            targetFaction.getLedger().publish(message);
            turnSummary.publish(targetFaction.getEmoji() + " " + message);
        }
        setUpdated(UpdateType.MAP);
    }

    public void killLeader(Faction targetFaction, String leaderName) {
        killLeader(targetFaction, leaderName, false);
    }

    public void assignTechToken(String tt, Faction recipient) throws InvalidGameStateException {
        Faction possessor = factions.stream().filter(f -> f.hasTechToken(tt)).findAny().orElse(null);
        if (possessor != null) {
            possessor.removeTechToken(tt);
            possessor.getLedger().publish(tt + " was sent to " + recipient.getEmoji());
            recipient.addTechToken(tt);
            recipient.getLedger().publish(tt + " transferred to you.");
            turnSummary.publish(Emojis.getTechTokenEmoji(tt) + " has been transferred to " + recipient.getEmoji());
        } else {
            recipient.addTechToken(tt);
            recipient.getLedger().publish(tt + " assigned to you.");
            turnSummary.publish(Emojis.getTechTokenEmoji(tt) + " has been assigned to " + recipient.getEmoji());
        }
        setUpdated(UpdateType.MAP);
    }

    public void reviveForces(Faction faction, boolean isPaid, int regularAmount, int starredAmount) {
        reviveForces(faction, isPaid, regularAmount, starredAmount, false);
    }

    public void reviveForces(Faction faction, boolean isPaid, int regularAmount, int starredAmount, boolean isEmperorAllyPower) {
        tleilaxuTanks.removeForces(faction.getName(), regularAmount);
        faction.addReserves(regularAmount);
        tleilaxuTanks.removeForces(faction.getName() + "*", starredAmount);
        faction.addSpecialReserves(starredAmount);
        faction.checkForHighThreshold();

        String costString = " for free.";
        if (isEmperorAllyPower)
            costString = " as " + Emojis.EMPEROR + " ally.";
        if (isPaid) {
            int revivalCost = faction.revivalCost(regularAmount, starredAmount);
            faction.subtractSpice(revivalCost, "revivals");
            costString = " for " + revivalCost + " " + Emojis.SPICE;
            BTFaction bt = getBTFactionOrNull();
            if (bt != null && !(faction instanceof BTFaction)) {
                costString += " paid to " + Emojis.BT;
                bt.addSpice(revivalCost, faction.getEmoji() + " revivals");
            }
        }

        String forcesString = faction.forcesString(regularAmount, starredAmount);
        faction.getLedger().publish(forcesString + "returned to reserves.");
        turnSummary.publish(faction.getEmoji() + " revives " + forcesString + costString);
        faction.setUpdated(UpdateType.MAP);

        if (faction instanceof IxFaction ix && hasGameOption(GameOption.HOMEWORLDS) && ix.isHighThreshold() && isPaid && !isEmperorAllyPower) {
            int suboidsInTanks = tleilaxuTanks.getForceStrength("Ix");
            int bonusSuboidRevivals = Math.min(suboidsInTanks, 2 * starredAmount);
            if (bonusSuboidRevivals > 0)
                reviveForces(faction, false, bonusSuboidRevivals, 0, false);
        }
    }

    public int shipmentCost(Faction targetFaction, int amountToShip, Territory targetTerritory, boolean karama, boolean crossShip) {
        int baseCost = amountToShip * targetTerritory.costToShipInto();
        if (
            (targetFaction instanceof FremenFaction && targetTerritory.isInFremenRange() && !crossShip) ||
            (targetFaction instanceof IdualiFaction && targetTerritory.isInIdualiRange() && !crossShip)
        )
            return 0;
        else if (karama ||
            targetFaction instanceof GuildFaction ||
            (targetFaction.hasAlly() && targetFaction.getAlly().equals("Guild")) ||
            (targetTerritory instanceof IdualiTerritory && getIdualiFaction().getOccupier() == targetFaction))
            return Math.ceilDiv(baseCost, 2);
        else
            return baseCost;
    }

    public void putTerritoryInAnotherTerritory(Territory insertedTerritory, Territory containingTerritory) {
       String insertedName = insertedTerritory.getTerritoryName();
        String containingName = containingTerritory.getTerritoryName().replaceAll("\\(.*\\)", "").strip();
        territories.putIfAbsent(insertedName, insertedTerritory);
        adjacencyList.putIfAbsent(insertedName, new ArrayList<>());
        adjacencyList.get(insertedName).add(containingName);
        adjacencyList.get(containingName).add(insertedName);
    }

    public void removeTerritoryFromAnotherTerritory(Territory insertedTerritory, Territory containingTerritory) {
        String insertedName = insertedTerritory.getTerritoryName();
        String containingName = containingTerritory.getTerritoryName().replaceAll("\\(.*\\)", "").strip();
        try {
            adjacencyList.get(insertedName).remove(containingName);
        } catch (NullPointerException e) {
            // containing was not adjacent to inserted
        }
        try {
            adjacencyList.get(containingName).remove(insertedName);
        } catch (NullPointerException e) {
            // inserted was not adjacent to containing
        }
    }

    public void addNewBribe(String bribeFactionsAndReason) {
        if (bribesThisTurn == null)
            bribesThisTurn = new ArrayList<>();
        String labeledBribe = "R" + turn + ":B" + (bribesThisTurn.size() + 1) + " " + bribeFactionsAndReason;
        bribesThisTurn.add(labeledBribe);
        bribes.publish(labeledBribe);
    }

    public Battles startBattlePhase() {
        getFactions().forEach(f -> f.resetAllySpiceSupportAfterShipping(this));
        if (hasGameOption(GameOption.TECH_TOKENS)) TechToken.collectSpice(this, TechToken.HEIGHLINERS);

        getFactions().forEach(f -> f.getLeaders().forEach(l -> { l.setBattleTerritoryName(null); l.setPulledBehindShield(false); } ));
        if (dukeVidal != null)
            dukeVidal.setBattleTerritoryName(null);
        // Get list of aggregate territory names with multiple factions
        battles = new Battles();
        battles.startBattlePhase(this);
        if (battles.isMoritaniCanTakeVidal() && leaderTanks.stream().noneMatch(leader -> leader.getName().equals("Duke Vidal"))) {
            if (hasEcazFaction() && getEcazFaction().isHomeworldOccupied()) {
                if (getMoritaniFaction().getLeader("Duke Vidal").isEmpty())
                    turnSummary.publish(Emojis.MORITANI + " may not take Duke Vidal because Ecaz Homeworld is occupied.");
            } else {
                refreshDukeVidal();
                factions.forEach(Faction::loseDukeVidalToMoritani);
                getMoritaniFaction().getDukeVidal();
                getMoritaniFaction().getChat().publish("Duke Vidal has come to fight for you!");
                turnSummary.publish("Duke Vidal now works for " + Emojis.MORITANI);
            }
        }

        turnSummary.publish("**Turn " + turn + " Battle Phase**");
        phaseForWhispers = "Turn " + turn + " Battle Phase\n";
        battles.publishListOfBattles(this);
        setUpdated(UpdateType.MAP);
        setUpdated(UpdateType.MAP_ALSO_IN_TURN_SUMMARY);
        return battles;
    }

    public void endBattlePhase() throws InvalidGameStateException {
        Battle currentBattle = battles.getCurrentBattle();
        if (currentBattle != null) {
            if (currentBattle.isRihaniDeciphererMustBeResolved(this))
                throw new InvalidGameStateException("Rihani Decipherer must be resolved.");
            else if (currentBattle.isTechTokenMustBeResolved(this))
                throw new InvalidGameStateException("Tech Token must be selected before advancing.");
            else if (currentBattle.isHarkonnenCaptureMustBeResolved(this))
                throw new InvalidGameStateException("Harkonnen must decide to keep or kill " + currentBattle.getHarkonnenCapturedLeader() + ".");
            else if (currentBattle.isAuditorMustBeResolved())
                throw new InvalidGameStateException("Auditor must be resolved.");
            else if (currentBattle.isAssassinationMustBeResolved())
                throw new InvalidGameStateException("Moritani must decide on assassination.");
        }
        if (!battles.noBattlesRemaining(this))
            throw new InvalidGameStateException("There are battles remaining to be resolved.");
        getFactions().forEach(f -> f.getLeaders().forEach(l -> { l.setBattleTerritoryName(null); l.setPulledBehindShield(false); } ));
        if (dukeVidal != null)
            dukeVidal.setBattleTerritoryName(null);
        getFactions().forEach(f -> f.setUpdated(UpdateType.MISC_BACK_OF_SHIELD));
        getLeaderTanks().forEach(l -> l.setBattleTerritoryName(null));
        battles = null;
    }

    public void startSpiceCollection() throws InvalidGameStateException {
        endBattlePhase();
        MoritaniFaction moritani = getMoritaniFactionOrNull();
        if (moritani != null) {
            if (moritani.getLeaders().removeIf(leader -> leader.getName().equals("Duke Vidal")))
                turnSummary.publish("Duke Vidal has left the " + Emojis.MORITANI + " services... for now.");
            moritani.startSpiceCollectionPhase();
        }

        turnSummary.publish("**Turn " + turn + " Spice Collection**");
        setPhaseForWhispers("Turn " + turn + " Spice Collection\n");
        boolean harkonnenCollectsForHighThreshold = false;

        for (Faction faction : factions) {
            faction.setHasMiningEquipment(false);
            if (territories.get("Arrakeen").hasActiveFaction(faction)) {
                faction.addSpice(2, "for Arrakeen");
                turnSummary.publish(faction.getEmoji() + " collects 2 " + Emojis.SPICE + " from Arrakeen");
                faction.setHasMiningEquipment(true);
            }
            if (territories.get("Carthag").hasActiveFaction(faction)) {
                faction.addSpice(2, "for Carthag");
                turnSummary.publish(faction.getEmoji() + " collects 2 " + Emojis.SPICE + " from Carthag");
                faction.setHasMiningEquipment(true);
            }
            if (territories.get("Tuek's Sietch").hasActiveFaction(faction)) {
                turnSummary.publish(faction.getEmoji() + " collects 1 " + Emojis.SPICE + " from Tuek's Sietch");
                faction.addSpice(1, "for Tuek's Sietch");
            }
            if (territories.get("Cistern") != null && territories.get("Cistern").hasActiveFaction(faction)) {
                faction.addSpice(2, "for Cistern");
                turnSummary.publish(faction.getEmoji() + " collects 2 " + Emojis.SPICE + " from Cistern");
            }
        }

        for (Faction faction : factions) {
            if (faction.isHomeworldOccupied()) {
                Faction occupyingFaction = faction.getOccupier();
                if (occupyingFaction instanceof HarkonnenFaction && occupyingFaction.isHighThreshold())
                    harkonnenCollectsForHighThreshold = true;
                turnSummary.publish(occupyingFaction.getEmoji() + " collects " + faction.getOccupiedIncome() + " " + Emojis.SPICE + " for occupying " + faction.getHomeworld());
                occupyingFaction.addSpice(faction.getOccupiedIncome(), "for occupying " + faction.getHomeworld());
            }
        }

        boolean altSpiceProductionTriggered = false;
        Territory orgiz = territories.get("Orgiz Processing Station");
        boolean orgizActive = orgiz != null && orgiz.getActiveFactions(this).size() == 1;
        for (Territory territory : territories.values()) {
            if (territory.getSpice() == 0 || territory.countActiveFactions() == 0) continue;
            if (orgizActive) {
                Faction orgizFaction = orgiz.getActiveFactions(this).getFirst();
                orgizFaction.addSpice(1, "for Orgiz Processing Station");
                territory.setSpice(territory.getSpice() - 1);
                turnSummary.publish(orgizFaction.getEmoji() + " collects 1 " + Emojis.SPICE + " from " + territory.getTerritoryName() + " with Orgiz Processing Station");
            }

            for (Faction faction : territory.getActiveFactions(this)) {
                faction.collectSpiceFromTerritory(territory);
                if (hasGameOption(GameOption.TECH_TOKENS) && hasGameOption(GameOption.ALTERNATE_SPICE_PRODUCTION)
                        && (!(faction instanceof FremenFaction) || hasGameOption(GameOption.FREMEN_TRIGGER_ALTERNATE_SPICE_PRODUCTION)))
                    altSpiceProductionTriggered = true;
                if (hasGameOption(GameOption.HOMEWORLDS) && faction instanceof HarkonnenFaction && faction.isHighThreshold())
                    harkonnenCollectsForHighThreshold = true;
            }
            if (territory.getActiveFactions(this).size() == 2) {
                EcazFaction ecaz = getEcazFaction();
                turnSummary.publish(ecaz.getEmoji() + " " + getFaction(ecaz.getAlly()).getEmoji() + " may divide the " + territory.getTerritoryName() + " " + Emojis.SPICE + " Blow as they wish.");
            }
        }
        if (harkonnenCollectsForHighThreshold) {
            getHarkonnenFaction().addSpice(2, "for High Threshold advantage");
            turnSummary.publish(Emojis.HARKONNEN + " gains 2 " + Emojis.SPICE + " for Giedi Prime High Threshold advantage.");
        }

        for (Territory territory : territories.values()) {
            if (territory.getDiscoveryToken() == null || territory.isDiscovered() || territory.countActiveFactions() == 0)
                continue;
            String discoveryTerritoryName = territory.getTerritoryName();
            String discoveryTokenName = territory.getDiscoveryToken();
            Faction faction = territory.getActiveFactions(this).getFirst();
            List<DuneChoice> choices = new ArrayList<>();
            choices.add(new DuneChoice("spicecollection-reveal-discovery-token-" + discoveryTerritoryName, "Yes"));
            choices.add(new DuneChoice("danger", "spicecollection-don't-reveal-discovery-token", "No"));
            faction.getChat().publish("Would you like to reveal " + discoveryTokenName + " in " + discoveryTerritoryName + "? " + faction.getPlayer(), choices);
        }

        if (altSpiceProductionTriggered) {
            TechToken.addSpice(this, TechToken.SPICE_PRODUCTION);
            TechToken.collectSpice(this, TechToken.SPICE_PRODUCTION);
        }

        if (bribesThisTurn != null) {
            modInfo.publish("Check if any bribes need to be paid before Mentat Pause. " + getModOrRoleMention());
            modInfo.publish("The following bribes were made this turn:");
            for (String b : bribesThisTurn)
                modInfo.publish(b);
        }

        setUpdated(UpdateType.MAP);
    }

    public MentatPause getMentatPause() {
        return mentatPause;
    }

    public void startMentatPause() throws InvalidGameStateException {
        MoritaniFaction moritani = getMoritaniFactionOrNull();
        if (moritani != null && moritani.isHtRemovalTBD())
            throw new InvalidGameStateException("Moritani must decide if they will remove a Terror Token before the game can get.");
        if (mentatPause == null)
            mentatPause = new MentatPause();
        mentatPause.startPhase(this);
    }

    public void harkonnenSecretAlly() throws InvalidGameStateException {
        Faction faction = factions.stream().filter(f -> f.hasNexusCard("Harkonnen")).findFirst().orElseThrow(() -> new InvalidGameStateException("No faction has Harkonnen Nexus Card."));
        if (hasHarkonnenFaction())
            throw new InvalidGameStateException("Harkonnen is in the game.");
        faction.drawTwoTraitorsWithHarkonnenSecretAlly(Emojis.HARKONNEN + " Secret Ally");
    }

    public void endMentatPause() throws InvalidGameStateException {
        mentatPause.endPhase();
        mentatPause = null;
    }

    public void updateStrongholdSkills() {
        if (hasStrongholdSkills()) {
            getFactions().forEach(Faction::removeAllStrongholdCards);

            List<Pair<String, Faction>> controllingFactions = new ArrayList<>();
            List<Territory> strongholds = getTerritories().values().stream()
                    .filter(Territory::isStronghold)
                    .toList();

            strongholds.stream().filter(t -> t.countActiveFactions() == 1)
                    .forEach(t -> controllingFactions.add(new ImmutablePair<>(t.getTerritoryName(), t.getActiveFactions(this).getFirst())));
            if (hasEcazFaction())
                strongholds.stream().filter(t -> t.countActiveFactions() == 2)
                        .filter(t -> t.getActiveFactions(this).getFirst() instanceof EcazFaction && t.getActiveFactions(this).get(1).getAlly().equals("Ecaz")
                                || t.getActiveFactions(this).get(1) instanceof EcazFaction && t.getActiveFactions(this).getFirst().getAlly().equals("Ecaz"))
                        .forEach(t -> controllingFactions.add(new ImmutablePair<>(t.getTerritoryName(), getEcazFaction())));

            for (Pair<String, Faction> controllingFaction : controllingFactions) {
                String strongholdName = controllingFaction.getLeft();
                Faction faction = controllingFaction.getRight();
                faction.addStrongholdCard(new StrongholdCard(strongholdName));

                turnSummary.publish(MessageFormat.format("{0} controls {1}{2}{1}",
                        faction.getEmoji(), Emojis.WORM, strongholdName));
            }
        }
    }

    /**
     * Create an alliance between two factions.
     * @param faction1 The first faction.
     * @param faction2 The second faction.
     */
    public void createAlliance(Faction faction1, Faction faction2) {
        if (faction1.getAlly().equals(faction2.getName()))
            return;

        if (faction1.getNexusCard() != null)
            discardNexusCard(faction1);
        if (faction2.getNexusCard() != null)
            discardNexusCard(faction2);

        removeAlliance(faction1);
        removeAlliance(faction2);
        turnSummary.publish(faction1.getEmoji() + " and " + faction2.getEmoji() + " have formed an alliance.");
        faction1.setAlly(faction2.getName());
        faction2.setAlly(faction1.getName());
        setUpdated(UpdateType.MAP);
    }

    /**
     * Remove an alliance between two factions.
     * @param faction The first faction to remove the alliance from.
     */
    public void removeAlliance(@NotNull Faction faction) {
        if (faction.hasAlly()) {
            Faction allyFaction = getFaction(faction.getAlly());
            turnSummary.publish(faction.getEmoji() + " and " + allyFaction.getEmoji() + " are no longer allies.");
            faction.removeAlliance();
            allyFaction.removeAlliance();
            setUpdated(UpdateType.MAP);
        }
    }
}
