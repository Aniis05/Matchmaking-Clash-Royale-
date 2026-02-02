package com.ple.edges;

import com.google.gson.Gson;
import com.ple.model.GameRecord;
import com.ple.model.Player;
import com.ple.utils.DeckUtils;
import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Mapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

public class EdgeMapper extends Mapper<LongWritable, Text, Text, Text> {

    private static final Gson gson = new Gson();
    private Set<String> allowedArchetypes = new HashSet<>();
    private Map<Integer, Set<String>> archetypesBySize = new HashMap<>();

    @Override
    protected void setup(Context context) throws IOException {
        loadWhitelist(context);
    }

    private void loadWhitelist(Context context) throws IOException {
        String whitelistFile = context.getConfiguration().get("whitelist.filename");
        if (whitelistFile == null) {
            System.err.println("Whitelist filename not configured!");
            return;
        }

        try (BufferedReader reader = Files.newBufferedReader(Paths.get(whitelistFile))) {
            String line;
            int loaded = 0;
            while ((line = reader.readLine()) != null) {
                String arch = line.trim();
                allowedArchetypes.add(arch);
                int size = arch.length() / 2;
                archetypesBySize.computeIfAbsent(size, s -> new HashSet<>()).add(arch);
                loaded++;
            }
            System.err.println("Loaded " + loaded + " whitelist archetypes.");
        } catch (Exception e) {
            System.err.println("Error reading whitelist: " + e.getMessage());
        }
    }

    @Override
    protected void map(LongWritable key, Text value, Context context) throws IOException, InterruptedException {
        String line = value.toString().trim();
        if (line.isEmpty()) return;

        GameRecord game;
        try {
            game = gson.fromJson(line, GameRecord.class);
        } catch (Exception e) {
            return; // skip invalid JSON
        }

        if (game == null || game.getPlayers() == null || game.getPlayers().size() != 2) return;

        Player playerA = game.getPlayers().get(0);
        Player playerB = game.getPlayers().get(1);

        if (!isDeckValid(playerA.getDeck()) || !isDeckValid(playerB.getDeck())) return;

        Map<Integer, List<String>> archetypesA = extractAllowedArchetypes(playerA.getDeck());
        Map<Integer, List<String>> archetypesB = extractAllowedArchetypes(playerB.getDeck());

        int fullDeckSize = 8;
        if (archetypesA.containsKey(fullDeckSize) && archetypesB.containsKey(fullDeckSize)) {
            String deckA = archetypesA.get(fullDeckSize).get(0);
            String deckB = archetypesB.get(fullDeckSize).get(0);

            String source = deckA.compareTo(deckB) <= 0 ? deckA : deckB;
            String target = deckA.compareTo(deckB) <= 0 ? deckB : deckA;
            boolean srcWon = (deckA.compareTo(deckB) <= 0) ? playerA.isWon() : playerB.isWon();

            context.write(new Text(source + ";" + target), new Text("1," + (srcWon ? "1" : "0")));
        }
    }

    private Map<Integer, List<String>> extractAllowedArchetypes(String deck) {
        Map<Integer, List<String>> result = new HashMap<>();
        List<String> candidates = DeckUtils.getArchetypesForPass1(deck); // k=4,5,6,8
        for (String arch : candidates) {
            if (allowedArchetypes.contains(arch)) {
                int size = arch.length() / 2;
                result.computeIfAbsent(size, s -> new ArrayList<>()).add(arch);
            }
        }
        return result;
    }

    private boolean isDeckValid(String deck) {
        if (deck == null || deck.length() != 16) return false;
        for (int i = 0; i < 16; i++) {
            char c = deck.charAt(i);
            if (!((c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F'))) {
                return false;
            }
        }
        return true;
    }
}
