package model;

import com.google.gson.annotations.SerializedName;

import constants.Emojis;
import enums.UpdateType;
import exceptions.InvalidGameStateException;
import model.DuneChoice;
import model.IdualiTerritory;
import model.SpiceCard;
import model.TechToken;
import model.Territory;
import model.factions.Faction;

import java.util.*;

public class SpiceHarvest {
    public enum Step {
        FIRST_MANAGER, REPORT, SHARES, VOTE, SPINNETTE_VOTE, SETTLEMENT, PROPOSE_SPLIT, APPROVE_SPLIT, HARKONNEN,
        DEAL, RICHESE, IX, AUCTION, ECAZ, ALLIANCE, TRADING,
        PREPARE_COMMITMENTS, COMMIT, COLLECT, RESOLVE, TERROR_TOKEN, PLACE, COMPLETE
    }

    public record Access(int id, String name, int troops) {}
    private record Harvest(int spice, String event, String location) {}
    public record Discovery(String kind, String location, String token) {}
    public record Placement(String location, String faction, int troops, int starred) {
        public int regular() {
            return troops - starred;
        }
    }

    public record Opening(
        List<Placement> placements,
        Map<String, Integer> startingSpice,
        Map<String, Integer> tanks,
        Map<String, Integer> starredTanks,
        Map<String, String> techOwners,
        List<Discovery> discoveries,
        String ecazAlly
    ) {}

    private static final List<String> HARVEST_NAMES = List.of("First", "Second", "Third", "Fourth", "Fifth");
    private static final int ROUNDS = HARVEST_NAMES.size();
    private static final String HMS = "Hidden Mobile Stronghold";
    private static final String ORGIZ = "Orgiz Processing Station";

    private static final List<String> HIEREG = List.of(
        "Jacurutu Sietch",
        "Cistern",
        "Ecological Testing Station",
        "Shrine"
    );

    private static final List<String> STRONGHOLDS = List.of(
        "Carthag",
        "Sietch Tabr",
        "Habbanya Sietch",
        "Tuek's Sietch",
        "Arrakeen"
    );

    private static final List<String> TECH = List.of(
        String.valueOf(TechToken.AXLOTL_TANKS),
        String.valueOf(TechToken.HEIGHLINERS),
        String.valueOf(TechToken.SPICE_PRODUCTION)
    );

    private Step step = Step.FIRST_MANAGER;
    private boolean prompted;
    private final List<String> seats = new ArrayList<>();
    private final Map<String, String> idualiLocations = new LinkedHashMap<>();
    private static final String TERROR_CARD = "Terror Token";

    private void publish(Game game, String message) {
        game.getTurnSummary().publish(message);
    }

    public String boardLocation(String location) {
        return idualiLocations.getOrDefault(location, location);
    }

    private List<String> hieregCards() {
        return HIEREG.stream()
            .filter(n -> !has("Iduali") || !n.equals("Jacurutu Sietch"))
            .toList();
    }

    private final Map<String, Integer> bids = new LinkedHashMap<>();
    private final Map<String, List<Access>> hands = new LinkedHashMap<>();
    private final List<Harvest> harvestDeck = new ArrayList<>();
    private final List<Access> deck = new ArrayList<>();
    @SerializedName(value = "auctionCards", alternate = {"lots"})
    private final List<Access> auctionCards = new ArrayList<>();
    private int nextId;
    private int round;
    private String manager;
    private int actual;
    private int announced;
    private final List<Integer> draws = new ArrayList<>();
    private Integer guildPrice;
    private boolean extraDraw;
    private final Map<String, List<Integer>> shares = new LinkedHashMap<>();
    private final Map<String, Boolean> votes = new LinkedHashMap<>();
    private int excessSpice;
    private Map<String, Integer> proposedSplit;
    private Set<String> splitApprovals;
    private boolean sawShares, harkSaved;
    @SerializedName(value = "sawCard", alternate = {"sawLot"})
    private boolean sawCard;
    @SerializedName(value = "cardNumber", alternate = {"lot"})
    private int cardNumber;
    private boolean announceNewCard;
    private int highBid, passes;
    private boolean refreshAllPanels;
    private Map<String, String> publicBids = new HashMap<>();

    private static class AccessBids {
        private final Map<String, Integer> limits = new HashMap<>();
        private final Set<String> incremental = new HashSet<>();
        private final Set<String> passCard = new HashSet<>();
        private final Set<String> passRound = new HashSet<>();
    }

    private AccessBids accessBids = new AccessBids();

    private AccessBids instructions() {
        if (accessBids == null)
            accessBids = new AccessBids();
        return accessBids;
    }

    private String bidder, highBidder;
    private String ecazOffer, ecazAlly;
    private final Set<String> ready = new HashSet<>();
    private final Map<String, Map<String, Integer>> commitments = new LinkedHashMap<>();
    private final Map<String, Integer> startingGrants = new LinkedHashMap<>();
    private final Map<String, Integer> bonus = new LinkedHashMap<>();
    private final Map<String, Integer> tanks = new LinkedHashMap<>();
    private final Map<String, Integer> starredTanks = new LinkedHashMap<>();
    private final List<Placement> placements = new ArrayList<>();
    private final Map<String, String> techOwners = new LinkedHashMap<>();
    private final Map<String, String> discoveries = new LinkedHashMap<>();
    private boolean techTokensEnabled;
    private boolean discoveryTokensEnabled;
    private String terrorTarget;
    private final List<Placement> pending = new ArrayList<>();
    private final Map<String, Integer> starsLeft = new HashMap<>();
    private final Map<String, Integer> regularLeft = new HashMap<>();
    private final Map<String, Integer> capacity = new HashMap<>();
    private boolean ixExtra;

    public List<String> waitingFor() {
        return switch (step) {
            case SPINNETTE_VOTE -> List.of("Spinnette");
            case PROPOSE_SPLIT -> List.of(splitProposer());
            case APPROVE_SPLIT -> seats.stream()
                    .filter(f -> Boolean.FALSE.equals(votes.get(f)) && !splitApprovals.contains(f)).toList();
            case FIRST_MANAGER -> seats.stream().filter(f -> !bids.containsKey(f)).toList();
            case REPORT, SHARES, HARKONNEN -> List.of(manager);
            case VOTE -> shares.keySet().stream().filter(f -> !f.equals("Spinnette") && !votes.containsKey(f)).toList();
            case RICHESE -> List.of("Richese");
            case IX -> List.of("Ix");
            case AUCTION -> List.of(bidder);
            case ECAZ -> List.of("Ecaz");
            case ALLIANCE -> List.of(ecazOffer);
            case TRADING, COLLECT -> seats.stream().filter(f -> !ready.contains(f)).toList();
            case COMMIT -> seats.stream().filter(f -> !commitments.containsKey(f)).toList();
            case TERROR_TOKEN -> List.of("Moritani");
            case PLACE -> List.of(pending.getFirst().faction());
            default -> List.of();
        };
    }

    public SpiceHarvest(Game game) {
        for (Faction faction : game.getFactions()) {
            seats.add(faction.getName());
            hands.put(faction.getName(), new ArrayList<>());
        }
        if (seats.size() < 2 || seats.size() != hands.size())
            throw new IllegalArgumentException("Choose distinct factions before Spice Harvest.");
        for (int harvestAmount : new int[]{5, 5, 8, 8, 10, 10, 12, 12, 15, 15, 25, 40})
            harvestDeck.add(new Harvest(harvestAmount, null, null));
        for (int wormIndex = 0; wormIndex < 2; wormIndex++)
            harvestDeck.add(new Harvest(0, "Worm", null));
        for (String name : STRONGHOLDS)
            addCards(name, 0, 2);
        for (int troopCount : new int[]{1, 2, 3, 5, 7, 8, 10})
            addCards("Troops", troopCount, troopCount >= 8 ? 3 : 4);
        if (has("Ix"))
            hands.get("Ix").add(new Access(++nextId, HMS, 0));
        updateTokenVariants(game);
        if (techTokensEnabled) {
            if (seats.size() < TECH.size())
                throw new IllegalArgumentException("Tech tokens need three seats.");
            for (String token : TECH)
                addCards(token, 0, 1);
        }
        if (discoveryTokensEnabled) {
            List<SpiceCard> discoveryCards = game.spiceHarvestDiscoveryCards();
            for (String kind : List.of("Hiereg", "Smuggler")) {
                List<String> locations = discoveryCards.stream()
                        .filter(c -> kind.equals(c.discoveryToken())).map(SpiceCard::tokenLocation)
                        .filter(Objects::nonNull).distinct().toList();
                if (locations.isEmpty())
                    throw new IllegalArgumentException("Missing " + kind + " locations");
                harvestDeck.add(new Harvest(0, kind, pick(locations)));
            }
            addCards(ORGIZ, 0, 2);
            addCards(pick(hieregCards()), 0, 2);
        }
        if (has("Iduali")) {
            List<String> names = game.getTerritories().values().stream()
                    .filter(IdualiTerritory.class::isInstance)
                    .sorted(Comparator.comparingInt(Territory::getSector))
                    .map(Territory::getTerritoryName)
                    .distinct()
                    .toList();
            if (names.size() != 3)
                throw new IllegalStateException("Place the three Iduali locations before Spice Harvest.");
            for (int locationIndex = 0; locationIndex < names.size(); locationIndex++) {
                game.getTerritory(names.get(locationIndex));
                idualiLocations.put("Iduali Location " + (locationIndex + 1), names.get(locationIndex));
            }
        }
        Collections.shuffle(harvestDeck);
        Collections.shuffle(deck);
        for (Faction faction : game.getFactions()) {
            startingGrants.put(faction.getName(), faction.getSpice());
            faction.setSpiceBeforeSpiceHarvest();
            updateSpiceDisplays(faction);
        }
    }

    private void updateTokenVariants(Game game) {
        techTokensEnabled = game.hasTechTokens();
        discoveryTokensEnabled = game.hasDiscoveryTokens();
    }

    private boolean canCollect(Access card) {
        return techTokensEnabled && TECH.contains(card.name());
    }

    private void addCards(String name, int troops, int count) {
        for (int cardIndex = 0; cardIndex < count; cardIndex++)
            deck.add(new Access(++nextId, name, troops));
    }

    private static <T> T pick(List<T> items) {
        return items.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(items.size()));
    }

    private boolean has(String name) {
        return seats.contains(name);
    }

    private String right(String name) {
        return seats.get((seats.indexOf(name) + 1) % seats.size());
    }

    private void updateSpiceDisplays(Faction faction) {
        faction.setUpdated(UpdateType.SPICE_BACK);
        faction.setUpdated(UpdateType.MISC_FRONT_OF_SHIELD);
    }

    private void updateAccessDisplays(Faction faction, boolean countChanged) {
        faction.setUpdated(UpdateType.MISC_BACK_OF_SHIELD);
        if (countChanged)
            faction.setUpdated(UpdateType.MISC_FRONT_OF_SHIELD);
    }

    private void change(Game game, String name, int amount) {
        change(game, name, amount, "Spice Harvest");
    }

    private void change(Game game, String name, int amount, String reason) {
        if (amount == 0)
            return;
        Faction faction = game.getFaction(name);
        if (amount > 0)
            faction.addSpice(amount, reason);
        else
            faction.subtractSpice(-amount, reason);
        updateSpiceDisplays(faction);
    }

    private void enter(Step next) {
        step = next;
        prompted = false;
        menus.clear();
        drafts.clear();
    }

    private static void check(boolean ok, String message) throws InvalidGameStateException {
        if (!ok)
            throw new InvalidGameStateException(message);
    }

    private void turn(Step expected, String actor, String required) throws InvalidGameStateException {
        check(step == expected && has(actor) && actor.equals(required), "Not your action in " + step);
    }

    public Step getStep() {
        return step;
    }

    public int getRound() {
        return round;
    }

    public String getManager() {
        return manager;
    }

    public int getCardNumber() {
        return cardNumber;
    }

    public String getBidder() {
        return bidder;
    }

    public int getHighBid() {
        return highBid;
    }

    public List<Access> getHand(String name) {
        return List.copyOf(hands.get(name));
    }

    public boolean isPhaseComplete() {
        return step == Step.COMPLETE;
    }

    public boolean nextStep(Game game) {
        updateTokenVariants(game);
        while (true) {
            if (step == Step.AUCTION && applyQueuedBid(game))
                continue;
            switch (step) {
                case SETTLEMENT -> settle(game);
                case DEAL -> deal(game);
                case PREPARE_COMMITMENTS -> {
                    // Set aside until trading is over: these cards cannot be stolen or traded.
                    if (has("Moritani"))
                        hands.get("Moritani").add(new Access(++nextId, TERROR_CARD, 0));
                    for (String location : idualiLocations.keySet())
                        hands.get("Iduali").add(new Access(++nextId, location, 0));
                    ready.clear();
                    for (Faction faction : game.getFactions()) {
                        String name = faction.getName();
                        capacity.put(name, faction.getReservesStrength() + (faction.hasSpecialForces() ? faction.getSpecialReservesStrength() : 0));
                        boolean receivedCards = name.equals("Moritani") || (name.equals("Iduali") && !idualiLocations.isEmpty());
                        updateAccessDisplays(faction, receivedCards);
                    }
                    enter(Step.COMMIT);
                }
                case COLLECT -> {
                    if (!prompted) {
                        for (String name : seats)
                            if (hands.get(name).stream().noneMatch(this::canCollect))
                                ready.add(name);
                        if (ready.size() == seats.size()) {
                            finishCollection(game);
                            continue;
                        }
                        prompt(game);
                        prompted = true;
                    }
                    return false;
                }
                case RESOLVE -> resolve(game);
                case COMPLETE -> {
                    return true;
                }
                default -> {
                    if (!prompted) {
                        prompt(game);
                        prompted = true;
                    }
                    return false;
                }
            }
        }
    }

    private void tell(Game game, String name, String text) {
        game.getFaction(name).getChat().publish(text);
    }

    private String emoji(Game game, String name) {
        return game.getFaction(name).getEmoji();
    }

    private String spice(int amount) {
        return amount + " " + Emojis.SPICE;
    }

    private String factionAmounts(Game game, Map<String, Integer> amounts, boolean showSpice) {
        StringJoiner summary = new StringJoiner(", ");
        amounts.forEach((name, amount) -> summary.add(emoji(game, name) + " " +
                (showSpice ? spice(amount) : String.valueOf(amount))));
        return summary.length() == 0 ? "None" : summary.toString();
    }

    private String shareSummary(Game game, Map<String, List<Integer>> amounts) {
        StringJoiner summary = new StringJoiner(", ");
        amounts.forEach((name, values) -> summary.add(emoji(game, name) + " " +
                String.join(" + ", values.stream().map(String::valueOf).toList()) + " " + Emojis.SPICE));
        return summary.length() == 0 ? "None" : summary.toString();
    }

    private boolean guildCanOffer() {
        return has("Guild") && !"Guild".equals(manager) && !extraDraw && guildPrice == null;
    }

    public void bidForManager(Game game, String actor, int amount) throws InvalidGameStateException {
        turn(Step.FIRST_MANAGER, actor, actor);
        check(!bids.containsKey(actor) && amount >= 0 && amount <= game.getFaction(actor).getSpice(), "Invalid or duplicate bid.");
        bids.put(actor, amount);
        if (bids.size() < seats.size())
            return;
        List<String> order = new ArrayList<>(seats);
        Collections.shuffle(order);
        order.sort(Comparator.<String>comparingInt(bids::get).reversed());
        manager = order.getFirst();
        change(game, manager, -bids.get(manager), "First Manager bid");
        change(game, order.get(1), bids.get(manager));
        StringJoiner results = new StringJoiner("\n");
        results.add("First Manager Bid");
        for (String name : seats)
            results.add(emoji(game, name) + " " + bids.get(name));
        results.add("");
        results.add(emoji(game, manager) + " becomes First Manager and pays " + spice(bids.get(manager))
                + " to " + emoji(game, order.get(1)) + ".");
        publish(game, results.toString());
        bids.clear();
        beginRound(game);
    }

    private void beginRound(Game game) {
        round++;
        draws.clear();
        votes.clear();
        shares.clear();
        actual = 0;
        guildPrice = null;
        extraDraw = sawShares = sawCard = false;
        for (int seatsChecked = 0; seatsChecked < seats.size(); seatsChecked++) {
            if (manager.equals("Iduali") || game.getFaction(manager).getSpice() > 0)
                break;
            manager = right(manager);
        }
        if (manager.equals("Iduali")) {
            publish(game, emoji(game, manager) + " will manage the harvest without paying imperial tax.");
        } else if (game.getFaction(manager).getSpice() > 0) {
            change(game, manager, -1, "Manager tax");
            if (has("Emperor"))
                change(game, "Emperor", 1);
            publish(game, emoji(game, manager) + " pays " + spice(1) + " to " + (has("Emperor") ? emoji(game, "Emperor") : "the bank") + ".");
        } else {
            publish(game, "No faction can pay the Manager tax; it is waived.");
        }
        drawHarvest(game);
        enter(Step.REPORT);
    }

    private void drawHarvest(Game game) {
        while (true) {
            Harvest card = harvestDeck.removeFirst();
            if (card.spice() > 0) {
                actual += card.spice();
                draws.add(card.spice());
                return;
            }
            if ("Worm".equals(card.event())) {
                if (has("Fremen")) {
                    manager = "Fremen";
                    publish(game, "Shai Halud has appeared! " + emoji(game, manager) + " will manage the Harvest. A replacement Harvest card will be drawn.");
                } else {
                    publish(game, "Shai Halud has appeared! Current Manager: " + emoji(game, manager) + ". A replacement Harvest card will be drawn.");
                }
            } else if (game.hasDiscoveryTokens()) {
                discoveries.put(card.event(), card.location());
                publish(game, card.event() + " discovered in " + card.location() + ".");
                addCards("Hiereg".equals(card.event()) ? pick(hieregCards()) : ORGIZ, 0, 1);
                Collections.shuffle(deck);
            }
        }
    }

    public void offerExtraDraw(Game game, String actor, int price) throws InvalidGameStateException {
        turn(Step.REPORT, actor, "Guild");
        check(!extraDraw && !actor.equals(manager) && price >= 4 && price <= 8, "Invalid Guild offer.");
        guildPrice = price;
        tell(game, manager, emoji(game, actor) + " offers one extra draw for " + spice(price) + ".");
    }

    public void buyExtraDraw(Game game, String actor, int price) throws InvalidGameStateException {
        turn(Step.REPORT, actor, manager);
        check(!extraDraw && Objects.equals(guildPrice, price) && game.getFaction(actor).getSpice() >= price, "Invalid Guild purchase.");
        change(game, actor, -price, "Extra Harvest draw");
        change(game, "Guild", price);
        extraDraw = true;
        drawHarvest(game);
        prompted = false;
    }

    public void announce(Game game, String actor, int amount) throws InvalidGameStateException {
        turn(Step.REPORT, actor, manager);
        check(amount >= 0 && amount <= actual, "Cannot overstate harvest or report negative spice.");
        announced = amount;
        publish(game, emoji(game, manager) + " reports a harvest of " + spice(amount) + ".");
        enter(Step.SHARES);
    }

    private static Map<Integer, Integer> shareStock() {
        Map<Integer, Integer> stock = new LinkedHashMap<>();
        for (int cardValue : new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 10, 12, 15})
            stock.put(cardValue, cardValue <= 5 ? 3 : 2);
        return stock;
    }

    private List<Integer> availableShares(Draft draft) {
        Map<Integer, Integer> stock = shareStock();
        int remaining = announced;
        for (List<Integer> hand : draft.shares.values()) {
            for (int cardValue : hand) {
                stock.merge(cardValue, -1, Integer::sum);
                remaining -= cardValue;
            }
        }
        List<Integer> available = new ArrayList<>();
        for (var entry : stock.entrySet()) {
            if (entry.getKey() <= remaining && entry.getValue() > 0)
                available.addAll(Collections.nCopies(entry.getValue(), entry.getKey()));
        }
        return available;
    }

    public void distribute(String actor, Map<String, List<Integer>> cards) throws InvalidGameStateException {
        turn(Step.SHARES, actor, manager);
        check(cards.size() == seats.size() - 1, "Each non-manager needs shares.");
        Map<Integer, Integer> stock = shareStock();
        int total = 0;
        for (String name : seats) {
            if (name.equals(manager))
                continue;
            List<Integer> hand = cards.get(name);
            check(hand != null && !hand.isEmpty(), "Give " + name + " at least one Share card.");
            for (Integer cardValue : hand) {
                check(stock.getOrDefault(cardValue, 0) > 0, "Share card unavailable: " + cardValue);
                stock.put(cardValue, stock.get(cardValue) - 1);
                total += cardValue;
            }
        }
        check(total <= announced, "Shares exceed the announced harvest.");
        cards.forEach((n, h) -> shares.put(n, new ArrayList<>(h)));
        enter(shares.size() == 1 && shares.containsKey("Spinnette") ? Step.SPINNETTE_VOTE : Step.VOTE);
    }

    public List<Integer> inspectShares(String actor, String target) throws InvalidGameStateException {
        turn(Step.VOTE, actor, "Atreides");
        check(!sawShares && !votes.containsKey(actor) && shares.containsKey(actor)
                && !actor.equals(target) && shares.containsKey(target), "Cannot inspect these shares.");
        sawShares = true;
        return List.copyOf(shares.get(target));
    }

    public void vote(String actor, int harvest, boolean yes) throws InvalidGameStateException {
        turn(actor.equals("Spinnette") ? Step.SPINNETTE_VOTE : Step.VOTE, actor, actor);
        check(harvest == round && shares.containsKey(actor) && !votes.containsKey(actor), "Invalid or duplicate vote.");
        votes.put(actor, yes);
        if (votes.size() == shares.size())
            enter(Step.SETTLEMENT);
        else if (shares.containsKey("Spinnette") && votes.size() == shares.size() - 1)
            enter(Step.SPINNETTE_VOTE);
    }

    public void abstain(String actor, int harvest) throws InvalidGameStateException {
        turn(Step.SPINNETTE_VOTE, actor, "Spinnette");
        check(harvest == round && shares.containsKey(actor) && !votes.containsKey(actor), "Invalid abstention.");
        enter(Step.SETTLEMENT);
    }

    private String voteSummary(Game game) {
        StringJoiner summary = new StringJoiner("\n");
        votes.forEach((f, v) -> summary.add(emoji(game, f) + " " + (v ? "Yes" : "No")
                + (f.equals("CHOAM") ? " x2" : "")));
        return summary.toString();
    }

    private void settle(Game game) {
        int pot = actual + 3;
        int assigned = shares.values().stream().flatMap(Collection::stream).mapToInt(Integer::intValue).sum();
        boolean honest = announced == actual && assigned == announced;
        String results = voteSummary(game);
        if (shares.containsKey("Spinnette") && !votes.containsKey("Spinnette"))
            results += (results.isEmpty() ? "" : "\n") + emoji(game, "Spinnette") + " Abstain";
        String harvest = spice(actual) + " was harvested.";
        if (draws.size() > 1)
            harvest += " Draws: " + String.join(" + ", draws.stream().map(String::valueOf).toList()) + ".";
        publish(game, harvest + " A " + spice(3) + " administrative fee has been added, the pot is " + spice(pot)
                + ".\nVotes\n" + results + ".");

        int balance = 0;
        List<String> dissenters = new ArrayList<>();
        for (var vote : votes.entrySet()) {
            String name = vote.getKey();
            boolean yes = vote.getValue();
            balance += (yes ? 1 : -1) * (name.equals("CHOAM") ? 2 : 1);
            if (yes) {
                int amount = shares.get(name).stream().mapToInt(Integer::intValue).sum();
                change(game, name, amount, "Spice Harvest shares");
                pot -= amount;
            } else {
                dissenters.add(name);
            }
        }
        shares.clear();
        // CHOAM breaks a weighted tie. Otherwise a tie accepts the report.
        boolean rejected = balance < 0 || (balance == 0 && Boolean.FALSE.equals(votes.get("CHOAM")));
        publish(game, "Report " + (rejected ? "rejected" : "accepted") + (honest ? " (honest)." : " (dishonest)."));
        if (!rejected || honest) {
            change(game, manager, pot, "Remaining Harvest pot");
            publish(game, emoji(game, manager) + " keeps the remaining " + spice(pot) + " and continues as Manager.");
            enter(Step.DEAL);
            return;
        }

        int payment = pot / dissenters.size();
        for (String name : dissenters)
            change(game, name, payment, "Share of the rejected Harvest pot");
        publish(game, "Each No voter receives " + spice(payment) + ". " + emoji(game, manager) + " receives nothing from the pot.");
        excessSpice = pot % dissenters.size();
        if (excessSpice > 0) {
            publish(game, emoji(game, splitProposer()) + " may propose how to divide the remaining " + spice(excessSpice)
                    + ". All No voters must agree or the excess returns to the reserves.");
            enter(Step.PROPOSE_SPLIT);
            return;
        }
        replaceManager(game);
    }

    private String splitProposer() {
        String name = manager;
        for (int index = 0; index < seats.size(); index++) {
            name = right(name);
            if (Boolean.FALSE.equals(votes.get(name)))
                return name;
        }
        throw new IllegalStateException("No dissenters for a split.");
    }

    private void proposeSplit(String actor, Map<String, Integer> allocation) throws InvalidGameStateException {
        turn(Step.PROPOSE_SPLIT, actor, splitProposer());
        int total = 0;
        for (var entry : allocation.entrySet()) {
            check(Boolean.FALSE.equals(votes.get(entry.getKey())) && entry.getValue() > 0, "Invalid recipient or amount.");
            total += entry.getValue();
        }
        check(total == excessSpice, "Allocate exactly the remaining spice.");
        proposedSplit = new LinkedHashMap<>(allocation);
        splitApprovals = new HashSet<>();
        splitApprovals.add(actor);
        enter(Step.APPROVE_SPLIT);
    }

    private void decideSplit(Game game, String actor, boolean agree) throws InvalidGameStateException {
        check((step == Step.PROPOSE_SPLIT || step == Step.APPROVE_SPLIT) && waitingFor().contains(actor),
                "You have no pending split decision.");
        if (agree) {
            check(step == Step.APPROVE_SPLIT, "No split proposed.");
            splitApprovals.add(actor);
            if (!waitingFor().isEmpty())
                return;
            proposedSplit.forEach((f, n) -> change(game, f, n, "Agreed Harvest remainder"));
            publish(game, "No voters unanimously split the remaining " + Emojis.SPICE + ": " + factionAmounts(game, proposedSplit, true) + ".");
        } else {
            publish(game, "The remaining " + spice(excessSpice) + " returns to the reserves.");
        }
        excessSpice = 0;
        proposedSplit = null;
        splitApprovals = null;
        replaceManager(game);
    }

    private void replaceManager(Game game) {
        if (has("Mikarrol") && !"Mikarrol".equals(manager) && Boolean.FALSE.equals(votes.get("Mikarrol"))) {
            int stolen = Math.min(5, game.getFaction(manager).getSpice());
            if (stolen > 0) {
                change(game, manager, -stolen, "Stolen by " + emoji(game, "Mikarrol"));
                change(game, "Mikarrol", stolen, "Stolen from " + emoji(game, manager));
                publish(game, emoji(game, "Mikarrol") + " steals " + spice(stolen) + " from " + emoji(game, manager) + ".");
            }
        }
        if (manager.equals("Harkonnen") && !harkSaved) {
            enter(Step.HARKONNEN);
            return;
        }
        passManagement(game);
    }

    private void passManagement(Game game) {
        String previousManager = manager;
        manager = right(manager);
        publish(game, emoji(game, manager) + " replaces " + emoji(game, previousManager) + " as Manager.");
        enter(Step.DEAL);
    }

    public void useReprieve(Game game, String actor, boolean keep) throws InvalidGameStateException {
        turn(Step.HARKONNEN, actor, "Harkonnen");
        harkSaved = true;
        if (!keep) {
            passManagement(game);
            return;
        }
        publish(game, emoji(game, "Harkonnen") + " remains Manager.");
        enter(Step.DEAL);
    }

    private void deal(Game game) {
        publish(game, "**Bid for Power** (Access card auction)");
        cardNumber = 0;
        if (deck.isEmpty()) {
            publish(game, "No Access cards remain. Skipping the auction.");
            finishAuction(game);
            return;
        }
        ixExtra = has("Ix") && deck.size() > seats.size();
        int rowSize = Math.min(deck.size(), seats.size());
        int count = rowSize + (ixExtra ? 1 : 0);
        for (int cardIndex = 0; cardIndex < count; cardIndex++)
            auctionCards.add(deck.removeFirst());
        if (has("Richese") && !hands.get("Richese").isEmpty())
            enter(Step.RICHESE);
        else
            afterRichese();
    }

    private Access card(String actor, int id) throws InvalidGameStateException {
        return hands.get(actor).stream().filter(c -> c.id() == id).findFirst()
                .orElseThrow(() -> new InvalidGameStateException("That Access card is not in your hand."));
    }

    public void richeseSwap(String actor, Integer id) throws InvalidGameStateException {
        turn(Step.RICHESE, actor, "Richese");
        if (id != null) {
            Access offered = card(actor, id);
            Access received = pick(auctionCards);
            auctionCards.set(auctionCards.indexOf(received), offered);
            hands.get(actor).remove(offered);
            hands.get(actor).add(received);
        }
        afterRichese();
    }

    private void afterRichese() {
        if (ixExtra)
            enter(Step.IX);
        else
            startAuction();
    }

    public void ixReturn(String actor, int id, boolean top) throws InvalidGameStateException {
        turn(Step.IX, actor, "Ix");
        Access chosen = auctionCards.stream().filter(c -> c.id() == id).findFirst()
            .orElseThrow(() -> new InvalidGameStateException("Not an auction card."));
        auctionCards.remove(chosen);
        if (top)
            deck.addFirst(chosen);
        else
            deck.add(chosen);
        startAuction();
    }

    private void startAuction() {
        Collections.shuffle(auctionCards);
        startCard();
    }

    private void startCard() {
        cardNumber++;
        announceNewCard = true;
        publicBids = new HashMap<>();
        refreshAllPanels = true;
        instructions().limits.clear();
        accessBids.incremental.clear();
        accessBids.passCard.clear();
        accessBids.passCard.addAll(accessBids.passRound);
        highBid = passes = 0;
        highBidder = null;
        bidder = right(manager);
        enter(Step.AUCTION);
    }

    public String auctionLabel() {
        return "Round " + round + ", Card " + cardNumber;
    }

    public int getAccessDeckSize() {
        return deck.size();
    }

    private void publishBidOrder(Game game, boolean tagNext) {
        String card = "R" + round + ":C" + cardNumber;
        StringBuilder message = new StringBuilder();
        if (announceNewCard) {
            message.append("Access Card Auction\n")
                    .append(game.getGameRoleMention()).append(" You may now place your bids for ")
                    .append(card).append(".\n");
            announceNewCard = false;
        }
        message.append(card);
        String actor = right(manager);
        for (int index = 0; index < seats.size(); index++) {
            Faction faction = game.getFaction(actor);
            message.append("\n").append(faction.getEmoji()).append(" - ");
            if (tagNext && actor.equals(bidder))
                message.append(faction.getPlayer());
            else if (publicBids != null)
                message.append(publicBids.getOrDefault(actor, ""));
            actor = right(actor);
        }
        game.getBiddingPhase().publish(message.toString());
    }

    private void announceBid(Game game, String message) {
        game.getBiddingPhase().publish("**" + auctionLabel() + "** — " + message);
    }

    private void refreshBidPanels(Game game) {
        game.getFactions().forEach(f -> f.setUpdated(UpdateType.MISC_BACK_OF_SHIELD));
    }

    public int bidLimit(String actor) {
        return instructions().limits.getOrDefault(actor, 0);
    }

    public boolean incrementalBid(String actor) {
        return instructions().incremental.contains(actor);
    }

    public boolean passesCard(String actor) {
        return instructions().passCard.contains(actor);
    }

    public boolean passesRound(String actor) {
        return instructions().passRound.contains(actor);
    }

    public static final String ACCESS_SUFFIX = "-access";

    public String panelId(String actor) {
        return ACCESS_SUFFIX + "-" + round + "-" + cardNumber + "-" + actor;
    }

    public void submitBid(Game game, Faction faction, String componentId, int amount, boolean exact)
            throws InvalidGameStateException {
        check(step == Step.AUCTION && !game.isSetupFinished() && faction != null && has(faction.getName()),
                "There is no active Access auction for you.");
        String actor = faction.getName();
        String suffix = panelId(actor);
        // Dropdown pages append their first amount, e.g. "-1" or ":1" on older panels.
        String menuId = "bidding-menu" + suffix;
        if (componentId.startsWith(menuId) && componentId.substring(menuId.length()).matches("[-:][1-9][0-9]*"))
            componentId = menuId;
        check(componentId.endsWith(suffix), "This is not your current Access card.");
        AccessBids settings = instructions();
        String action = componentId.substring(0, componentId.length() - suffix.length());
        switch (action) {
            case "bidding-menu" -> {
                check(amount > highBid && amount <= faction.getSpice(),
                        "Bid above " + highBid + " and within your available spice.");
                settings.limits.put(actor, amount);
                if (exact)
                    settings.incremental.remove(actor);
                else
                    settings.incremental.add(actor);
            }
            case "bidding-pass" -> {
                settings.limits.put(actor, -1);
                settings.incremental.remove(actor);
            }
            case "bidding-auto-pass" -> {
                if (!settings.passCard.remove(actor))
                    settings.passCard.add(actor);
            }
            case "bidding-turn-pass" -> {
                if (settings.passRound.remove(actor)) {
                    settings.passCard.remove(actor);
                } else {
                    settings.passRound.add(actor);
                    settings.passCard.add(actor);
                }
            }
            default -> throw new InvalidGameStateException("Unknown Access bidding action.");
        }
        faction.setUpdated(UpdateType.MISC_BACK_OF_SHIELD);
        nextStep(game);
    }

    private boolean applyQueuedBid(Game game) {
        int limit = bidLimit(bidder);
        boolean canBid = limit > highBid && limit <= game.getFaction(bidder).getSpice();
        if (!canBid && limit != -1 && !passesCard(bidder))
            return false;
        if (!prompted && publicBids != null && !publicBids.isEmpty())
            publishBidOrder(game, false);
        if (canBid) {
            placeBid(game, bidder, incrementalBid(bidder) ? highBid + 1 : limit);
        } else {
            if (limit == -1)
                accessBids.limits.remove(bidder);
            placeBid(game, bidder, 0);
        }
        return true;
    }

    public Access inspectCard(String actor) throws InvalidGameStateException {
        turn(Step.AUCTION, actor, "Atreides");
        check(!sawCard, "Already inspected an Access card this round.");
        sawCard = true;
        return auctionCards.getFirst();
    }

    public void bid(Game game, String actor, int harvest, int number, int amount) throws InvalidGameStateException {
        turn(Step.AUCTION, actor, bidder);
        check(harvest == round && number == cardNumber, "This Access card has already closed.");
        check(amount == 0 || (amount > highBid && amount <= game.getFaction(actor).getSpice()), "Invalid bid.");
        placeBid(game, actor, amount);
    }

    private void placeBid(Game game, String actor, int amount) {
        if (amount == 0) {
            passes++;
        } else {
            highBid = amount;
            highBidder = actor;
            passes = 0;
        }
        if (publicBids == null) {
            publicBids = new HashMap<>();
            if (highBidder != null)
                publicBids.put(highBidder, String.valueOf(highBid));
        }
        publicBids.put(actor, amount == 0 ? "pass" : String.valueOf(amount));
        bidder = right(actor);
        prompted = false;
        if (passes < seats.size() - (highBidder == null ? 0 : 1))
            return;
        publishBidOrder(game, false);
        if (highBidder == null) {
            deck.addAll(0, auctionCards);
            auctionCards.clear();
            announceBid(game, "All passed. Auction closed; the unsold row returns to the top in order.");
            finishAuction(game);
            return;
        }
        Access sold = auctionCards.removeFirst();
        change(game, highBidder, -highBid, "Access card: " + auctionLabel());
        hands.get(highBidder).add(sold);
        announceBid(game, game.getFaction(highBidder).getEmoji() + " bought an Access card for " + spice(highBid) + ".");
        tell(game, highBidder, "You bought " + title(sold));
        if (has("BG") && !"BG".equals(highBidder))
            tell(game, "BG", emoji(game, highBidder) + " bought " + title(sold));
        if (!auctionCards.isEmpty())
            startCard();
        else
            finishAuction(game);
    }

    private void finishAuction(Game game) {
        accessBids = new AccessBids();
        menus.clear();
        drafts.clear();
        refreshBidPanels(game);
        bidder = highBidder = null;
        highBid = 0;
        if (round < ROUNDS)
            beginRound(game);
        else
            enter(has("Ecaz") ? Step.ECAZ : Step.TRADING);
    }

    public void offerAlliance(String actor, String target) throws InvalidGameStateException {
        turn(Step.ECAZ, actor, "Ecaz");
        check(target == null || (has(target) && !actor.equals(target)), "Invalid ally.");
        ecazOffer = target;
        enter(target == null ? Step.TRADING : Step.ALLIANCE);
    }

    public void answerAlliance(Game game, String actor, boolean accepted) throws InvalidGameStateException {
        turn(Step.ALLIANCE, actor, ecazOffer);
        if (accepted) {
            ecazAlly = actor;
            publish(game, emoji(game, "Ecaz") + " and " + emoji(game, actor) + " have formed an alliance.");
        }
        enter(Step.TRADING);
    }

    private List<Access> select(String name, Collection<Integer> ids) throws InvalidGameStateException {
        check(new HashSet<>(ids).size() == ids.size(), "Duplicate card.");
        List<Access> selected = new ArrayList<>();
        for (int id : ids)
            selected.add(card(name, id));
        return selected;
    }

    public void trade(Game game, String firstFaction, List<Integer> give, String secondFaction, List<Integer> receive)
            throws InvalidGameStateException {
        turn(Step.TRADING, firstFaction, firstFaction);
        check(has(secondFaction) && !firstFaction.equals(secondFaction) && !give.isEmpty() && !receive.isEmpty(), "Invalid trade.");
        check(!(firstFaction.equals("Ecaz") && secondFaction.equals(ecazAlly) || secondFaction.equals("Ecaz") && firstFaction.equals(ecazAlly)),
                "Ecaz cannot trade with Access cards with an ally.");
        List<Access> cardsGiven = select(firstFaction, give);
        List<Access> cardsReceived = select(secondFaction, receive);
        hands.get(firstFaction).removeAll(cardsGiven);
        hands.get(secondFaction).removeAll(cardsReceived);
        hands.get(firstFaction).addAll(cardsReceived);
        hands.get(secondFaction).addAll(cardsGiven);
        boolean countChanged = cardsGiven.size() != cardsReceived.size();
        updateAccessDisplays(game.getFaction(firstFaction), countChanged);
        updateAccessDisplays(game.getFaction(secondFaction), countChanged);
        ready.remove(firstFaction);
        ready.remove(secondFaction);
        publish(game, emoji(game, firstFaction) + " and " + emoji(game, secondFaction) + " traded Access cards.");
        tell(game, firstFaction, "Received " + cardsReceived);
        tell(game, secondFaction, "Received " + cardsGiven);
    }

    public void finishTrading(String actor) throws InvalidGameStateException {
        turn(Step.TRADING, actor, actor);
        ready.add(actor);
        if (ready.size() == seats.size())
            enter(Step.PREPARE_COMMITMENTS);
    }

    public void bribe(Game game, String from, String to, int amount) throws InvalidGameStateException {
        check(step == Step.REPORT || step == Step.SHARES || step == Step.VOTE || step == Step.TRADING, "No bribes at this step.");
        check(has(from) && has(to) && !from.equals(to) && amount > 0 && amount <= game.getFaction(from).getSpice(),
                "Invalid bribe.");
        change(game, from, -amount);
        change(game, to, amount);
        if (has("CHOAM"))
            bonus.merge("CHOAM", 1, Integer::sum);
    }

    private boolean available(String place) {
        if (STRONGHOLDS.contains(place) || HMS.equals(place) || idualiLocations.containsKey(place))
            return true;
        if (!discoveryTokensEnabled)
            return false;
        return (ORGIZ.equals(place) && discoveries.containsKey("Smuggler")) || (hieregCards().contains(place) && discoveries.containsKey("Hiereg"));
    }

    public void commit(String actor, Map<Integer, List<Integer>> orders) throws InvalidGameStateException {
        commit(actor, orders, null);
    }

    public void commit(String actor, Map<Integer, List<Integer>> orders, String target) throws InvalidGameStateException {
        turn(Step.COMMIT, actor, actor);
        check(!commitments.containsKey(actor), "Troops already committed.");
        Map<String, Integer> forces = new LinkedHashMap<>();
        Set<Access> used = new HashSet<>();
        if (target != null) {
            check(actor.equals("Moritani") && STRONGHOLDS.contains(target), "Invalid Terror Token territory.");
            Access terrorCard = hands.get(actor).stream().filter(c -> TERROR_CARD.equals(c.name())).findFirst()
                    .orElseThrow(() -> new InvalidGameStateException("Missing Terror Token Access card."));
            used.add(terrorCard);
        }
        int total = 0;
        for (var order : orders.entrySet()) {
            Access place = card(actor, order.getKey());
            check(available(place.name()) && used.add(place), "Location unavailable.");
            check(!order.getValue().isEmpty(), "Each location needs a troop card.");
            for (Access troop : select(actor, order.getValue())) {
                check(troop.troops() > 0 && used.add(troop), "Invalid or reused troop card.");
                total += troop.troops();
                forces.merge(place.name(), troop.troops(), Integer::sum);
            }
        }
        check(total <= 20 && total <= capacity.get(actor), "Commitment exceeds available troops or the 20 troop limit.");
        hands.get(actor).removeAll(used);
        if (target != null)
            terrorTarget = target;
        commitments.put(actor, forces);
        if (commitments.size() == seats.size())
            enter(Step.COLLECT);
    }

    public void collect(Game game, String actor, List<Integer> ids) throws InvalidGameStateException {
        updateTokenVariants(game);
        turn(Step.COLLECT, actor, actor);
        check(!ready.contains(actor), "Already collected.");
        List<Access> selected = select(actor, ids);
        for (Access card : selected)
            check(canCollect(card), "Only Tech Token cards may be claimed.");
        for (Access card : selected)
            techOwners.put(card.name(), actor);
        hands.get(actor).removeAll(selected);
        updateAccessDisplays(game.getFaction(actor), !selected.isEmpty());
        ready.add(actor);
        if (ready.size() == seats.size())
            finishCollection(game);
    }

    private void finishCollection(Game game) {
        for (String name : seats)
            change(game, name, bonus.getOrDefault(name, 0));
        enter(Step.RESOLVE);
    }

    private void placeTerrorToken(Game game, String actor, ButtonAction action) throws InvalidGameStateException {
        turn(Step.TERROR_TOKEN, actor, "Moritani");
        var moritani = game.getMoritaniFaction();
        List<String> tokens = moritani.getTerrorTokens();
        int index = action.value();
        check(index >= 0 && index < tokens.size() && terrorTarget != null && STRONGHOLDS.contains(terrorTarget), "Invalid Terror Token choice.");
        check(tokens.get(index).equals(action.label()), "Token supply changed. Refresh your choices.");
        moritani.placeTerrorToken(game.getTerritory(terrorTarget), tokens.get(index));
        finishHarvest(game);
    }

    private void resolveSite(Game game, String place) {
        Map<String, Integer> forces = new LinkedHashMap<>();
        for (String name : seats) {
            Integer count = commitments.get(name).get(place);
            if (count != null)
                forces.put(name, count);
        }
        if (forces.isEmpty()) {
            publish(game, place + ": vacant.");
            return;
        }
        int total = forces.values().stream().mapToInt(Integer::intValue).sum();
        String winner = Collections.max(forces.entrySet(), Map.Entry.comparingByValue()).getKey();
        int placed = Math.max(0, 2 * forces.get(winner) - total);
        if (placed > 0)
            pending.add(new Placement(place, winner, placed, 0));
        if (has("BT")) {
            forces.forEach((o, c) -> {
                int lost = c - (o.equals(winner) ? placed : 0);
                if (lost >= 2)
                    tanks.merge(o, lost / 2, Integer::sum);
            });
        }
        publish(game, place + ": " + factionAmounts(game, forces, false) + " — "
                + (placed == 0 ? "vacant." : emoji(game, winner) + " places " + placed + " troops."));
    }

    private void resolve(Game game) {
        for (String place : STRONGHOLDS)
            resolveSite(game, place);
        if (has("Ix"))
            resolveSite(game, HMS);
        for (String location : idualiLocations.keySet())
            resolveSite(game, location);
        if (game.hasDiscoveryTokens()) {
            for (String kind : discoveries.keySet()) {
                List<String> sites = kind.equals("Smuggler") ? List.of(ORGIZ) : hieregCards();
                for (String place : sites)
                    if (commitments.values().stream().anyMatch(f -> f.containsKey(place)))
                        resolveSite(game, place);
            }
        }
        if (game.hasTechTokens()) {
            List<String> free = new ArrayList<>(seats);
            free.removeAll(techOwners.values());
            Collections.shuffle(free);
            for (String token : TECH)
                if (!techOwners.containsKey(token) && !free.isEmpty())
                    techOwners.put(token, free.removeFirst());
            if (!techOwners.isEmpty()) {
                StringJoiner tokens = new StringJoiner(", ");
                techOwners.forEach((token, owner) -> tokens.add(token + " " + emoji(game, owner)));
                publish(game, "Tech tokens: " + tokens);
            }
        }
        for (String name : seats) {
            Faction faction = game.getFaction(name);
            int regular = faction.getReservesStrength();
            int special = faction.hasSpecialForces() ? faction.getSpecialReservesStrength() : 0;
            int loss = tanks.getOrDefault(name, 0);
            if (loss > regular)
                starredTanks.put(name, loss - regular);
            regularLeft.put(name, Math.max(0, regular - loss));
            starsLeft.put(name, Math.max(0, special - Math.max(0, loss - regular)));
        }
        nextPlacement(game);
    }

    private int minimumStars(Placement placement) {
        return Math.max(0, placement.troops() - regularLeft.get(placement.faction()));
    }

    private int maximumStars(Placement placement) {
        return Math.min(placement.troops(), starsLeft.get(placement.faction()));
    }

    private void place(Game game, Placement placement, int stars) {
        pending.removeFirst();
        placements.add(new Placement(placement.location(), placement.faction(), placement.troops(), stars));
        starsLeft.merge(placement.faction(), -stars, Integer::sum);
        regularLeft.merge(placement.faction(), stars - placement.troops(), Integer::sum);
        publish(game, emoji(game, placement.faction()) + " at " + placement.location() + ": " + (placement.troops() - stars) + " regular, " + stars + " starred.");
    }

    public void chooseStarred(Game game, String actor, int count) throws InvalidGameStateException {
        check(!pending.isEmpty(), "No placement pending.");
        Placement placement = pending.getFirst();
        turn(Step.PLACE, actor, placement.faction());
        check(count >= minimumStars(placement) && count <= maximumStars(placement), "Invalid starred count.");
        place(game, placement, count);
        nextPlacement(game);
    }

    private void nextPlacement(Game game) {
        while (!pending.isEmpty()) {
            Placement placement = pending.getFirst();
            if (minimumStars(placement) != maximumStars(placement)) {
                enter(Step.PLACE);
                return;
            }
            place(game, placement, minimumStars(placement));
        }
        if (terrorTarget != null && !game.getMoritaniFaction().getTerrorTokens().isEmpty()) {
            enter(Step.TERROR_TOKEN);
            return;
        }
        finishHarvest(game);
    }

    private void finishHarvest(Game game) {
        for (String name : seats) {
            List<Access> hand = hands.get(name);
            int proceeds = hand.stream().mapToInt(Access::troops).sum();
            if (proceeds > 0) {
                change(game, name, proceeds, "Uncommitted troop Access cards");
                bonus.merge(name, proceeds, Integer::sum);
                hand.removeIf(c -> c.troops() > 0);
            }
        }
        if (startingGrants == null || !startingGrants.keySet().containsAll(seats)) {
            game.getModInfo().publish("This older Spice Harvest save has no starting grants. Add each faction's standard starting spice manually. Troop sales have already been paid.");
        } else {
            publish(game, "All factions now gain their standard starting " + Emojis.SPICE + ".");
            for (String name : seats) {
                int grant = startingGrants.get(name);
                change(game, name, grant, "Starting " + Emojis.SPICE);
                bonus.merge(name, grant, Integer::sum);
            }
            startingGrants.clear();
        }
        enter(Step.COMPLETE);
        game.getFactions().forEach(f -> updateAccessDisplays(f, true));
        publish(game, "**Spice Harvest complete.** Setup continues.");
    }

    public Opening getOpening() {
        if (!isPhaseComplete())
            throw new IllegalStateException("Spice Harvest is not complete.");
        List<Discovery> tokens = new ArrayList<>();
        if (discoveryTokensEnabled) {
            discoveries.forEach((k, l) -> {
                List<String> sites = k.equals("Smuggler") ? List.of(ORGIZ) : hieregCards();
                List<String> used = sites.stream()
                        .filter(s -> commitments.values().stream().anyMatch(f -> f.containsKey(s))).toList();
                if (used.isEmpty()) {
                    tokens.add(new Discovery(k, l, null));
                } else {
                    for (String site : used)
                        tokens.add(new Discovery(k, l, site));
                }
            });
        }
        return new Opening(
            List.copyOf(placements),
            Map.copyOf(bonus),
            Map.copyOf(tanks),
            Map.copyOf(starredTanks),
            techTokensEnabled ? Map.copyOf(techOwners) : Map.of(),
            List.copyOf(tokens),
            ecazAlly
        );
    }

    private static class Draft {
        int page;
        Map<String, Integer> allocation = new LinkedHashMap<>();
        String recipient;
        String terrorTarget;
        Integer location;
        List<Integer> selected = new ArrayList<>();
        Map<String, List<Integer>> shares = new LinkedHashMap<>();
        Map<Integer, List<Integer>> orders = new LinkedHashMap<>();
    }

    private record ButtonAction(String label, String command, int value) {}
    private record Menu(String token, List<ButtonAction> buttons) {}
    private static class ChoicePage {
        final String token = UUID.randomUUID().toString();
        final List<ButtonAction> actions = new ArrayList<>();
        final List<DuneChoice> buttons = new ArrayList<>();

        void add(String style, String label, String command, int value) {
            add(style, label, command, value, null);
        }

        void add(String style, String label, String command, int value, String emoji) {
            String id = PREFIX + token + ":" + buttons.size();
            buttons.add(new DuneChoice(style, id, label, emoji, false));
            actions.add(new ButtonAction(label, command, value));
        }
    }

    private static class HarvestChoices {
        private final List<ChoicePage> pages = new ArrayList<>();

        void add(String label, String command, int value) {
            add("primary", label, command, value);
        }

        void add(String style, String label, String command, int value) {
            add(style, label, command, value, null);
        }

        void add(String style, String label, String command, int value, String emoji) {
            if (pages.isEmpty() || pages.getLast().buttons.size() == PAGE)
                pages.add(new ChoicePage());
            pages.getLast().add(style, label, command, value, emoji);
        }

        ChoicePage selectPage(Draft draft) {
            draft.page = Math.clamp(draft.page, 0, pages.size() - 1);
            ChoicePage page = pages.get(draft.page);
            if (draft.page > 0)
                page.add("primary", "Previous", "page", draft.page - 1);
            if (draft.page < pages.size() - 1)
                page.add("primary", "Next", "page", draft.page + 1);
            return page;
        }
    }

    private final Map<String, Menu> menus = new HashMap<>();
    private final Map<String, Draft> drafts = new HashMap<>();
    private static final int PAGE = 18;
    public static final String PREFIX = "spiceharvest-";
    private String proposer, partner;
    private boolean blind;
    private List<Integer> offered, requested;

    public static String title(Access card) {
        if (card.troops() == 0)
            return card.name();
        return card.troops() + (card.troops() == 1 ? " troop" : " troops");
    }

    private String cardTitle(String owner, int id) {
        return hands.get(owner).stream()
                .filter(c -> c.id() == id)
                .map(SpiceHarvest::title)
                .findFirst().orElse("Unavailable card");
    }

    private String cardTitles(String owner, List<Integer> ids) {
        StringJoiner titles = new StringJoiner(", ");
        for (int id : ids)
            titles.add(cardTitle(owner, id));
        return titles.setEmptyValue("None").toString();
    }

    private String commitmentSummary(String actor, Draft draft) {
        StringJoiner summary = new StringJoiner("; ");
        draft.orders.forEach((site, troops) -> summary.add(cardTitle(actor, site) + ": " + cardTitles(actor, troops)));
        return summary.setEmptyValue("None").toString();
    }

    private String describe(String owner, List<Integer> ids) {
        return blind ? ids.size() + " face-down card(s)" : cardTitles(owner, ids);
    }

    public void resend(Game game, String actor) throws InvalidGameStateException {
        updateTokenVariants(game);
        check(menus.containsKey(actor), "You have no pending Spice Harvest menu.");
        show(game, actor, true);
    }

    private void prompt(Game game) {
        switch (step) {
            case FIRST_MANAGER -> {
                publish(game, "**Spice Harvest**\nBid to be the first Harvest Manager.");
                game.getGameActions().publish("You may now submit bids to be the first Harvest Manager. " + game.getGameRoleMention());
            }
            case REPORT -> publish(game, "**" + HARVEST_NAMES.get(round - 1) + " Harvest**\nManager " + emoji(game, manager));
            case AUCTION -> {
                if (refreshAllPanels) {
                    refreshBidPanels(game);
                    refreshAllPanels = false;
                }
                Faction current = game.getFaction(bidder);
                current.setUpdated(UpdateType.MISC_BACK_OF_SHIELD);
                publishBidOrder(game, true);
                if (has("Atreides") && !sawCard && !menus.containsKey("Atreides"))
                    show(game, "Atreides");
                return;
            }
            case VOTE -> {
                publish(game, "**CHOAM Meeting**\nVote on the accuracy of the Manager's Report.");
                game.getGameActions().publish("You may now vote on the accuracy of the Manager's report. " + game.getGameRoleMention());
            }
            case COMMIT -> publish(game, "**Placement** \n Commit your Access cards privately. Uncommitted troop Access cards will automatically sell for " + spice(1) + " per troop. In addition, you will gain your starting " + Emojis.SPICE + ".");
            case COLLECT -> publish(game, "**Collection** \n Resolve remaining collection choices.");
            case TRADING -> publish(game, "Trade Access cards, then confirm when finished.");
            default -> {}
        }
        for (String actor : waitingFor())
            show(game, actor, true);
        if (step == Step.REPORT && guildCanOffer())
            show(game, "Guild", true);
    }

    private void numbers(HarvestChoices choices, String command, int min, int max) {
        for (int amount = min; amount <= max; amount++)
            choices.add(String.valueOf(amount), command, amount);
    }

    private void players(Game game, HarvestChoices choices, String actor, String command) {
        for (int seatIndex = 0; seatIndex < seats.size(); seatIndex++) {
            String name = seats.get(seatIndex);
            if (name.equals(actor) || (command.equals("peek") && name.equals(manager)))
                continue;
            if (command.startsWith("offer") && (ready.contains(name) || hands.get(name).isEmpty()
                    || actor.equals("Ecaz") && name.equals(ecazAlly)
                    || name.equals("Ecaz") && actor.equals(ecazAlly))) continue;
            if (command.equals("give") || command.equals("peek")) {
                String label = command.equals("peek") ? "See Shares" : " shares";
                choices.add("primary", label, command, seatIndex, emoji(game, name));
                continue;
            }
            String prefix = switch (command) {
                case "offerBlind" -> "Blind trade: ";
                case "offer" -> "Verified trade: ";
                default -> "";
            };
            choices.add(prefix + name, command, seatIndex);
        }
    }

    private void selectable(HarvestChoices choices, Draft draft, Access card) {
        choices.add((draft.selected.contains(card.id()) ? "✓ " : "") + title(card), "toggle", card.id());
    }

    private void show(Game game, String actor) {
        show(game, actor, false);
    }

    private void show(Game game, String actor, boolean notifyPlayer) {
        Draft draft = drafts.computeIfAbsent(actor, k -> new Draft());
        HarvestChoices choices = new HarvestChoices();
        String text = switch (step) {
            case FIRST_MANAGER -> {
                numbers(choices, "manager", 0, 10);
                yield "How much " + Emojis.SPICE + " will you bid to be the first Manager?";
            }
            case REPORT -> {
                if (!actor.equals(manager)) {
                    numbers(choices, "price", 4, 8);
                    yield "Offer the Manager a second " + Emojis.SPICE + " draw. Choose the price:";
                }
                if (guildPrice != null && !extraDraw && game.getFaction(actor).getSpice() >= guildPrice)
                    choices.add("Buy second draw for " + guildPrice, "buy", guildPrice);
                numbers(choices, "announce", 0, actual);
                String instruction = guildCanOffer()
                        ? "Announce an amount, or wait for an offer from " + emoji(game, "Guild") + "."
                        : "Announce an amount.";
                yield spice(actual) + " was harvested. " + instruction;
            }
            case SHARES -> {
                List<Integer> available = availableShares(draft);
                if (draft.recipient == null) {
                    players(game, choices, actor, "give");
                    if (draft.shares.size() == seats.size() - 1)
                        choices.add("success", "Submit shares", "submit", 0);
                    choices.add("secondary", "Start over", "reset", 0);
                } else {
                    for (int cardValue : new LinkedHashSet<>(available))
                        choices.add("Add " + cardValue, "share", cardValue);
                    boolean hasShares = !draft.shares.getOrDefault(draft.recipient, List.of()).isEmpty();
                    choices.add(hasShares ? "success" : "secondary", "Done", "back", 0);
                    choices.add("danger", "Clear", "clear", 0);
                }
                String availableText = available.isEmpty() ? "None"
                        : String.join(", ", available.stream().map(String::valueOf).toList());
                yield "Announced Harvest " + spice(announced) + ". Shares: " + shareSummary(game, draft.shares)
                        + "\nAvailable Shares: " + availableText
                        + (draft.recipient == null ? "" : "\nAdding cards for " + emoji(game, draft.recipient));
            }
            case VOTE, SPINNETTE_VOTE -> {
                choices.add("success", "Yes", "vote", 1);
                choices.add("danger", "No", "vote", 0);
                if (step == Step.SPINNETTE_VOTE)
                    choices.add("Abstain", "abstain", 0);
                if ("Atreides".equals(actor) && !sawShares)
                    players(game, choices, actor, "peek");
                List<String> offered = shares.get(actor).stream().map(String::valueOf).toList();
                String offer = offered.size() == 1
                    ? "a share of " + offered.getFirst()
                    : "shares of " + String.join(", ", offered.subList(0, offered.size() - 1)) + " and " + offered.getLast();
                String previousVotes = step == Step.SPINNETTE_VOTE && !votes.isEmpty()
                        ? "Other votes: " + voteSummary(game) + ".\n" : "";
                yield previousVotes + "You've been offered " + offer + " " + Emojis.SPICE + ". Accept the Manager's report of " + spice(announced) + "?";
            }
            case PROPOSE_SPLIT -> {
                int remaining = excessSpice - draft.allocation.values().stream().mapToInt(Integer::intValue).sum();
                if (remaining > 0) {
                    for (int index = 0; index < seats.size(); index++)
                        if (Boolean.FALSE.equals(votes.get(seats.get(index))))
                            choices.add("+1 to " + seats.get(index), "allocate", index);
                } else {
                    choices.add("Propose split", "propose-split", 0);
                }
                if (!draft.allocation.isEmpty())
                    choices.add("secondary", "Start over", "reset", 0);
                choices.add("Return excess to reserves", "return-excess", 0);
                yield "Allocate " + spice(remaining) + " more to No voters. Your proposal: " + factionAmounts(game, draft.allocation, true)
                        + ". Submitting counts as your approval.";
            }
            case APPROVE_SPLIT -> {
                choices.add("Approve split", "approve-split", 0);
                choices.add("Return excess to reserves", "return-excess", 0);
                yield emoji(game, splitProposer()) + " proposes this split of the extra " + spice(excessSpice) + ": "
                        + factionAmounts(game, proposedSplit, true) + ". All No voters must agree.";
            }
            case HARKONNEN -> {
                choices.add("success", "Remain Manager", "stay", 1);
                choices.add("danger", "Step down", "stay", 0);
                yield "You lost the pot and the Landsraad demand you step down as Manager. Will you ignore them?";
            }
            case RICHESE -> {
                choices.add("Pass", "swap", 0);
                for (Access card : hands.get(actor))
                    choices.add(title(card), "swap", card.id());
                yield "Swap a card for a random face-down card?";
            }
            case IX -> {
                for (Access card : auctionCards) {
                    choices.add("Top: " + title(card), "top", card.id());
                    choices.add("Bottom: " + title(card), "bottom", card.id());
                }
                yield "Select an Access card to return to the deck.";
            }
            case AUCTION -> {
                if ("Atreides".equals(actor) && !sawCard)
                    choices.add("Inspect Access card", "inspect", 0);
                yield auctionLabel() + " — Inspect this Access card? Once per round.";
            }
            case ECAZ -> {
                players(game, choices, actor, "ally");
                choices.add("Skip alliance", "ally", -1);
                yield "Offer an alliance before trading?";
            }
            case ALLIANCE -> {
                choices.add("Accept", "answer", 1);
                choices.add("Decline", "answer", 0);
                yield "Ally with " + emoji(game, "Ecaz") + "? Allies cannot trade cards with each other.";
            }
            case TRADING -> tradeMenu(game, choices, actor, draft);
            case COMMIT -> {
                Set<Integer> used = new HashSet<>();
                draft.orders.values().forEach(used::addAll);
                for (Access card : hands.get(actor)) {
                    if (draft.location == null && available(card.name()) && !draft.orders.containsKey(card.id()))
                        choices.add(title(card), "site", card.id());
                    if (draft.location != null && card.troops() > 0 && !used.contains(card.id()))
                        selectable(choices, draft, card);
                }
                if (draft.location == null) {
                    if (actor.equals("Moritani") && hands.get(actor).stream().anyMatch(c -> TERROR_CARD.equals(c.name()))
                            && !game.getMoritaniFaction().getTerrorTokens().isEmpty()) {
                        for (int index = 0; index < STRONGHOLDS.size(); index++)
                            choices.add("Terror Token: " + STRONGHOLDS.get(index), "terror-site", index);
                        if (draft.terrorTarget != null)
                            choices.add("Clear Terror Token", "terror-site", -1);
                    }
                    choices.add("Lock commitments", "commit", 0);
                    choices.add("secondary", "Start over", "reset", 0);
                } else {
                    if (!draft.selected.isEmpty())
                        choices.add("Assign troops", "assign", 0);
                    choices.add("Back", "back", 0);
                }
                int total = hands.get(actor).stream()
                    .filter(c -> used.contains(c.id()) || draft.selected.contains(c.id()))
                    .mapToInt(Access::troops).sum();
                String locations = actor.equals("Iduali") ? idualiLocations + "\n" : "";
                String hand = hands.get(actor).stream().map(SpiceHarvest::title).toList().toString();
                String terror = actor.equals("Moritani")
                        ? "\nTerror Token: " + (draft.terrorTarget == null ? "not committed" : draft.terrorTarget)
                        + ". Choose the token privately after placements are revealed." : "";
                yield locations + "Access cards: " + hand + terror +
                        "\nUncommitted troop cards sell automatically for " + spice(1) + " per troop." +
                        "\nCommitments: " + commitmentSummary(actor, draft) +
                        ". Troops: " + total + "/" + Math.min(20, capacity.get(actor)) +
                        (draft.location == null ? ". Choose a site or lock (empty is allowed)." : ". Select troop cards for " + cardTitle(actor, draft.location));
            }
            case COLLECT -> {
                for (Access card : hands.get(actor)) {
                    if (canCollect(card))
                        selectable(choices, draft, card);
                }
                choices.add("Finish collection", "collect", 0);
                yield "Select Tech Tokens to claim. Selected: " + cardTitles(actor, draft.selected);
            }
            case TERROR_TOKEN -> {
                List<String> tokens = game.getMoritaniFaction().getTerrorTokens();
                for (int index = 0; index < tokens.size(); index++)
                    choices.add(tokens.get(index), "terror-token", index);
                yield "Which Terror Token will you place in " + terrorTarget + "?";
            }
            case PLACE -> {
                Placement placement = pending.getFirst();
                numbers(choices, "place", minimumStars(placement), maximumStars(placement));
                yield "Placing " + placement.troops() + " in " + placement.location() + ". How many should be starred?";
            }
            default -> throw new IllegalStateException("No prompt for " + step);
        };

        if (notifyPlayer)
            text += (step == Step.SHARES ? "\n" : " ") + game.getFaction(actor).getPlayer();

        if (choices.pages.isEmpty()) {
            menus.remove(actor);
            tell(game, actor, text);
            return;
        }
        ChoicePage page = choices.selectPage(draft);
        menus.put(actor, new Menu(page.token, page.actions));
        game.getFaction(actor).getChat().publish(text, page.buttons);
    }

    private String tradeMenu(Game game, HarvestChoices choices, String actor, Draft draft) {
        if (proposer == null) {
            for (Access card : hands.get(actor))
                selectable(choices, draft, card);
            if (!draft.selected.isEmpty()) {
                players(game, choices, actor, "offer");
                players(game, choices, actor, "offerBlind");
            }
            choices.add("Finished trading", "done", 0);
            return "Select your cards, then a trade partner and trade type. Selected: " + cardTitles(actor, draft.selected);
        }
        if (!actor.equals(proposer) && !actor.equals(partner))
            return "Another trade is pending. Your menu will reopen when it closes.";
        choices.add("Cancel trade", "cancel", 0);
        if (actor.equals(partner) && requested == null) {
            for (Access card : hands.get(actor))
                selectable(choices, draft, card);
            if (!draft.selected.isEmpty())
                choices.add("Offer in return", "counter", 0);
            return emoji(game, proposer) + " offers " + describe(proposer, offered) + ". Select cards in return: " + cardTitles(actor, draft.selected);
        }
        if (actor.equals(proposer) && requested != null) {
            choices.add("Accept trade", "accept", 0);
            return "Give " + cardTitles(actor, offered) + " to " + emoji(game, partner) + " for " + describe(partner, requested) + "?";
        }
        return "Waiting for the other player to respond.";
    }

    private void refreshTrade(Game game) {
        menus.clear();
        if (proposer != null) {
            show(game, proposer);
            show(game, partner, true);
        } else {
            for (String actor : waitingFor())
                show(game, actor);
        }
    }

    private void closeTrade(Game game) {
        proposer = partner = null;
        offered = requested = null;
        drafts.clear();
        refreshTrade(game);
    }

    public String choose(Game game, String actor, String token, int index) throws InvalidGameStateException {
        updateTokenVariants(game);
        Menu menu = menus.get(actor);
        check(menu != null && menu.token().equals(token) && index >= 0 && index < menu.buttons().size(),
                "That Spice Harvest choice expired or belongs to another faction.");
        ButtonAction action = menu.buttons().get(index);
        Draft draft = drafts.get(actor);
        int value = action.value();
        String reply = switch (action.command()) {
            case "manager" -> "You bid " + spice(value) + " for First Manager.";
            case "price" -> "You offered the Manager an additional Harvest draw for " + spice(value) + ".";
            case "buy" -> "You bought a second Harvest draw for " + spice(value) + ".";
            case "announce" -> "You reported a harvest of " + spice(value) + ".";
            case "give" -> "You selected " + emoji(game, seats.get(value)) + " to receive shares.";
            case "share" -> "You added a share of " + spice(value) + " for " + emoji(game, draft.recipient) + ".";
            case "clear" -> "You cleared the shares for " + emoji(game, draft.recipient) + ".";
            case "submit" -> "Shares submitted.";
            case "vote" -> value == 1 ? "You voted to accept the Manager's report." : "You voted to reject the Manager's report.";
            case "abstain" -> "You abstained from voting on the Manager's report.";
            case "allocate" -> "You allocated " + spice(1) + " to " + emoji(game, seats.get(value)) + ".";
            case "propose-split" -> "You proposed a split.";
            case "approve-split" -> "You approved the split.";
            case "return-excess" -> "You chose to return the excess to the reserves.";
            case "stay" -> value == 1 ? "You chose to remain Manager." : "You will step down as Manager.";
            case "swap" -> value == 0 ? "You passed on the swap." : "You swapped an Access card.";
            case "ally" -> value < 0 ? "You skipped the alliance." : "You offered an alliance to " + emoji(game, seats.get(value)) + ".";
            case "answer" -> value == 1 ? "You accepted the alliance." : "You declined the alliance.";
            case "toggle" -> (draft.selected.contains(value) ? "You deselected " : "You selected ") + title(card(actor, value)) + ".";
            case "counter" -> "You sent a counteroffer.";
            case "commit" -> "You locked your commitments.";
            case "collect" -> "You finished collection.";
            case "place" -> "You chose " + value + " starred forces.";
            case "reset" -> "You reset your selections.";
            case "page" -> "Showing page " + (value + 1) + ".";
            default -> "You selected " + action.label() + ".";
        };
        boolean reopen = true;
        switch (action.command()) {
            case "page" -> draft.page = value;
            case "reset" -> drafts.remove(actor);
            case "manager" -> {
                bidForManager(game, actor, value);
                reopen = false;
            }
            case "price" -> {
                offerExtraDraw(game, actor, value);
                show(game, manager, true);
                reopen = false;
            }
            case "buy" -> {
                buyExtraDraw(game, actor, value);
                menus.remove("Guild");
                reopen = false;
            }
            case "announce" -> announce(game, actor, value);
            case "give" -> draft.recipient = seats.get(value);
            case "share" -> draft.shares.computeIfAbsent(draft.recipient, k -> new ArrayList<>()).add(value);
            case "clear" -> draft.shares.remove(draft.recipient);
            case "back" -> {
                draft.recipient = null;
                draft.location = null;
                draft.selected.clear();
            }
            case "submit" -> {
                distribute(actor, draft.shares);
                StringJoiner summary = new StringJoiner("\n");
                for (String name : seats) {
                    if (name.equals(manager))
                        continue;
                    int count = shares.get(name).size();
                    summary.add(emoji(game, name) + " receives " + count + (count == 1 ? " Share" : " Shares"));
                }
                publish(game, summary.toString());
                reopen = false;
            }
            case "peek" -> {
                String name = seats.get(value);
                List<Integer> inspected = inspectShares(actor, name);
                reply = "You predict " + emoji(game, name) + " will recieve "
                        + String.join(" + ", inspected.stream().map(String::valueOf).toList()) + " " + Emojis.SPICE + ".";
            }
            case "vote" -> {
                vote(actor, round, value == 1);
                reopen = false;
            }
            case "abstain" -> {
                abstain(actor, round);
                reopen = false;
            }
            case "allocate" -> draft.allocation.merge(seats.get(value), 1, Integer::sum);
            case "propose-split" -> {
                proposeSplit(actor, draft.allocation);
                reopen = false;
            }
            case "approve-split", "return-excess" -> {
                decideSplit(game, actor, action.command().equals("approve-split"));
                reopen = false;
            }
            case "stay" -> useReprieve(game, actor, value == 1);
            case "swap" -> {
                richeseSwap(actor, value == 0 ? null : value);
                game.getFaction(actor).setUpdated(UpdateType.MISC_BACK_OF_SHIELD);
                if (value != 0)
                    reply = "You received " + title(hands.get(actor).getLast()) + ".";
            }
            case "top", "bottom" -> ixReturn(actor, value, action.command().equals("top"));
            case "inspect" -> {
                reply = "You predict " + title(inspectCard(actor)) + " Access card is up for bid (" + auctionLabel() + ").";
                reopen = false;
            }
            case "ally" -> offerAlliance(actor, value < 0 ? null : seats.get(value));
            case "answer" -> answerAlliance(game, actor, value == 1);
            case "toggle" -> {
                if (!draft.selected.remove(Integer.valueOf(value)))
                    draft.selected.add(value);
            }
            case "offer", "offerBlind" -> {
                if (ready.contains(seats.get(value))) {
                    show(game, actor);
                    return "That partner has finished trading.";
                }
                check(proposer == null, "Another trade is pending.");
                proposer = actor;
                partner = seats.get(value);
                blind = action.command().equals("offerBlind");
                offered = new ArrayList<>(draft.selected);
                drafts.clear();
                refreshTrade(game);
                return "You offered a trade to " + emoji(game, partner) + ".";
            }
            case "counter" -> {
                requested = new ArrayList<>(draft.selected);
                show(game, proposer, true);
            }
            case "accept" -> {
                trade(game, proposer, offered, partner, requested);
                closeTrade(game);
                return "You accepted the trade.";
            }
            case "cancel" -> {
                closeTrade(game);
                return "You canceled the trade.";
            }
            case "done" -> {
                finishTrading(actor);
                menus.remove(actor);
                return "You finished trading.";
            }
            case "site" -> draft.location = value;
            case "assign" -> {
                int sum = 0;
                for (List<Integer> ids : draft.orders.values())
                    for (int id : ids)
                        sum += card(actor, id).troops();
                for (int id : draft.selected)
                    sum += card(actor, id).troops();
                check(sum <= Math.min(20, capacity.get(actor)), "Too many troops. Please deselect an Access card.");
                draft.orders.put(draft.location, new ArrayList<>(draft.selected));
                draft.location = null;
                draft.selected.clear();
            }
            case "commit" -> {
                int previousCount = hands.get(actor).size();
                commit(actor, draft.orders, draft.terrorTarget);
                updateAccessDisplays(game.getFaction(actor), hands.get(actor).size() != previousCount);
                reopen = false;
            }
            case "terror-site" -> draft.terrorTarget = value < 0 ? null : STRONGHOLDS.get(value);
            case "terror-token" -> {
                placeTerrorToken(game, actor, action);
                reopen = false;
            }
            case "collect" -> {
                collect(game, actor, draft.selected);
                reopen = false;
            }
            case "place" -> chooseStarred(game, actor, value);
            default -> throw new InvalidGameStateException("Unknown Spice Harvest choice.");
        }
        if (menus.remove(actor) != null && reopen) {
            if (!action.command().equals("page") && !action.command().equals("toggle"))
                draft.page = 0;
            show(game, actor);
        }
        return reply;
    }
}
