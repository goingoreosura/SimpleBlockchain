package simpleblockchain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Date;

public class Block {
    public String hash;
    public String previousHash;
    private String data;
    private long timeStamp;
    private int nonce;
    private int difficulty;

    // Constructor for mining a new block
    public Block(String data, String previousHash) {
        this.data = data;
        this.previousHash = previousHash;
        this.timeStamp = new Date().getTime();
        this.hash = calculateHash();
    }

    // Constructor for loading a saved block from JSON
    public Block(String hash, String previousHash, String data, long timeStamp, int nonce, int difficulty) {
        this.hash = hash;
        this.previousHash = previousHash;
        this.data = data;
        this.timeStamp = timeStamp;
        this.nonce = nonce;
        this.difficulty = difficulty;
    }

    public String calculateHash() {
        String input = previousHash + Long.toString(timeStamp) + Integer.toString(nonce) + data;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public void mineBlock(int difficulty) {
        this.difficulty = difficulty;
        String target = new String(new char[difficulty]).replace('\0', '0');
        while (!hash.substring(0, difficulty).equals(target)) {
            nonce++;
            hash = calculateHash();
        }
    }

    // --- JSON Serialization ---
    public String toJson() {
        return "  {\n"
                + "    \"hash\": \"" + escapeJson(hash) + "\",\n"
                + "    \"previousHash\": \"" + escapeJson(previousHash) + "\",\n"
                + "    \"data\": \"" + escapeJson(data) + "\",\n"
                + "    \"timeStamp\": " + timeStamp + ",\n"
                + "    \"nonce\": " + nonce + ",\n"
                + "    \"difficulty\": " + difficulty + "\n"
                + "  }";
    }

    public static Block fromJson(String jsonObject) {
        String hash = extractString(jsonObject, "hash");
        String previousHash = extractString(jsonObject, "previousHash");
        String data = extractString(jsonObject, "data");
        long timeStamp = Long.parseLong(extractNumber(jsonObject, "timeStamp"));
        int nonce = Integer.parseInt(extractNumber(jsonObject, "nonce"));
        int difficulty = Integer.parseInt(extractNumber(jsonObject, "difficulty"));
        return new Block(hash, previousHash, data, timeStamp, nonce, difficulty);
    }

    private static String escapeJson(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }

    private static String unescapeJson(String text) {
        return text.replace("\\\\", "\0").replace("\\n", "\n").replace("\\r", "\r").replace("\\t", "\t").replace("\\\"", "\"").replace("\0", "\\");
    }

    private static String extractString(String json, String key) {
        String pattern = "\"" + key + "\": \"";
        int start = json.indexOf(pattern) + pattern.length();
        int end = start;
        while (end < json.length()) {
            if (json.charAt(end) == '\\') end++;
            else if (json.charAt(end) == '"') break;
            end++;
        }
        return unescapeJson(json.substring(start, end));
    }

    private static String extractNumber(String json, String key) {
        String pattern = "\"" + key + "\": ";
        int start = json.indexOf(pattern) + pattern.length();
        int end = start;
        while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '-')) {
            end++;
        }
        return json.substring(start, end);
    }

    // Getters and Setter
    public String getData() { return data; }
    public void setData(String data) { this.data = data; }
    public int getNonce() { return nonce; }
    public int getDifficulty() { return difficulty; }
    public long getTimeStamp() { return timeStamp; }
}
