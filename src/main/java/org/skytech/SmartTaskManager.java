package org.skytech;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import org.json.*;


public class SmartTaskManager extends JFrame {
    private static final String GEMINI_API_KEY = "your api key";
    private static final String GEMINI_API_URL = "https://aistudio.google.com/prompts/new_chat?model=gemini-3";

    private DefaultListModel<Task> taskListModel;
    private JList<Task> taskList;
    private JTextArea aiInsightsArea;
    private JTextField taskInputField;
    private JComboBox<Priority> priorityCombo;
    private List<Task> completedTasks;

    enum Priority {
        LOW("Low", new Color(76, 175, 80)),
        MEDIUM("Medium", new Color(255, 193, 7)),
        HIGH("High", new Color(244, 67, 54)),
        URGENT("Urgent", new Color(156, 39, 176));

        final String label;
        final Color color;

        Priority(String label, Color color) {
            this.label = label;
            this.color = color;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    static class Task {
        String description;
        Priority priority;
        LocalDateTime created;
        LocalDateTime dueDate;
        boolean completed;
        String aiSuggestion;

        Task(String description, Priority priority) {
            this.description = description;
            this.priority = priority;
            this.created = LocalDateTime.now();
            this.completed = false;
        }

        @Override
        public String toString() {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MMM dd, HH:mm");
            String dueStr = dueDate != null ? " [Due: " + dueDate.format(formatter) + "]" : "";
            return String.format("[%s] %s%s", priority.label, description, dueStr);
        }
    }

    public SmartTaskManager() {
        super("Smart Task Manager - AI-Powered Productivity");
        taskListModel = new DefaultListModel<>();
        completedTasks = new ArrayList<>();
        initializeUI();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 700);
        setLocationRelativeTo(null);
    }

    private void initializeUI() {
        setLayout(new BorderLayout(10, 10));
        ((JPanel)getContentPane()).setBorder(new EmptyBorder(15, 15, 15, 15));

        // Top Panel - Input Section
        JPanel topPanel = createInputPanel();
        add(topPanel, BorderLayout.NORTH);

        // Center Panel - Task List and AI Insights
        JPanel centerPanel = new JPanel(new GridLayout(1, 2, 10, 0));
        centerPanel.add(createTaskListPanel());
        centerPanel.add(createAIInsightsPanel());
        add(centerPanel, BorderLayout.CENTER);

        // Bottom Panel - Action Buttons
        JPanel bottomPanel = createActionPanel();
        add(bottomPanel, BorderLayout.SOUTH);
    }

    private JPanel createInputPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(63, 81, 181), 2),
                "Add New Task",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font("Arial", Font.BOLD, 14),
                new Color(63, 81, 181)
        ));

        JPanel inputPanel = new JPanel(new BorderLayout(5, 5));

        taskInputField = new JTextField();
        taskInputField.setFont(new Font("Arial", Font.PLAIN, 14));
        taskInputField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.GRAY),
                BorderFactory.createEmptyBorder(5, 5, 5, 5)
        ));

        JPanel rightPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));

        JLabel priorityLabel = new JLabel("Priority:");
        priorityCombo = new JComboBox<>(Priority.values());
        priorityCombo.setFont(new Font("Arial", Font.PLAIN, 13));

        JButton addButton = createStyledButton("Add Task", new Color(76, 175, 80));
        addButton.addActionListener(e -> addTask());

        JButton aiSuggestButton = createStyledButton("AI Suggest Priority", new Color(33, 150, 243));
        aiSuggestButton.addActionListener(e -> suggestPriorityWithAI());

        taskInputField.addActionListener(e -> addTask());

        rightPanel.add(priorityLabel);
        rightPanel.add(priorityCombo);
        rightPanel.add(addButton);
        rightPanel.add(aiSuggestButton);

        inputPanel.add(taskInputField, BorderLayout.CENTER);
        inputPanel.add(rightPanel, BorderLayout.EAST);

        panel.add(inputPanel, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createTaskListPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(63, 81, 181), 2),
                "Active Tasks",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font("Arial", Font.BOLD, 14),
                new Color(63, 81, 181)
        ));

        taskList = new JList<>(taskListModel);
        taskList.setFont(new Font("Monospaced", Font.PLAIN, 13));
        taskList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        taskList.setCellRenderer(new TaskCellRenderer());

        JScrollPane scrollPane = new JScrollPane(taskList);
        scrollPane.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));

        panel.add(scrollPane, BorderLayout.CENTER);

        JPanel taskButtonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 5));

        JButton completeButton = createStyledButton("Complete", new Color(76, 175, 80));
        completeButton.addActionListener(e -> completeTask());

        JButton deleteButton = createStyledButton("Delete", new Color(244, 67, 54));
        deleteButton.addActionListener(e -> deleteTask());

        JButton analyzeButton = createStyledButton("AI Analyze Task", new Color(156, 39, 176));
        analyzeButton.addActionListener(e -> analyzeTaskWithAI());

        taskButtonPanel.add(completeButton);
        taskButtonPanel.add(deleteButton);
        taskButtonPanel.add(analyzeButton);

        panel.add(taskButtonPanel, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createAIInsightsPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(156, 39, 176), 2),
                "AI Insights & Suggestions",
                TitledBorder.LEFT,
                TitledBorder.TOP,
                new Font("Arial", Font.BOLD, 14),
                new Color(156, 39, 176)
        ));

        aiInsightsArea = new JTextArea();
        aiInsightsArea.setFont(new Font("Arial", Font.PLAIN, 13));
        aiInsightsArea.setLineWrap(true);
        aiInsightsArea.setWrapStyleWord(true);
        aiInsightsArea.setEditable(false);
        aiInsightsArea.setBackground(new Color(250, 250, 250));
        aiInsightsArea.setText("Welcome to Smart Task Manager!\n\n" +
                "This AI-powered productivity tool helps you:\n" +
                "• Prioritize tasks intelligently\n" +
                "• Get productivity insights\n" +
                "• Break down complex tasks\n" +
                "• Optimize your workflow\n\n" +
                "Add tasks and use AI features to boost your productivity!");

        JScrollPane scrollPane = new JScrollPane(aiInsightsArea);
        scrollPane.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));

        panel.add(scrollPane, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createActionPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));

        JButton productivityButton = createStyledButton("Get Productivity Tips", new Color(33, 150, 243));
        productivityButton.addActionListener(e -> getProductivityTips());

        JButton breakdownButton = createStyledButton("Break Down Complex Task", new Color(255, 152, 0));
        breakdownButton.addActionListener(e -> breakDownTask());

        JButton summaryButton = createStyledButton("Daily Summary", new Color(0, 150, 136));
        summaryButton.addActionListener(e -> getDailySummary());

        JButton clearButton = createStyledButton("Clear Completed", new Color(96, 125, 139));
        clearButton.addActionListener(e -> clearCompleted());

        panel.add(productivityButton);
        panel.add(breakdownButton);
        panel.add(summaryButton);
        panel.add(clearButton);

        return panel;
    }

    private JButton createStyledButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setFont(new Font("Arial", Font.BOLD, 12));
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setBorder(new EmptyBorder(8, 15, 8, 15));

        button.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                button.setBackground(color.darker());
            }
            public void mouseExited(MouseEvent e) {
                button.setBackground(color);
            }
        });

        return button;
    }

    private void addTask() {
        String description = taskInputField.getText().trim();
        if (!description.isEmpty()) {
            Priority priority = (Priority) priorityCombo.getSelectedItem();
            Task task = new Task(description, priority);
            taskListModel.addElement(task);
            taskInputField.setText("");
            taskInputField.requestFocus();

            aiInsightsArea.append("\n✓ Task added: " + description + " [" + priority + "]\n");
        }
    }

    private void completeTask() {
        int selectedIndex = taskList.getSelectedIndex();
        if (selectedIndex != -1) {
            Task task = taskListModel.getElementAt(selectedIndex);
            task.completed = true;
            completedTasks.add(task);
            taskListModel.remove(selectedIndex);

            aiInsightsArea.append("\n✓ Completed: " + task.description + "\n");

            if (taskListModel.isEmpty()) {
                aiInsightsArea.append("\n🎉 All tasks completed! Great work!\n");
            }
        } else {
            JOptionPane.showMessageDialog(this, "Please select a task to complete.");
        }
    }

    private void deleteTask() {
        int selectedIndex = taskList.getSelectedIndex();
        if (selectedIndex != -1) {
            Task task = taskListModel.remove(selectedIndex);
            aiInsightsArea.append("\n✗ Deleted: " + task.description + "\n");
        } else {
            JOptionPane.showMessageDialog(this, "Please select a task to delete.");
        }
    }

    private void clearCompleted() {
        completedTasks.clear();
        aiInsightsArea.append("\n✓ Completed tasks cleared.\n");
    }

    private void suggestPriorityWithAI() {
        String description = taskInputField.getText().trim();
        if (description.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a task description first.");
            return;
        }

        String prompt = String.format(
                "Analyze this task and suggest a priority level (LOW, MEDIUM, HIGH, or URGENT): '%s'\n\n" +
                        "Consider factors like urgency, importance, impact, and typical deadlines. " +
                        "Respond with ONLY the priority level in one word.", description
        );

        new SwingWorker<String, Void>() {
            protected String doInBackground() {
                return callGeminiAPI(prompt);
            }

            protected void done() {
                try {
                    String response = get().trim().toUpperCase();
                    Priority suggestedPriority = Priority.MEDIUM;

                    if (response.contains("URGENT")) suggestedPriority = Priority.URGENT;
                    else if (response.contains("HIGH")) suggestedPriority = Priority.HIGH;
                    else if (response.contains("MEDIUM")) suggestedPriority = Priority.MEDIUM;
                    else if (response.contains("LOW")) suggestedPriority = Priority.LOW;

                    priorityCombo.setSelectedItem(suggestedPriority);
                    aiInsightsArea.append("\n🤖 AI suggested priority: " + suggestedPriority + "\n");

                } catch (Exception e) {
                    aiInsightsArea.append("\n⚠ Error getting AI suggestion: " + e.getMessage() + "\n");
                }
            }
        }.execute();
    }

    private void analyzeTaskWithAI() {
        int selectedIndex = taskList.getSelectedIndex();
        if (selectedIndex == -1) {
            JOptionPane.showMessageDialog(this, "Please select a task to analyze.");
            return;
        }

        Task task = taskListModel.getElementAt(selectedIndex);
        String prompt = String.format(
                "Analyze this task and provide:\n" +
                        "1. Estimated time to complete\n" +
                        "2. Potential challenges\n" +
                        "3. Suggested approach\n" +
                        "4. Tips for efficiency\n\n" +
                        "Task: %s\n" +
                        "Priority: %s\n\n" +
                        "Keep the response concise and actionable.", task.description, task.priority
        );

        aiInsightsArea.append("\n🔍 Analyzing task: " + task.description + "...\n");

        new SwingWorker<String, Void>() {
            protected String doInBackground() {
                return callGeminiAPI(prompt);
            }

            protected void done() {
                try {
                    String analysis = get();
                    aiInsightsArea.append("\n" + analysis + "\n" + "=".repeat(50) + "\n");
                } catch (Exception e) {
                    aiInsightsArea.append("\n⚠ Error analyzing task: " + e.getMessage() + "\n");
                }
            }
        }.execute();
    }

    private void getProductivityTips() {
        StringBuilder taskContext = new StringBuilder();
        taskContext.append("Current tasks:\n");
        for (int i = 0; i < taskListModel.size(); i++) {
            Task task = taskListModel.getElementAt(i);
            taskContext.append("- ").append(task.description).append(" [").append(task.priority).append("]\n");
        }

        String prompt = String.format(
                "Based on these tasks, provide 3-5 specific productivity tips to help complete them efficiently:\n\n%s\n" +
                        "Focus on practical, actionable advice.", taskContext.toString()
        );

        aiInsightsArea.append("\n💡 Getting productivity tips...\n");

        new SwingWorker<String, Void>() {
            protected String doInBackground() {
                return callGeminiAPI(prompt);
            }

            protected void done() {
                try {
                    String tips = get();
                    aiInsightsArea.append("\n" + tips + "\n" + "=".repeat(50) + "\n");
                } catch (Exception e) {
                    aiInsightsArea.append("\n⚠ Error getting tips: " + e.getMessage() + "\n");
                }
            }
        }.execute();
    }

    private void breakDownTask() {
        int selectedIndex = taskList.getSelectedIndex();
        if (selectedIndex == -1) {
            JOptionPane.showMessageDialog(this, "Please select a task to break down.");
            return;
        }

        Task task = taskListModel.getElementAt(selectedIndex);
        String prompt = String.format(
                "Break down this task into 3-7 smaller, actionable subtasks:\n\n" +
                        "Task: %s\n\n" +
                        "Format each subtask as a clear action item.", task.description
        );

        aiInsightsArea.append("\n📋 Breaking down task: " + task.description + "...\n");

        new SwingWorker<String, Void>() {
            protected String doInBackground() {
                return callGeminiAPI(prompt);
            }

            protected void done() {
                try {
                    String breakdown = get();
                    aiInsightsArea.append("\n" + breakdown + "\n" + "=".repeat(50) + "\n");
                } catch (Exception e) {
                    aiInsightsArea.append("\n⚠ Error breaking down task: " + e.getMessage() + "\n");
                }
            }
        }.execute();
    }

    private void getDailySummary() {
        StringBuilder summary = new StringBuilder();
        summary.append("📊 DAILY SUMMARY\n");
        summary.append("=".repeat(50)).append("\n\n");
        summary.append("Active Tasks: ").append(taskListModel.size()).append("\n");
        summary.append("Completed Today: ").append(completedTasks.size()).append("\n\n");

        if (taskListModel.size() > 0) {
            summary.append("Priority Breakdown:\n");
            Map<Priority, Integer> priorityCount = new EnumMap<>(Priority.class);
            for (int i = 0; i < taskListModel.size(); i++) {
                Priority p = taskListModel.getElementAt(i).priority;
                priorityCount.put(p, priorityCount.getOrDefault(p, 0) + 1);
            }
            priorityCount.forEach((p, count) ->
                    summary.append("  ").append(p).append(": ").append(count).append("\n")
            );
        }

        String prompt = String.format(
                "Based on this task summary, provide:\n" +
                        "1. Overall assessment of workload\n" +
                        "2. Recommendation for task prioritization\n" +
                        "3. Motivation message\n\n%s", summary.toString()
        );

        aiInsightsArea.setText(summary.toString() + "\n🤖 Getting AI insights...\n");

        new SwingWorker<String, Void>() {
            protected String doInBackground() {
                return callGeminiAPI(prompt);
            }

            protected void done() {
                try {
                    String insights = get();
                    aiInsightsArea.append("\n" + insights + "\n");
                } catch (Exception e) {
                    aiInsightsArea.append("\n⚠ Error getting summary: " + e.getMessage() + "\n");
                }
            }
        }.execute();
    }

    private String callGeminiAPI(String prompt) {
        try {
            if (GEMINI_API_KEY.equals("YOUR_GEMINI_API_KEY_HERE")) {
                return "⚠ Please set your Gemini API key in the source code.\n" +
                        "Get your API key from: https://makersuite.google.com/app/apikey";
            }

            JSONObject requestBody = new JSONObject();
            JSONArray contents = new JSONArray();
            JSONObject content = new JSONObject();
            JSONArray parts = new JSONArray();
            JSONObject part = new JSONObject();

            part.put("text", prompt);
            parts.put(part);
            content.put("parts", parts);
            contents.put(content);
            requestBody.put("contents", contents);

            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(GEMINI_API_URL + "?key=" + GEMINI_API_KEY))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody.toString()))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                JSONObject jsonResponse = new JSONObject(response.body());
                JSONArray candidates = jsonResponse.getJSONArray("candidates");
                if (candidates.length() > 0) {
                    JSONObject candidate = candidates.getJSONObject(0);
                    JSONObject contentObj = candidate.getJSONObject("content");
                    JSONArray partsArray = contentObj.getJSONArray("parts");
                    if (partsArray.length() > 0) {
                        return partsArray.getJSONObject(0).getString("text");
                    }
                }
            }

            return "Error: Unable to get response from Gemini API (Status: " + response.statusCode() + ")";

        } catch (Exception e) {
            return "Error calling Gemini API: " + e.getMessage();
        }
    }

    class TaskCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                                                      int index, boolean isSelected, boolean cellHasFocus) {

            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);

            if (value instanceof Task) {
                Task task = (Task) value;
                setBorder(new EmptyBorder(8, 10, 8, 10));

                if (!isSelected) {
                    setBackground(index % 2 == 0 ? Color.WHITE : new Color(248, 248, 248));
                    setForeground(task.priority.color);
                }
            }

            return this;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }

            SmartTaskManager app = new SmartTaskManager();
            app.setVisible(true);
        });
    }
}