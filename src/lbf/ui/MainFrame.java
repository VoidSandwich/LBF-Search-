package lbf.ui;

import lbf.algorithm.LevyFlightStrategy;
import lbf.algorithm.MarkovStrategy;
import lbf.algorithm.RandomSearchStrategy;
import lbf.algorithm.SearchStrategy;
import lbf.engine.SimulationEngine;
import lbf.model.Agent;
import lbf.model.Item;
import lbf.model.World;
import lbf.model.WorldConfig;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.text.DecimalFormat;
import java.util.Random;

@SuppressWarnings("serial")
public final class MainFrame extends JFrame {
    private static final String RANDOM = "Случайный поиск";
    private static final String LEVY = "Полёты Леви";
    private static final String MARKOV = "Модель Маркова";

    private final JComboBox<String> strategyBox = new JComboBox<>(new String[]{RANDOM, LEVY, MARKOV});
    private final JSpinner widthSpinner = spinner(8, 3, 10);
    private final JSpinner heightSpinner = spinner(8, 3, 10);
    private final JSpinner agentSpinner = spinner(3, 1, 12);
    private final JSpinner itemSpinner = spinner(5, 1, 40);
    private final JSpinner minSkillSpinner = spinner(1, 1, 10);
    private final JSpinner maxSkillSpinner = spinner(3, 1, 10);
    private final JSpinner visibilitySpinner = spinner(3, 1, 10);
    private final JSpinner signalSpinner = spinner(4, 0, 10);
    private final javax.swing.JCheckBox forcedCooperationBox = new javax.swing.JCheckBox("Принудительное сотрудничество");

    private final JButton runButton = new JButton("▶ Запуск");
    private final JButton pauseButton = new JButton("Ⅱ Пауза");
    private final JButton stepButton = new JButton("Один шаг");
    private final JSlider speedSlider = new JSlider(1, 12, 5);
    private final JLabel speedLabel = new JLabel("5 шаг/с");
    private final JLabel statusLabel = new JLabel("Готово к запуску.");

    private final JLabel episodeValue = valueLabel();
    private final JLabel stepValue = valueLabel();
    private final JLabel itemsValue = valueLabel();
    private final JLabel rewardValue = valueLabel();
    private final JLabel attemptsValue = valueLabel();
    private final JLabel modelValue = valueLabel();
    private final JTextArea agentInfo = new JTextArea(9, 22);
    private final JTextArea eventInfo = new JTextArea(5, 22);

    private final SimulationEngine engine;
    private final SimulationPanel simulationPanel;
    private final Timer timer;

    public MainFrame() {
        super("Симуляция LBF");
        WorldConfig initialConfig = new WorldConfig(8, 8, 3, 5, 1, 3, 3, 4, false);
        engine = new SimulationEngine(initialConfig, new RandomSearchStrategy());
        simulationPanel = new SimulationPanel(engine);
        timer = new Timer(200, event -> advanceOneStep());
        timer.setCoalesce(true);

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 700));
        setSize(1220, 820);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));
        getContentPane().setBackground(new Color(246, 248, 250));

        add(buildTopControls(), BorderLayout.NORTH);
        add(buildMainArea(), BorderLayout.CENTER);
        add(buildBottomControls(), BorderLayout.SOUTH);

        bindActions();
        refreshStats();
    }

    private JPanel buildTopControls() {
        JPanel wrapper = new JPanel();
        wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS));
        wrapper.setBackground(Color.WHITE);
        wrapper.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(224, 229, 234)),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));

        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 3));
        row1.setBackground(Color.WHITE);
        row1.add(label("Алгоритм"));
        strategyBox.setPreferredSize(new Dimension(170, 28));
        row1.add(strategyBox);
        row1.add(separatorLabel());
        row1.add(label("Ширина"));
        row1.add(widthSpinner);
        row1.add(label("Высота"));
        row1.add(heightSpinner);
        row1.add(label("Агентов"));
        row1.add(agentSpinner);
        row1.add(label("Предметов"));
        row1.add(itemSpinner);

        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 3));
        row2.setBackground(Color.WHITE);
        row2.add(label("Навык от"));
        row2.add(minSkillSpinner);
        row2.add(label("до"));
        row2.add(maxSkillSpinner);
        row2.add(label("Видимость"));
        row2.add(visibilitySpinner);
        row2.add(label("Радиус сигнала"));
        row2.add(signalSpinner);
        row2.add(forcedCooperationBox);

        JPanel row3 = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 3));
        row3.setBackground(Color.WHITE);
        JButton randomButton = new JButton("Создать случайное поле");
        JButton createButton = new JButton("Создать поле по размерам");
        JButton resetModelButton = new JButton("Сбросить опыт Маркова");
        row3.add(randomButton);
        row3.add(createButton);
        row3.add(resetModelButton);

        randomButton.addActionListener(event -> createRandomField());
        createButton.addActionListener(event -> createConfiguredField());
        resetModelButton.addActionListener(event -> resetMarkovExperience());

        wrapper.add(row1);
        wrapper.add(row2);
        wrapper.add(row3);
        return wrapper;
    }

    private JPanel buildMainArea() {
        JPanel boardContainer = new JPanel(new BorderLayout());
        boardContainer.setBackground(Color.WHITE);
        boardContainer.setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 4));
        boardContainer.add(simulationPanel, BorderLayout.CENTER);

        JPanel side = buildSidePanel();
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, boardContainer, side);
        split.setResizeWeight(0.76);
        split.setDividerLocation(880);
        split.setBorder(null);
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.add(split, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel buildSidePanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(new Color(250, 251, 252));
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(224, 229, 234)),
                BorderFactory.createEmptyBorder(13, 13, 12, 13)));
        panel.setPreferredSize(new Dimension(340, 600));

        panel.add(sectionTitle("Текущий эпизод"));
        JPanel stats = new JPanel(new GridLayout(5, 2, 6, 8));
        stats.setOpaque(false);
        stats.add(label("Эпизод")); stats.add(episodeValue);
        stats.add(label("Шаг")); stats.add(stepValue);
        stats.add(label("Предметы")); stats.add(itemsValue);
        stats.add(label("Награда")); stats.add(rewardValue);
        stats.add(label("Сборы / ошибки")); stats.add(attemptsValue);
        panel.add(stats);
        panel.add(Box.createVerticalStrut(14));

        panel.add(sectionTitle("Агенты"));
        agentInfo.setEditable(false);
        agentInfo.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        agentInfo.setBackground(Color.WHITE);
        agentInfo.setBorder(BorderFactory.createEmptyBorder(7, 7, 7, 7));
        agentInfo.setLineWrap(true);
        agentInfo.setWrapStyleWord(true);
        JScrollPane agentScroll = new JScrollPane(agentInfo);
        agentScroll.setPreferredSize(new Dimension(270, 155));
        panel.add(agentScroll);
        panel.add(Box.createVerticalStrut(13));

        panel.add(sectionTitle("Обучение модели Маркова"));
        modelValue.setVerticalAlignment(SwingConstants.TOP);
        modelValue.setBorder(BorderFactory.createEmptyBorder(2, 2, 5, 2));
        modelValue.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        panel.add(modelValue);
        panel.add(Box.createVerticalStrut(8));

        panel.add(sectionTitle("Последнее событие"));
        eventInfo.setEditable(false);
        eventInfo.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        eventInfo.setLineWrap(true);
        eventInfo.setWrapStyleWord(true);
        eventInfo.setBackground(Color.WHITE);
        eventInfo.setBorder(BorderFactory.createEmptyBorder(7, 7, 7, 7));
        JScrollPane eventScroll = new JScrollPane(eventInfo);
        eventScroll.setPreferredSize(new Dimension(270, 92));
        panel.add(eventScroll);
        panel.add(Box.createVerticalStrut(12));

        return panel;
    }

    private JPanel buildBottomControls() {
        JPanel bottom = new JPanel(new BorderLayout(12, 4));
        bottom.setBackground(Color.WHITE);
        bottom.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(224, 229, 234)),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        buttons.setBackground(Color.WHITE);
        runButton.setFocusPainted(false);
        pauseButton.setFocusPainted(false);
        stepButton.setFocusPainted(false);
        buttons.add(runButton);
        buttons.add(pauseButton);
        buttons.add(stepButton);

        JPanel speed = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        speed.setBackground(Color.WHITE);
        speed.add(label("Скорость демонстрации"));
        speedSlider.setPreferredSize(new Dimension(150, 25));
        speedSlider.setOpaque(false);
        speed.add(speedSlider);
        speed.add(speedLabel);

        bottom.add(buttons, BorderLayout.WEST);
        bottom.add(speed, BorderLayout.EAST);
        bottom.add(statusLabel, BorderLayout.SOUTH);
        return bottom;
    }

    private void bindActions() {
        runButton.addActionListener(event -> startSimulation());
        pauseButton.addActionListener(event -> pauseSimulation("Пауза."));
        stepButton.addActionListener(event -> {
            timer.stop();
            advanceOneStep();
            statusLabel.setText("Выполнен один шаг.");
        });
        speedSlider.addChangeListener(event -> {
            int speed = speedSlider.getValue();
            speedLabel.setText(speed + " шаг/с");
            timer.setDelay(Math.max(45, 1000 / speed));
        });
        strategyBox.addActionListener(event -> {
            String selected = (String) strategyBox.getSelectedItem();
            engine.setStrategy(createStrategy(selected));
            refreshStats();
        });
    }

    private void startSimulation() {
        timer.setDelay(Math.max(45, 1000 / speedSlider.getValue()));
        timer.start();
        statusLabel.setText("Симуляция выполняется: " + engine.getStrategy().getName());
    }

    private void pauseSimulation(String message) {
        timer.stop();
        statusLabel.setText(message);
    }

    private void advanceOneStep() {
        engine.step();
        simulationPanel.repaint();
        refreshStats();
    }

    private void createRandomField() {
        timer.stop();
        Random random = new Random();
        int width = 5 + random.nextInt(6);
        int height = 5 + random.nextInt(6);
        widthSpinner.setValue(width);
        heightSpinner.setValue(height);
        createFieldFromControls("Создано случайное поле " + width + "×" + height + ".");
    }

    private void createConfiguredField() {
        timer.stop();
        createFieldFromControls("Создано поле по заданным размерам.");
    }

    private void createFieldFromControls(String message) {
        WorldConfig config = readConfig();
        widthSpinner.setValue(config.getWidth());
        heightSpinner.setValue(config.getHeight());
        agentSpinner.setValue(config.getAgentCount());
        itemSpinner.setValue(config.getItemCount());
        minSkillSpinner.setValue(config.getMinAgentLevel());
        maxSkillSpinner.setValue(config.getMaxAgentLevel());
        engine.newEpisode(config);
        simulationPanel.repaint();
        refreshStats();
        statusLabel.setText(message + " Опыт Маркова сохранён.");
    }

    private WorldConfig readConfig() {
        int minSkill = (Integer) minSkillSpinner.getValue();
        int maxSkill = (Integer) maxSkillSpinner.getValue();
        return new WorldConfig(
                (Integer) widthSpinner.getValue(),
                (Integer) heightSpinner.getValue(),
                (Integer) agentSpinner.getValue(),
                (Integer) itemSpinner.getValue(),
                minSkill, maxSkill,
                (Integer) visibilitySpinner.getValue(),
                (Integer) signalSpinner.getValue(),
                forcedCooperationBox.isSelected());
    }

    private void resetMarkovExperience() {
        timer.stop();
        engine.resetMarkovExperience();
        refreshStats();
        statusLabel.setText("Опыт модели Маркова очищен. Текущее поле не изменено.");
    }

    private SearchStrategy createStrategy(String name) {
        if (LEVY.equals(name)) return new LevyFlightStrategy();
        if (MARKOV.equals(name)) return new MarkovStrategy();
        return new RandomSearchStrategy();
    }

    private void refreshStats() {
        World world = engine.getWorld();
        if (world == null) return;
        episodeValue.setText(Integer.toString(engine.getEpisodeNumber()));
        stepValue.setText(Long.toString(engine.getStepNumber()));
        itemsValue.setText((world.getConfig().getItemCount() - world.getRemainingItems())
                + " / " + world.getConfig().getItemCount());
        rewardValue.setText(new DecimalFormat("0.0000").format(engine.getEpisodeReward()));
        attemptsValue.setText(engine.getSuccessfulCollections() + " / " + engine.getFailedCollectionAttempts());

        StringBuilder agents = new StringBuilder();
        for (Agent agent : world.getAgents()) {
            Item target = world.getItemById(agent.getTargetItemId());
            agents.append("A").append(agent.getId())
                    .append("  ур.").append(agent.getLevel())
                    .append("  ( ").append(agent.getX() + 1).append(", ").append(agent.getY() + 1).append(" )")
                    .append("\n   действие: ").append(actionName(agent.getLastAction()))
                    .append("\n   награда: ").append(new DecimalFormat("0.0000").format(agent.getLastReward()))
                    .append("   всего: ").append(new DecimalFormat("0.0000").format(agent.getTotalReward()))
                    .append("\n   цель: ").append(target == null ? "нет" : "предмет #" + target.getId())
                    .append("\n\n");
        }
        agentInfo.setText(agents.toString());
        agentInfo.setCaretPosition(0);

        boolean markovSelected = MARKOV.equals(strategyBox.getSelectedItem());
        String modelText = "Опыт: " + engine.getMarkovModel().getExperienceCount()
                + " переходов\nСостояний: " + engine.getMarkovModel().getKnownStateCount()
                + "\nПар (состояние, действие): " + engine.getMarkovModel().getKnownTransitionCount()
                + "\n\n" + (markovSelected
                ? "Модель учится по переходам и наградам. Опыт остаётся доступен в следующих эпизодах."
                : "Обучение приостановлено. Выберите модель Маркова, чтобы продолжить.");
        modelValue.setText("<html><div style='width:235px'>" + modelText.replace("\n", "<br>") + "</div></html>");
        eventInfo.setText(engine.getLastEvent());
        eventInfo.setCaretPosition(0);

        if (!timer.isRunning()) {
            runButton.setEnabled(true);
        }
    }

    private static String actionName(lbf.model.Action action) {
        if (action == null) return "—";
        return switch (action) {
            case UP -> "вверх";
            case DOWN -> "вниз";
            case LEFT -> "влево";
            case RIGHT -> "вправо";
            case COLLECT -> "собирать";
            case NOOP -> "ничего";
        };
    }

    private static JSpinner spinner(int value, int min, int max) {
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(value, min, max, 1));
        spinner.setPreferredSize(new Dimension(58, 27));
        return spinner;
    }

    private static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        label.setForeground(new Color(63, 72, 81));
        return label;
    }

    private static JLabel separatorLabel() {
        JLabel label = new JLabel("│");
        label.setForeground(new Color(210, 216, 222));
        return label;
    }

    private static JLabel sectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        label.setForeground(new Color(45, 57, 69));
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 7, 0));
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private static JLabel valueLabel() {
        JLabel label = new JLabel("—");
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        label.setForeground(new Color(40, 100, 145));
        return label;
    }
}
