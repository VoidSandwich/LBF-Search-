package lbf.engine;

import lbf.algorithm.MarkovModel;
import lbf.algorithm.MarkovStrategy;
import lbf.algorithm.SearchStrategy;
import lbf.algorithm.StateEncoder;
import lbf.model.Action;
import lbf.model.Agent;
import lbf.model.Item;
import lbf.model.World;
import lbf.model.WorldConfig;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Coordinates simultaneous multi-agent LBF episodes. */
public final class SimulationEngine {
    public static final int EPISODE_HORIZON = 300;

    private final Random random = new Random();
    private final MarkovModel markovModel = new MarkovModel();

    private World world;
    private SearchStrategy strategy;
    private long stepNumber;
    private int episodeNumber;
    private int failedCollectionAttempts;
    private int successfulCollections;
    private double episodeReward;
    private String lastEvent = "Поле готово к запуску.";

    public SimulationEngine(WorldConfig config, SearchStrategy strategy) {
        this.strategy = strategy;
        newEpisode(config);
    }

    /** Manually creates a fresh episode without clearing learned Markov experience. */
    public void newEpisode(WorldConfig config) {
        world = World.random(config, random);
        episodeNumber++;
        resetEpisodeCounters();
        lastEvent = "Создано новое случайное поле. Опыт модели Маркова сохранён.";
    }

    private void resetEpisodeCounters() {
        stepNumber = 0;
        failedCollectionAttempts = 0;
        successfulCollections = 0;
        episodeReward = 0.0;
    }

    public void setStrategy(SearchStrategy strategy) {
        if (strategy != null) {
            this.strategy = strategy;
            lastEvent = "Выбран алгоритм: " + strategy.getName() + ".";
        }
    }

    /** Advances one tick and automatically starts a new random episode at its end. */
    public void step() {
        if (world == null || world.isFinished()) return;

        for (Agent agent : world.getAgents()) agent.clearLastReward();
        assignTargetsAndSignals();

        List<String> previousStates = new ArrayList<>();
        List<Action> actions = new ArrayList<>();
        for (Agent agent : world.getAgents()) {
            previousStates.add(StateEncoder.encode(agent, world));
            Action action = strategy.chooseAction(agent, world, markovModel, random);
            actions.add(action == null ? Action.NOOP : action);
        }

        world.moveAgents(actions);
        Map<Integer, Double> rewardsByAgent = resolveCollection(actions);
        stepNumber++;

        // Learn from the final transition before an episode reset can replace the world.
        if (strategy instanceof MarkovStrategy) {
            for (int i = 0; i < world.getAgents().size(); i++) {
                Agent agent = world.getAgents().get(i);
                double reward = rewardsByAgent.getOrDefault(agent.getId(), 0.0);
                String nextState = StateEncoder.encode(agent, world);
                markovModel.observe(previousStates.get(i), actions.get(i), reward, nextState, random);
            }
        }

        if (world.isFinished()) {
            finishAndStartNextEpisode("Все предметы собраны");
        } else if (stepNumber >= EPISODE_HORIZON) {
            finishAndStartNextEpisode("Достигнуто временное ограничение эпизода");
        }
    }

    private void finishAndStartNextEpisode(String reason) {
        World completedWorld = world;
        WorldConfig config = completedWorld.getConfig();
        int completedEpisode = episodeNumber;
        int totalItems = config.getItemCount();
        int collectedItems = totalItems - completedWorld.getRemainingItems();
        int failedAttempts = failedCollectionAttempts;
        double totalReward = episodeReward;
        int completedSteps = (int) stepNumber;

        world = World.random(config, random);
        episodeNumber++;
        resetEpisodeCounters();

        DecimalFormat format = new DecimalFormat("0.0000");
        lastEvent = "Эпизод " + completedEpisode + " завершён: " + reason + ". "
                + "Собрано предметов: " + collectedItems + "/" + totalItems
                + "; шагов: " + completedSteps
                + "; неудачных попыток: " + failedAttempts
                + "; награда: " + format.format(totalReward)
                + ". Начат эпизод " + episodeNumber + "; уровни и позиции сгенерированы заново. "
                + "Опыт модели Маркова сохранён.";
    }

    private void assignTargetsAndSignals() {
        Map<Integer, Integer> initialTargets = new HashMap<>();
        for (Agent agent : world.getAgents()) {
            Item visible = world.nearestVisibleItem(agent);
            initialTargets.put(agent.getId(), visible == null ? -1 : visible.getId());
        }

        int signalRadius = world.getConfig().getSignalRadius();
        for (Agent receiver : world.getAgents()) {
            int selectedTarget = initialTargets.getOrDefault(receiver.getId(), -1);
            int bestSenderDistance = Integer.MAX_VALUE;
            boolean receivedCallFromAdjacentAgent = false;

            if (signalRadius > 0) {
                for (Agent sender : world.getAgents()) {
                    if (sender.getId() == receiver.getId()) continue;
                    int senderReceiverDistance = World.manhattan(
                            sender.getX(), sender.getY(), receiver.getX(), receiver.getY());
                    if (senderReceiverDistance > signalRadius) continue;

                    int targetId = initialTargets.getOrDefault(sender.getId(), -1);
                    Item target = world.getItemById(targetId);
                    if (target == null) continue;

                    boolean senderIsCalling = world.distanceTo(sender, target) <= 1;
                    if (senderIsCalling) {
                        if (!receivedCallFromAdjacentAgent || senderReceiverDistance < bestSenderDistance) {
                            selectedTarget = targetId;
                            bestSenderDistance = senderReceiverDistance;
                            receivedCallFromAdjacentAgent = true;
                        }
                    } else if (!receivedCallFromAdjacentAgent && senderReceiverDistance < bestSenderDistance) {
                        selectedTarget = targetId;
                        bestSenderDistance = senderReceiverDistance;
                    }
                }
            }
            receiver.setTargetItemId(selectedTarget);
        }
    }

    private Map<Integer, Double> resolveCollection(List<Action> actions) {
        Map<Integer, Double> rewards = new HashMap<>();
        List<Item> collected = new ArrayList<>();
        boolean anySuccess = false;

        for (Item item : world.getItems()) {
            List<Agent> participants = new ArrayList<>();
            int skillSum = 0;
            for (int i = 0; i < world.getAgents().size(); i++) {
                Agent agent = world.getAgents().get(i);
                Action action = i < actions.size() ? actions.get(i) : Action.NOOP;
                if (action == Action.COLLECT && agent.getTargetItemId() == item.getId()
                        && world.distanceTo(agent, item) == 1) {
                    participants.add(agent);
                    skillSum += agent.getLevel();
                }
            }

            if (participants.isEmpty()) continue;

            boolean allAgentsParticipate = participants.size() == world.getAgents().size();
            boolean cooperationCondition = !world.getConfig().isForcedCooperation() || allAgentsParticipate;
            if (skillSum >= item.getLevel() && cooperationCondition) {
                collected.add(item);
                anySuccess = true;
                double denominator = (double) world.getTotalInitialItemLevel() * skillSum;
                if (denominator <= 0.0) denominator = 1.0;

                for (Agent participant : participants) {
                    double reward = item.getLevel() * (double) participant.getLevel() / denominator;
                    participant.setLastReward(reward);
                    rewards.merge(participant.getId(), reward, Double::sum);
                    episodeReward += reward;
                }
                successfulCollections++;
                lastEvent = "Предмет #" + item.getId() + " (уровень " + item.getLevel()
                        + ") собран агентами " + participantIds(participants) + ".";
            } else {
                failedCollectionAttempts++;
                lastEvent = "Попытка сбора предмета #" + item.getId()
                        + " не удалась: нужно больше навыка или участников.";
            }
        }

        for (Item item : collected) world.removeItem(item);
        if (!anySuccess && !world.isFinished() && stepNumber % 12 == 0) {
            lastEvent = "Агенты исследуют поле; награда начисляется только за успешный сбор.";
        }
        return rewards;
    }

    private String participantIds(List<Agent> participants) {
        StringBuilder builder = new StringBuilder();
        for (Agent agent : participants) {
            if (builder.length() > 0) builder.append(", ");
            builder.append("A").append(agent.getId());
        }
        return builder.toString();
    }

    public void resetMarkovExperience() {
        markovModel.reset();
        lastEvent = "Опыт модели Маркова сброшен.";
    }

    public World getWorld() { return world; }
    public SearchStrategy getStrategy() { return strategy; }
    public MarkovModel getMarkovModel() { return markovModel; }
    public long getStepNumber() { return stepNumber; }
    public int getEpisodeNumber() { return episodeNumber; }
    public int getFailedCollectionAttempts() { return failedCollectionAttempts; }
    public int getSuccessfulCollections() { return successfulCollections; }
    public double getEpisodeReward() { return episodeReward; }
    public String getLastEvent() { return lastEvent; }
}
