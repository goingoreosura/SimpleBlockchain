package simpleblockchain;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.util.ArrayList;

public class BlockchainGUI extends JFrame {

    private ArrayList<Block> blockchain = new ArrayList<>();
    private int difficulty = 4;

    private JTextField dataField;
    private JButton mineButton;
    private JButton validateButton;
    private JLabel statusLabel;
    private JPanel chainPanel;

    public BlockchainGUI() {
        setTitle("Java Blockchain Visualizer");
        setSize(900, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // --- TOP PANEL: Controls ---
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        topPanel.add(new JLabel("Block Data:"));
        dataField = new JTextField(20);
        topPanel.add(dataField);
        mineButton = new JButton("Mine & Add Block");
        validateButton = new JButton("Validate Chain");
        statusLabel = new JLabel("Status: Ready");
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 14));

        topPanel.add(mineButton);
        topPanel.add(validateButton);
        topPanel.add(statusLabel);
        add(topPanel, BorderLayout.NORTH);

        // --- CENTER PANEL: Horizontal Block Chain Display ---
        chainPanel = new JPanel();
        chainPanel.setLayout(new BoxLayout(chainPanel, BoxLayout.X_AXIS));
        JScrollPane scrollPane = new JScrollPane(chainPanel);

        scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_ALWAYS);
        add(scrollPane, BorderLayout.CENTER);

        // --- BUTTON ACTIONS ---
        mineButton.addActionListener(e -> addNewBlock());
        validateButton.addActionListener(e -> checkChainValidity());

        // Initialize with Genesis Block
        addGenesisBlock();
    }

    private void addGenesisBlock() {
        Block genesis = new Block("Genesis Block", "0");
        genesis.mineBlock(difficulty);
        blockchain.add(genesis);
        refreshChainDisplay();
    }

    private void addNewBlock() {
        String text = dataField.getText().trim();
        if (text.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter some data for the block.");
            return;
        }

        mineButton.setEnabled(false);
        statusLabel.setText("Status: Mining...");
        statusLabel.setForeground(Color.ORANGE.darker());

        // Run mining in a background thread so the Swing GUI doesn't freeze
        new SwingWorker<Block, Void>() {
            @Override
            protected Block doInBackground() {
                String prevHash = blockchain.get(blockchain.size() - 1).hash;
                Block newBlock = new Block(text, prevHash);
                newBlock.mineBlock(difficulty);
                return newBlock;
            }

            @Override
            protected void done() {
                try {
                    blockchain.add(get());
                    dataField.setText("");
                    refreshChainDisplay();
                    checkChainValidity();
                } catch (Exception ex) {
                    ex.printStackTrace();
                } finally {
                    mineButton.setEnabled(true);
                }
            }
        }.execute();
    }

    private void refreshChainDisplay() {
        chainPanel.removeAll();

        for (int i = 0; i < blockchain.size(); i++) {
            Block block = blockchain.get(i);
            JPanel card = createBlockCard(block, i);
            chainPanel.add(card);

            // Add visual arrow link between blocks
            if (i < blockchain.size() - 1) {
                JLabel arrow = new JLabel("  --->  ");
                arrow.setFont(new Font("Monospaced", Font.BOLD, 18));
                chainPanel.add(arrow);
            }
        }

        chainPanel.revalidate();
        chainPanel.repaint();
    }

    private JPanel createBlockCard(Block block, int index) {
        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(250, 280));
        card.setMaximumSize(new Dimension(250, 280));
        card.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Color.DARK_GRAY, 2),
                "Block #" + index,
                TitledBorder.LEFT,
                TitledBorder.TOP
        ));
        card.setBackground(new Color(245, 248, 250));

        // Build formatted HTML tooltip with full hashes and timestamp
        String fullDetailsTooltip = "<html><body style='font-family: monospace; padding: 4px;'>"
                + "<b>Block #" + index + " Full Details</b><br>"
                + "<b>Timestamp:</b> " + new java.util.Date(block.getTimeStamp()) + "<br>"
                + "<b>Prev Hash:</b> " + block.previousHash + "<br>"
                + "<b>Curr Hash:</b> " + block.hash
                + "</body></html>";

        // Attach tooltip to the card background
        card.setToolTipText(fullDetailsTooltip);

        JTextField blockDataField = new JTextField(block.getData());
        blockDataField.setMaximumSize(new Dimension(230, 28));
        blockDataField.addActionListener(e -> {
            block.setData(blockDataField.getText());
            checkChainValidity();
        });

        JButton tamperBtn = new JButton("Save Tampered Data");
        tamperBtn.addActionListener(e -> {
            block.setData(blockDataField.getText());
            checkChainValidity();
        });

        // Create hash labels and attach the tooltip directly to them as well
        JLabel prevHashLabel = new JLabel("Prev Hash: " + shortenHash(block.previousHash));
        prevHashLabel.setToolTipText(fullDetailsTooltip);

        JLabel currHashLabel = new JLabel("Hash:      " + shortenHash(block.hash));
        currHashLabel.setToolTipText(fullDetailsTooltip);

        card.add(new JLabel("Data (Edit & click below to tamper):"));
        card.add(blockDataField);
        card.add(tamperBtn);
        card.add(Box.createVerticalStrut(10));
        card.add(new JLabel("Difficulty: " + block.getDifficulty() + " | Nonce: " + block.getNonce()));
        card.add(Box.createVerticalStrut(10));
        card.add(prevHashLabel);
        card.add(currHashLabel);

        return card;
    }

    private String shortenHash(String hash) {
        if (hash.length() <= 12) return hash;
        return hash.substring(0, 6) + "..." + hash.substring(hash.length() - 6);
    }

    private void checkChainValidity() {
        String hashTarget = new String(new char[difficulty]).replace('\0', '0');

        for (int i = 0; i < blockchain.size(); i++) {
            Block current = blockchain.get(i);

            // Check if current data matches stored hash
            if (!current.hash.equals(current.calculateHash())) {
                statusLabel.setText("Status: INVALID! (Block #" + i + " tampered)");
                statusLabel.setForeground(Color.RED);
                return;
            }
            // Check link to previous block
            if (i > 0 && !blockchain.get(i - 1).hash.equals(current.previousHash)) {
                statusLabel.setText("Status: INVALID! (Broken link at Block #" + i + ")");
                statusLabel.setForeground(Color.RED);
                return;
            }
            // Check Proof of Work
            if (!current.hash.substring(0, difficulty).equals(hashTarget)) {
                statusLabel.setText("Status: INVALID! (Block #" + i + " unmined)");
                statusLabel.setForeground(Color.RED);
                return;
            }
        }

        statusLabel.setText("Status: VALID CHAIN");
        statusLabel.setForeground(new Color(0, 153, 51));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new BlockchainGUI().setVisible(true));
    }
}
