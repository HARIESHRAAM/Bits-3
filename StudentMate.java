import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class StudentMate extends JFrame {
    private JTextArea chatArea;
    private JTextField inputField;
    private JButton sendButton;
    private JComboBox<String> modelSelector;

    // Hugging Face API Key (your key)
    private static final String API_KEY = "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";

    // Hugging Face API URLs for different models
    private static final String MODEL_GRANITE = "https://api-inference.huggingface.co/models/ibm-granite/granite-3.3-2b-base";
    private static final String MODEL_BERT = "https://api-inference.huggingface.co/models/bert-base-uncased";
    private static final String MODEL_DISTILGPT2 = "https://api-inference.huggingface.co/models/distilgpt2";

    public StudentMate() {  // Fixed constructor name to match class name
        setTitle("Student Mate - AI Assistant");
        setSize(700, 550);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);  // Added JFrame prefix
        setLayout(new BorderLayout());

        // Chat display
        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        chatArea.setLineWrap(true);  // Added for better text wrapping
        chatArea.setWrapStyleWord(true);
        JScrollPane scrollPane = new JScrollPane(chatArea);
        add(scrollPane, BorderLayout.CENTER);

        // Input panel
        JPanel inputPanel = new JPanel(new BorderLayout(5, 5));
        inputPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));  // Added padding
        
        inputField = new JTextField();
        sendButton = new JButton("Send");

        // Model selector dropdown
        String[] models = { "ibm-granite/granite-3.3-2b-base", "bert-base-uncased", "distilgpt2" };
        modelSelector = new JComboBox<>(models);
        modelSelector.setSelectedIndex(0); // default granite model

        inputPanel.add(modelSelector, BorderLayout.WEST);
        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);
        add(inputPanel, BorderLayout.SOUTH);

        // Send actions
        sendButton.addActionListener(e -> sendMessage());
        inputField.addActionListener(e -> sendMessage());
        
        // Initial welcome message
        chatArea.append("Welcome to StudentMate! Choose a model and start chatting.\n\n");
    }

    private void sendMessage() {
        String userInput = inputField.getText().trim();
        if (userInput.isEmpty()) return;

        chatArea.append("You: " + userInput + "\n");
        inputField.setText("");

        // Disable send button while processing
        sendButton.setEnabled(false);
        sendButton.setText("Sending...");

        // Use SwingWorker for background API call
        SwingWorker<String, Void> worker = new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                // Select API URL based on model choice
                String modelChoice = (String) modelSelector.getSelectedItem();
                String apiUrl;
                switch (modelChoice) {
                    case "ibm-granite/granite-3.3-2b-base":
                        apiUrl = MODEL_GRANITE;
                        break;
                    case "bert-base-uncased":
                        apiUrl = MODEL_BERT;
                        break;
                    case "distilgpt2":
                        apiUrl = MODEL_DISTILGPT2;
                        break;
                    default:
                        apiUrl = MODEL_GRANITE;
                        break;
                }

                // Call Hugging Face API
                return callHFAPI(apiUrl, userInput);
            }

            @Override
            protected void done() {
                try {
                    String response = get();
                    String modelChoice = (String) modelSelector.getSelectedItem();
                    chatArea.append("StudentMate (" + modelChoice + "): " + response + "\n\n");
                    chatArea.setCaretPosition(chatArea.getDocument().getLength()); // Auto-scroll to bottom
                } catch (Exception e) {
                    chatArea.append("Error: " + e.getMessage() + "\n\n");
                } finally {
                    // Re-enable send button
                    sendButton.setEnabled(true);
                    sendButton.setText("Send");
                    inputField.requestFocus(); // Return focus to input field
                }
            }
        };
        worker.execute();
    }

    private String callHFAPI(String apiUrl, String userMessage) {
        try {
            URL url = new URL(apiUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Authorization", "Bearer " + API_KEY);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000); // 10 second timeout
            conn.setReadTimeout(30000); // 30 second read timeout

            // Escape quotes in the user message for JSON
            String escapedMessage = userMessage.replace("\"", "\\\"").replace("\n", "\\n");
            
            // Payload
            String payload = "{ \"inputs\": \"" + escapedMessage + "\" }";
            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = payload.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            // Check response code
            int responseCode = conn.getResponseCode();
            if (responseCode != 200) {
                return "API Error: HTTP " + responseCode + " - " + conn.getResponseMessage();
            }

            // Read response
            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                response.append(line.trim());
            }
            br.close();

            // Basic JSON parsing to extract generated text
            String responseStr = response.toString();
            if (responseStr.contains("\"generated_text\"")) {
                // Simple extraction for text generation models
                int start = responseStr.indexOf("\"generated_text\":\"") + 18;
                int end = responseStr.indexOf("\"", start);
                if (end > start) {
                    return responseStr.substring(start, end).replace("\\n", "\n");
                }
            }

            // Return raw response if parsing fails
            return responseStr;

        } catch (Exception e) {
            return "Connection Error: " + e.getMessage();
        }
    }

    public static void main(String[] args) {
        // Set look and feel
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Fallback to default if system L&F fails
        }

        SwingUtilities.invokeLater(() -> {
            StudentMate app = new StudentMate();  // Fixed constructor call
            app.setLocationRelativeTo(null); // Center the window
            app.setVisible(true);
        });
    }
}